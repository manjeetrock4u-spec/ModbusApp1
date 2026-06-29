package com.modbus.app.model

data class ModbusConnection(
    val type: ConnectionType = ConnectionType.TCP,
    // TCP
    val host: String = "192.168.1.1",
    val port: Int = 502,
    // RTU
    val baudRate: Int = 9600,
    val dataBits: Int = 8,
    val stopBits: Int = 1,
    val parity: Int = 0, // 0=None, 1=Odd, 2=Even
    val unitId: Int = 1
)

enum class ConnectionType { TCP, RTU }

data class ModbusRegister(
    val address: Int,
    val registerType: RegisterType,
    val label: String = "Register $address",
    val value: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

enum class RegisterType(val displayName: String) {
    COIL("Coil (0x)"),
    DISCRETE_INPUT("Discrete Input (1x)"),
    INPUT_REGISTER("Input Register (3x)"),
    HOLDING_REGISTER("Holding Register (4x)")
}

data class RegisterRequest(
    val startAddress: Int,
    val quantity: Int,
    val registerType: RegisterType
)

sealed class ModbusResult {
    data class Success(val registers: List<ModbusRegister>) : ModbusResult()
    data class Error(val message: String) : ModbusResult()
}

sealed class WriteResult {
    object Success : WriteResult()
    data class Error(val message: String) : WriteResult()
}
