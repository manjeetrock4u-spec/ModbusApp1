package com.modbus.app.viewmodel

import android.app.Application
import androidx.lifecycle.*
import com.modbus.app.data.ModbusRepository
import com.modbus.app.model.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ModbusViewModel(application: Application) : AndroidViewModel(application) {

    val repository = ModbusRepository(application)

    private val _connectionState = MutableLiveData<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: LiveData<ConnectionState> = _connectionState

    private val _readResult = MutableLiveData<ModbusResult>()
    val readResult: LiveData<ModbusResult> = _readResult

    private val _writeResult = MutableLiveData<WriteResult>()
    val writeResult: LiveData<WriteResult> = _writeResult

    private val _liveRegisters = MutableLiveData<List<ModbusRegister>>()
    val liveRegisters: LiveData<List<ModbusRegister>> = _liveRegisters

    private val _statusMessage = MutableLiveData<String>()
    val statusMessage: LiveData<String> = _statusMessage

    // History for charting – store last 60 values per address
    private val _chartHistory = MutableLiveData<Map<Int, List<Float>>>(emptyMap())
    val chartHistory: LiveData<Map<Int, List<Float>>> = _chartHistory

    var currentConnection: ModbusConnection = ModbusConnection()

    init {
        viewModelScope.launch {
            repository.liveData.collectLatest { result ->
                when (result) {
                    is ModbusResult.Success -> {
                        _liveRegisters.postValue(result.registers)
                        updateChartHistory(result.registers)
                    }
                    is ModbusResult.Error -> _statusMessage.postValue("Poll error: ${result.message}")
                }
            }
        }
    }

    fun connect(connection: ModbusConnection) {
        currentConnection = connection
        _connectionState.value = ConnectionState.Connecting
        viewModelScope.launch {
            val result = repository.connect(connection)
            if (result.isSuccess) {
                _connectionState.postValue(ConnectionState.Connected)
                _statusMessage.postValue("Connected to ${if (connection.type == ConnectionType.TCP) connection.host else "RTU device"}")
            } else {
                _connectionState.postValue(ConnectionState.Error(result.exceptionOrNull()?.message ?: "Unknown error"))
                _statusMessage.postValue("Connection failed: ${result.exceptionOrNull()?.message}")
            }
        }
    }

    fun disconnect() {
        repository.disconnect()
        _connectionState.value = ConnectionState.Disconnected
        _statusMessage.value = "Disconnected"
    }

    fun readRegisters(request: RegisterRequest) {
        viewModelScope.launch {
            val result = repository.readRegisters(request)
            _readResult.postValue(result)
        }
    }

    fun writeSingleRegister(address: Int, value: Int) {
        viewModelScope.launch {
            val result = repository.writeSingleRegister(address, value)
            _writeResult.postValue(result)
            if (result is WriteResult.Success) _statusMessage.postValue("Written $value to register $address")
            else if (result is WriteResult.Error) _statusMessage.postValue("Write error: ${result.message}")
        }
    }

    fun writeSingleCoil(address: Int, value: Boolean) {
        viewModelScope.launch {
            val result = repository.writeSingleCoil(address, value)
            _writeResult.postValue(result)
        }
    }

    fun startPolling(requests: List<RegisterRequest>, intervalMs: Long = 1000L) {
        repository.startPolling(requests, intervalMs, viewModelScope)
    }

    fun stopPolling() = repository.stopPolling()

    private fun updateChartHistory(registers: List<ModbusRegister>) {
        val current = _chartHistory.value?.toMutableMap() ?: mutableMapOf()
        registers.forEach { reg ->
            val history = current.getOrDefault(reg.address, emptyList()).toMutableList()
            history.add(reg.value.toFloat())
            if (history.size > 60) history.removeAt(0)
            current[reg.address] = history
        }
        _chartHistory.postValue(current)
    }

    override fun onCleared() {
        super.onCleared()
        repository.disconnect()
    }
}

sealed class ConnectionState {
    object Disconnected : ConnectionState()
    object Connecting : ConnectionState()
    object Connected : ConnectionState()
    data class Error(val message: String) : ConnectionState()
}
