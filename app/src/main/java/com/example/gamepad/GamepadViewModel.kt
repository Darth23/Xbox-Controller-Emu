package com.example.gamepad

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class GamepadViewModel(application: Application) : AndroidViewModel(application) {

    private val bluetoothClient = BluetoothGamepadClient(application.applicationContext)

    private val _gamepadState = MutableStateFlow(GamepadState())
    val gamepadState: StateFlow<GamepadState> = _gamepadState.asStateFlow()

    val connectionState: StateFlow<ConnectionState> = bluetoothClient.connectionState
    val packetsSent: StateFlow<Long> = bluetoothClient.packetsSent

    private val _pairedDevices = MutableStateFlow<List<PairedDeviceInfo>>(emptyList())
    val pairedDevices: StateFlow<List<PairedDeviceInfo>> = _pairedDevices.asStateFlow()

    private val _hasBluetoothPermission = MutableStateFlow(bluetoothClient.hasConnectPermission())
    val hasBluetoothPermission: StateFlow<Boolean> = _hasBluetoothPermission.asStateFlow()

    private val _isBluetoothEnabled = MutableStateFlow(bluetoothClient.isBluetoothEnabled())
    val isBluetoothEnabled: StateFlow<Boolean> = _isBluetoothEnabled.asStateFlow()

    val isBluetoothSupported: Boolean = bluetoothClient.isBluetoothSupported()

    init {
        refreshBluetoothEnvironment()
    }

    fun refreshBluetoothEnvironment() {
        _hasBluetoothPermission.value = bluetoothClient.hasConnectPermission()
        _isBluetoothEnabled.value = bluetoothClient.isBluetoothEnabled()
        if (_hasBluetoothPermission.value && _isBluetoothEnabled.value) {
            _pairedDevices.value = bluetoothClient.getPairedDevices()
        } else {
            _pairedDevices.value = emptyList()
        }
    }

    fun connectToDevice(device: PairedDeviceInfo) {
        bluetoothClient.connect(
            address = device.address,
            deviceName = device.name,
            stateFlow = _gamepadState,
        )
    }

    fun disconnect() {
        bluetoothClient.disconnect()
    }

    fun setLeftStick(x: Float, y: Float) {
        _gamepadState.update { state ->
            if (state.leftStickX == x && state.leftStickY == y) state
            else state.copy(leftStickX = x, leftStickY = y)
        }
    }

    fun setRightStick(x: Float, y: Float) {
        _gamepadState.update { state ->
            if (state.rightStickX == x && state.rightStickY == y) state
            else state.copy(rightStickX = x, rightStickY = y)
        }
    }

    fun setButton(button: GamepadButtonType, pressed: Boolean) {
        _gamepadState.update { state ->
            when (button) {
                GamepadButtonType.A -> if (state.a == pressed) state else state.copy(a = pressed)
                GamepadButtonType.B -> if (state.b == pressed) state else state.copy(b = pressed)
                GamepadButtonType.X -> if (state.x == pressed) state else state.copy(x = pressed)
                GamepadButtonType.Y -> if (state.y == pressed) state else state.copy(y = pressed)
                GamepadButtonType.LB -> if (state.lb == pressed) state else state.copy(lb = pressed)
                GamepadButtonType.RB -> if (state.rb == pressed) state else state.copy(rb = pressed)
                GamepadButtonType.LT -> {
                    val value = if (pressed) 1.0f else 0.0f
                    if (state.leftTrigger == value) state else state.copy(leftTrigger = value)
                }
                GamepadButtonType.RT -> {
                    val value = if (pressed) 1.0f else 0.0f
                    if (state.rightTrigger == value) state else state.copy(rightTrigger = value)
                }
                GamepadButtonType.VIEW -> if (state.view == pressed) state else state.copy(view = pressed)
                GamepadButtonType.MENU -> if (state.menu == pressed) state else state.copy(menu = pressed)
                GamepadButtonType.L3 -> if (state.l3 == pressed) state else state.copy(l3 = pressed)
                GamepadButtonType.R3 -> if (state.r3 == pressed) state else state.copy(r3 = pressed)
            }
        }
    }

    fun setDpad(up: Boolean, down: Boolean, left: Boolean, right: Boolean) {
        _gamepadState.update { state ->
            if (state.dpadUp == up &&
                state.dpadDown == down &&
                state.dpadLeft == left &&
                state.dpadRight == right
            ) {
                state
            } else {
                state.copy(
                    dpadUp = up,
                    dpadDown = down,
                    dpadLeft = left,
                    dpadRight = right,
                )
            }
        }
    }

    fun resetInputs() {
        _gamepadState.value = GamepadState()
    }

    override fun onCleared() {
        super.onCleared()
        bluetoothClient.release()
    }
}

enum class GamepadButtonType {
    A, B, X, Y, LB, RB, LT, RT, VIEW, MENU, L3, R3
}
