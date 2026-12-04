package com.example

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gamepad.BluetoothGamepadClient
import com.example.gamepad.GamepadViewModel
import com.example.gamepad.ui.GamepadScreen
import com.example.ui.theme.BTGamepadTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GamepadViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        setContent {
            BTGamepadTheme {
                val gamepadState by viewModel.gamepadState.collectAsStateWithLifecycle()
                val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
                val packetsSent by viewModel.packetsSent.collectAsStateWithLifecycle()
                val pairedDevices by viewModel.pairedDevices.collectAsStateWithLifecycle()
                val hasBluetoothPermission by viewModel.hasBluetoothPermission.collectAsStateWithLifecycle()
                val isBluetoothEnabled by viewModel.isBluetoothEnabled.collectAsStateWithLifecycle()

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions(),
                ) {
                    viewModel.refreshBluetoothEnvironment()
                }

                val enableBluetoothLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult(),
                ) {
                    viewModel.refreshBluetoothEnvironment()
                }

                // Request runtime Bluetooth permissions on Android 12+ on first launch if needed.
                LaunchedEffect(Unit) {
                    val required = BluetoothGamepadClient.requiredPermissions()
                    if (required.isNotEmpty() && !hasBluetoothPermission) {
                        permissionLauncher.launch(required)
                    } else {
                        viewModel.refreshBluetoothEnvironment()
                    }
                }

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> {
                                hideSystemBars()
                                viewModel.refreshBluetoothEnvironment()
                            }
                            Lifecycle.Event.ON_STOP -> {
                                viewModel.resetInputs()
                            }
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                GamepadScreen(
                    gamepadState = gamepadState,
                    connectionState = connectionState,
                    packetsSent = packetsSent,
                    pairedDevices = pairedDevices,
                    hasBluetoothPermission = hasBluetoothPermission,
                    isBluetoothEnabled = isBluetoothEnabled,
                    isBluetoothSupported = viewModel.isBluetoothSupported,
                    onLeftStickMove = viewModel::setLeftStick,
                    onRightStickMove = viewModel::setRightStick,
                    onButtonChange = viewModel::setButton,
                    onDpadChange = viewModel::setDpad,
                    onSelectDevice = viewModel::connectToDevice,
                    onDisconnect = viewModel::disconnect,
                    onRefreshDevices = viewModel::refreshBluetoothEnvironment,
                    onRequestPermission = {
                        val required = BluetoothGamepadClient.requiredPermissions()
                        if (required.isNotEmpty()) {
                            permissionLauncher.launch(required)
                        } else {
                            viewModel.refreshBluetoothEnvironment()
                        }
                    },
                    onRequestEnableBluetooth = {
                        if (hasBluetoothPermission) {
                            enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                        } else {
                            val required = BluetoothGamepadClient.requiredPermissions()
                            if (required.isNotEmpty()) {
                                permissionLauncher.launch(required)
                            }
                        }
                    },
                    onOpenBluetoothSettings = {
                        startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                    },
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
        }
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
