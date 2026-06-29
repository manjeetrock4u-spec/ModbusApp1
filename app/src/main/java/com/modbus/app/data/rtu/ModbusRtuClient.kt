package com.modbus.app.data.rtu

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbManager
import com.hoho.android.usbserial.driver.UsbSerialProber
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.modbus.app.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ModbusRtuClient(private val context: Context) {

    companion object {
        const val ACTION_USB_PERMISSION = "com.modbus.app.USB_PERMISSION"
    }

    private var port: UsbSerialPort? = null
    private var currentConnection: ModbusConnection? = null

    suspend fun connect(connection: ModbusConnection): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
            val availableDrivers = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager)

            if (availableDrivers.isEmpty()) {
                return@withContext Result.failure(Exception("No USB serial device found. Connect a USB-to-RS485 adapter."))
            }

            val driver = availableDrivers.first()
            val usbDevice = driver.device

            if (!usbManager.hasPermission(usbDevice)) {
                val permissionIntent = PendingIntent.getBroadcast(
                    context, 0,
                    Intent(ACTION_USB_PERMISSION),
                    PendingIntent.FLAG_IMMUTABLE
                )
                usbManager.requestPermission(usbDevice, permissionIntent)
                return@withContext Result.failure(Exception("USB permission requested. Please grant permission and try again."))
            }

            val connection2 = usbManager.openDevice(usbDevice)
                ?: return@withContext Result.failure(Exception("Could not open USB device"))

            port = driver.ports.first().also { p ->
                p.open(connection2)
                p.setParameters(
                    connection.baudRate,
                    connection.dataBits,
                    connection.stopBits,
                    connection.parity
                )
            }
            currentConnection = connection
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("RTU Connect failed: ${e.message}"))
        }
    }

    suspend fun readRegisters(request: RegisterRequest, unitId: Int): ModbusResult =
        withContext(Dispatchers.IO) {
            val p = port ?: return@withContext ModbusResult.Error("RTU port not open")
            try {
                val funcCode: Byte = when (request.registerType) {
                    RegisterType.COIL -> 0x01
                    RegisterType.DISCRETE_INPUT -> 0x02
                    RegisterType.HOLDING_REGISTER -> 0x03
                    RegisterType.INPUT_REGISTER -> 0x04
                }

                val request_frame = buildReadRequestFrame(
                    unitId.toByte(), funcCode,
                    request.startAddress, request.quantity
                )

                p.write(request_frame, 1000)
                Thread.sleep(100)

                val buffer = ByteArray(256)
                val bytesRead = p.read(buffer, 1000)
                if (bytesRead < 5) {
                    return@withContext ModbusResult.Error("Short response: $bytesRead bytes")
                }

                val response = buffer.copyOf(bytesRead)
                validateCrc(response)

                val byteCount = response[2].toInt() and 0xFF
                val isWordRegister = request.registerType == RegisterType.HOLDING_REGISTER ||
                        request.registerType == RegisterType.INPUT_REGISTER

                val registers = if (isWordRegister) {
                    val wordCount = byteCount / 2
                    (0 until wordCount).map { i ->
                        val high = response[3 + i * 2].toInt() and 0xFF
                        val low = response[4 + i * 2].toInt() and 0xFF
                        ModbusRegister(
                            address = request.startAddress + i,
                            registerType = request.registerType,
                            label = "${request.registerType.displayName} ${request.startAddress + i}",
                            value = (high shl 8) or low
                        )
                    }
                } else {
                    (0 until request.quantity).map { i ->
                        val byteIndex = i / 8
                        val bitIndex = i % 8
                        val bitVal = (response[3 + byteIndex].toInt() shr bitIndex) and 0x01
                        ModbusRegister(
                            address = request.startAddress + i,
                            registerType = request.registerType,
                            label = "${request.registerType.displayName} ${request.startAddress + i}",
                            value = bitVal
                        )
                    }
                }
                ModbusResult.Success(registers)
            } catch (e: Exception) {
                ModbusResult.Error("RTU Read error: ${e.message}")
            }
        }

    suspend fun writeSingleRegister(address: Int, value: Int, unitId: Int): WriteResult =
        withContext(Dispatchers.IO) {
            val p = port ?: return@withContext WriteResult.Error("RTU port not open")
            try {
                val frame = buildWriteRegisterFrame(unitId.toByte(), address, value)
                p.write(frame, 1000)
                Thread.sleep(100)
                val buf = ByteArray(8)
                p.read(buf, 500)
                WriteResult.Success
            } catch (e: Exception) {
                WriteResult.Error("RTU Write error: ${e.message}")
            }
        }

    private fun buildReadRequestFrame(unit: Byte, func: Byte, startAddr: Int, qty: Int): ByteArray {
        val frame = ByteArray(6)
        frame[0] = unit
        frame[1] = func
        frame[2] = (startAddr shr 8).toByte()
        frame[3] = (startAddr and 0xFF).toByte()
        frame[4] = (qty shr 8).toByte()
        frame[5] = (qty and 0xFF).toByte()
        return appendCrc(frame)
    }

    private fun buildWriteRegisterFrame(unit: Byte, address: Int, value: Int): ByteArray {
        val frame = ByteArray(6)
        frame[0] = unit
        frame[1] = 0x06
        frame[2] = (address shr 8).toByte()
        frame[3] = (address and 0xFF).toByte()
        frame[4] = (value shr 8).toByte()
        frame[5] = (value and 0xFF).toByte()
        return appendCrc(frame)
    }

    private fun appendCrc(data: ByteArray): ByteArray {
        val crc = calculateCrc(data)
        return data + byteArrayOf((crc and 0xFF).toByte(), (crc shr 8).toByte())
    }

    private fun calculateCrc(data: ByteArray): Int {
        var crc = 0xFFFF
        for (byte in data) {
            crc = crc xor (byte.toInt() and 0xFF)
            repeat(8) {
                crc = if (crc and 0x0001 != 0) (crc shr 1) xor 0xA001 else crc shr 1
            }
        }
        return crc
    }

    private fun validateCrc(data: ByteArray) {
        if (data.size < 4) throw Exception("Response too short for CRC check")
        val receivedCrc = ((data[data.size - 1].toInt() and 0xFF) shl 8) or
                (data[data.size - 2].toInt() and 0xFF)
        val calculatedCrc = calculateCrc(data.copyOf(data.size - 2))
        if (receivedCrc != calculatedCrc) throw Exception("CRC mismatch")
    }

    fun disconnect() {
        try { port?.close() } catch (_: Exception) {}
        port = null
        currentConnection = null
    }

    fun isConnected(): Boolean = port?.isOpen == true
}
