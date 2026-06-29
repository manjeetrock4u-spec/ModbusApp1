package com.modbus.app.data

import android.content.Context
import com.modbus.app.data.rtu.ModbusRtuClient
import com.modbus.app.data.tcp.ModbusTcpClient
import com.modbus.app.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class ModbusRepository(context: Context) {

    private val tcpClient = ModbusTcpClient()
    private val rtuClient = ModbusRtuClient(context)

    private var currentConnectionType = ConnectionType.TCP
    private var currentUnitId = 1

    private val _pollingRegisters = MutableStateFlow<List<RegisterRequest>>(emptyList())
    private var pollingJob: Job? = null

    private val _liveData = MutableSharedFlow<ModbusResult>(replay = 1)
    val liveData: SharedFlow<ModbusResult> = _liveData.asSharedFlow()

    suspend fun connect(connection: ModbusConnection): Result<Unit> {
        currentConnectionType = connection.type
        currentUnitId = connection.unitId
        return when (connection.type) {
            ConnectionType.TCP -> tcpClient.connect(connection)
            ConnectionType.RTU -> rtuClient.connect(connection)
        }
    }

    fun disconnect() {
        stopPolling()
        tcpClient.disconnect()
        rtuClient.disconnect()
    }

    fun isConnected(): Boolean = when (currentConnectionType) {
        ConnectionType.TCP -> tcpClient.isConnected()
        ConnectionType.RTU -> rtuClient.isConnected()
    }

    suspend fun readRegisters(request: RegisterRequest): ModbusResult {
        return when (currentConnectionType) {
            ConnectionType.TCP -> tcpClient.readRegisters(request, currentUnitId)
            ConnectionType.RTU -> rtuClient.readRegisters(request, currentUnitId)
        }
    }

    suspend fun writeSingleRegister(address: Int, value: Int): WriteResult {
        return when (currentConnectionType) {
            ConnectionType.TCP -> tcpClient.writeSingleRegister(address, value, currentUnitId)
            ConnectionType.RTU -> rtuClient.writeSingleRegister(address, value, currentUnitId)
        }
    }

    suspend fun writeSingleCoil(address: Int, value: Boolean): WriteResult {
        return when (currentConnectionType) {
            ConnectionType.TCP -> tcpClient.writeSingleCoil(address, value, currentUnitId)
            ConnectionType.RTU -> WriteResult.Error("Coil write via RTU not implemented in this demo")
        }
    }

    fun startPolling(requests: List<RegisterRequest>, intervalMs: Long = 1000L, scope: CoroutineScope) {
        stopPolling()
        _pollingRegisters.value = requests
        pollingJob = scope.launch {
            while (isActive) {
                if (isConnected()) {
                    val allRegisters = mutableListOf<ModbusRegister>()
                    var hasError = false
                    var errorMsg = ""
                    for (req in requests) {
                        when (val result = readRegisters(req)) {
                            is ModbusResult.Success -> allRegisters.addAll(result.registers)
                            is ModbusResult.Error -> { hasError = true; errorMsg = result.message }
                        }
                    }
                    if (hasError) _liveData.emit(ModbusResult.Error(errorMsg))
                    else _liveData.emit(ModbusResult.Success(allRegisters))
                }
                delay(intervalMs)
            }
        }
    }

    fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }
}
