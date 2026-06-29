package com.modbus.app.data.tcp

import com.ghgande.j2mod.modbus.facade.ModbusTCPMaster
import com.modbus.app.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ModbusTcpClient {

    private var master: ModbusTCPMaster? = null
    private var currentConnection: ModbusConnection? = null

    suspend fun connect(connection: ModbusConnection): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            master?.disconnect()
            master = ModbusTCPMaster(connection.host, connection.port).also {
                it.connect()
            }
            currentConnection = connection
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("TCP Connect failed: ${e.message}"))
        }
    }

    suspend fun readRegisters(request: RegisterRequest, unitId: Int): ModbusResult =
        withContext(Dispatchers.IO) {
            val m = master ?: return@withContext ModbusResult.Error("Not connected")
            try {
                val registers = when (request.registerType) {
                    RegisterType.HOLDING_REGISTER -> {
                        val response = m.readMultipleRegisters(unitId, request.startAddress, request.quantity)
                        response.mapIndexed { i, reg ->
                            ModbusRegister(
                                address = request.startAddress + i,
                                registerType = RegisterType.HOLDING_REGISTER,
                                label = "HR ${request.startAddress + i}",
                                value = reg.value
                            )
                        }
                    }
                    RegisterType.INPUT_REGISTER -> {
                        val response = m.readInputRegisters(unitId, request.startAddress, request.quantity)
                        response.mapIndexed { i, reg ->
                            ModbusRegister(
                                address = request.startAddress + i,
                                registerType = RegisterType.INPUT_REGISTER,
                                label = "IR ${request.startAddress + i}",
                                value = reg.value
                            )
                        }
                    }
                    RegisterType.COIL -> {
                        val response = m.readCoils(unitId, request.startAddress, request.quantity)
                        (0 until request.quantity).map { i ->
                            ModbusRegister(
                                address = request.startAddress + i,
                                registerType = RegisterType.COIL,
                                label = "Coil ${request.startAddress + i}",
                                value = if (response.getBit(i)) 1 else 0
                            )
                        }
                    }
                    RegisterType.DISCRETE_INPUT -> {
                        val response = m.readDiscreteInputs(unitId, request.startAddress, request.quantity)
                        (0 until request.quantity).map { i ->
                            ModbusRegister(
                                address = request.startAddress + i,
                                registerType = RegisterType.DISCRETE_INPUT,
                                label = "DI ${request.startAddress + i}",
                                value = if (response.getBit(i)) 1 else 0
                            )
                        }
                    }
                }
                ModbusResult.Success(registers)
            } catch (e: Exception) {
                ModbusResult.Error("Read error: ${e.message}")
            }
        }

    suspend fun writeSingleRegister(address: Int, value: Int, unitId: Int): WriteResult =
        withContext(Dispatchers.IO) {
            val m = master ?: return@withContext WriteResult.Error("Not connected")
            try {
                m.writeSingleRegister(unitId, address, value)
                WriteResult.Success
            } catch (e: Exception) {
                WriteResult.Error("Write error: ${e.message}")
            }
        }

    suspend fun writeSingleCoil(address: Int, value: Boolean, unitId: Int): WriteResult =
        withContext(Dispatchers.IO) {
            val m = master ?: return@withContext WriteResult.Error("Not connected")
            try {
                m.writeCoil(unitId, address, value)
                WriteResult.Success
            } catch (e: Exception) {
                WriteResult.Error("Write error: ${e.message}")
            }
        }

    fun disconnect() {
        try { master?.disconnect() } catch (_: Exception) {}
        master = null
        currentConnection = null
    }

    fun isConnected(): Boolean = master?.isConnected == true
}
