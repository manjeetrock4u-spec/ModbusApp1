# Modbus Monitor – Android App

A full-featured Modbus TCP + RTU Android app in Kotlin.

## Features
- **Modbus TCP** – connect over Wi-Fi/Ethernet to any Modbus TCP device (port 502)
- **Modbus RTU** – connect via USB-to-RS485 adapter (CP210x, CH340, FTDI, Prolific)
- **Read** – Holding Registers (4x), Input Registers (3x), Coils (0x), Discrete Inputs (1x)
- **Write** – Single register (FC06) and single coil (FC05)
- **Auto-poll** – configurable polling interval (default 1 second)
- **Live Dashboard** – real-time line chart (MPAndroidChart) + text value readout

## How to build

1. **Open in Android Studio** (Hedgehog or newer)
2. Wait for Gradle sync to finish
3. Connect your Android device (USB debugging on) or start an emulator
4. Click ▶ Run

### Dependencies (auto-downloaded by Gradle)
| Library | Purpose |
|---|---|
| `com.ghgande:j2mod` | Modbus TCP/RTU protocol |
| `com.github.mik3y:usb-serial-for-android` | USB serial driver for RS-485 adapters |
| `com.github.PhilJay:MPAndroidChart` | Live charting |

> **Note:** JitPack is used for `usb-serial-for-android` and `MPAndroidChart`. Add this to your **project-level** `build.gradle` repositories block if it's not already present:
> ```
> maven { url 'https://jitpack.io' }
> ```

## App structure

```
app/src/main/java/com/modbus/app/
├── model/          ModbusModels.kt         – data classes & enums
├── data/
│   ├── tcp/        ModbusTcpClient.kt      – TCP via j2mod
│   ├── rtu/        ModbusRtuClient.kt      – RTU raw framing over USB serial
│   └── ModbusRepository.kt                – facade + polling
├── viewmodel/      ModbusViewModel.kt      – LiveData, coroutines
└── ui/
    ├── MainActivity.kt
    ├── ConnectionFragment.kt   – TCP / RTU config
    ├── ReadFragment.kt         – read + poll
    ├── WriteFragment.kt        – write register / coil
    ├── DashboardFragment.kt    – live chart
    └── RegisterAdapter.kt      – RecyclerView
```

## Hardware setup for Modbus RTU

1. Plug a **USB-to-RS485** adapter into your Android phone/tablet (OTG cable may be needed)
2. Wire A/B terminals to your instrument
3. In the app → Connect tab → select **Modbus RTU**
4. Set baud rate, parity, and unit ID to match your device
5. Tap **Connect** and grant USB permission when prompted

## Supported USB-to-RS485 chips
- Silicon Labs CP210x
- CH340 / CH341
- FTDI FT232
- Prolific PL2303
