package com.example.gamepad.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsBluetooth
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.gamepad.ConnectionState
import com.example.gamepad.GamepadButtonType
import com.example.gamepad.GamepadState
import com.example.gamepad.PairedDeviceInfo
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonControlWell
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceElevated
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.CyanStick
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusConnecting
import com.example.ui.theme.StatusDisconnected
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.XboxAmberY
import com.example.ui.theme.XboxBlueX
import com.example.ui.theme.XboxGreenA
import com.example.ui.theme.XboxRedB

@Composable
fun GamepadScreen(
    gamepadState: GamepadState,
    connectionState: ConnectionState,
    packetsSent: Long,
    pairedDevices: List<PairedDeviceInfo>,
    hasBluetoothPermission: Boolean,
    isBluetoothEnabled: Boolean,
    isBluetoothSupported: Boolean,
    onLeftStickMove: (Float, Float) -> Unit,
    onRightStickMove: (Float, Float) -> Unit,
    onButtonChange: (GamepadButtonType, Boolean) -> Unit,
    onDpadChange: (Boolean, Boolean, Boolean, Boolean) -> Unit,
    onSelectDevice: (PairedDeviceInfo) -> Unit,
    onDisconnect: () -> Unit,
    onRefreshDevices: () -> Unit,
    onRequestPermission: () -> Unit,
    onRequestEnableBluetooth: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDeviceDialog by remember { mutableStateOf(false) }
    var showTelemetry by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CarbonVoid)
            .drawBehind {
                // Subtle grip spotlights for visual depth
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(EmeraldPrimary.copy(alpha = 0.06f), Color.Transparent),
                        center = Offset(size.width * 0.16f, size.height * 0.62f),
                        radius = size.height * 0.65f,
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CyanStick.copy(alpha = 0.05f), Color.Transparent),
                        center = Offset(size.width * 0.84f, size.height * 0.62f),
                        radius = size.height * 0.65f,
                    ),
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Shoulder Row + Center Bluetooth & System Controls
            TopControllerBar(
                gamepadState = gamepadState,
                connectionState = connectionState,
                showTelemetry = showTelemetry,
                onToggleTelemetry = { showTelemetry = !showTelemetry },
                onButtonChange = onButtonChange,
                onOpenDevicePicker = {
                    onRefreshDevices()
                    showDeviceDialog = true
                },
                onDisconnect = onDisconnect,
            )

            // Optional collapsible 17-byte binary frame telemetry strip
            AnimatedVisibility(visible = showTelemetry) {
                TelemetryStrip(
                    gamepadState = gamepadState,
                    packetsSent = packetsSent,
                )
            }

            // Main Ergonomic Dual-Zone Controller Surface
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 6.dp),
            ) {
                val stickDiameter = (minOf(maxHeight * 0.62f, maxWidth * 0.21f)).coerceIn(96.dp, 152.dp)
                val dpadDiameter = (minOf(maxHeight * 0.56f, maxWidth * 0.19f)).coerceIn(88.dp, 138.dp)
                val faceButtonSize = (minOf(maxHeight * 0.23f, maxWidth * 0.08f)).coerceIn(48.dp, 64.dp)

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // LEFT HALF: Left Analog Stick (+L3) and D-Pad
                    LeftControlCluster(
                        gamepadState = gamepadState,
                        stickDiameter = stickDiameter,
                        dpadDiameter = dpadDiameter,
                        onLeftStickMove = onLeftStickMove,
                        onButtonChange = onButtonChange,
                        onDpadChange = onDpadChange,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    // RIGHT HALF: ABXY Diamond and Right Analog Stick (+R3)
                    RightControlCluster(
                        gamepadState = gamepadState,
                        stickDiameter = stickDiameter,
                        faceButtonSize = faceButtonSize,
                        onRightStickMove = onRightStickMove,
                        onButtonChange = onButtonChange,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }

    if (showDeviceDialog) {
        PairedDevicesDialog(
            connectionState = connectionState,
            pairedDevices = pairedDevices,
            hasBluetoothPermission = hasBluetoothPermission,
            isBluetoothEnabled = isBluetoothEnabled,
            isBluetoothSupported = isBluetoothSupported,
            onSelectDevice = { device ->
                onSelectDevice(device)
                showDeviceDialog = false
            },
            onDisconnect = onDisconnect,
            onRefresh = onRefreshDevices,
            onRequestPermission = onRequestPermission,
            onRequestEnableBluetooth = onRequestEnableBluetooth,
            onOpenBluetoothSettings = onOpenBluetoothSettings,
            onDismiss = { showDeviceDialog = false },
        )
    }
}

@Composable
private fun TopControllerBar(
    gamepadState: GamepadState,
    connectionState: ConnectionState,
    showTelemetry: Boolean,
    onToggleTelemetry: () -> Unit,
    onButtonChange: (GamepadButtonType, Boolean) -> Unit,
    onOpenDevicePicker: () -> Unit,
    onDisconnect: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
    ) {
        val compactTop = maxWidth < 660.dp
        val triggerWidth = if (compactTop) 64.dp else 82.dp
        val bumperWidth = if (compactTop) 60.dp else 76.dp
        val systemBtnWidth = if (compactTop) 52.dp else 62.dp
        val barGap = if (compactTop) 4.dp else 8.dp

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Top-Left: LT & LB
            Row(
                horizontalArrangement = Arrangement.spacedBy(barGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShoulderButton(
                    label = stringResource(R.string.label_lt),
                    pressed = gamepadState.leftTrigger > 0.5f,
                    isTrigger = true,
                    onPressChange = { onButtonChange(GamepadButtonType.LT, it) },
                    accentColor = EmeraldPrimary,
                    modifier = Modifier.size(width = triggerWidth, height = 48.dp),
                )
                ShoulderButton(
                    label = stringResource(R.string.label_lb),
                    pressed = gamepadState.lb,
                    isTrigger = false,
                    onPressChange = { onButtonChange(GamepadButtonType.LB, it) },
                    accentColor = CyanStick,
                    modifier = Modifier.size(width = bumperWidth, height = 48.dp),
                )
            }

            // Top-Center: View, Bluetooth Status / Picker, Telemetry Toggle, Menu
            Row(
                horizontalArrangement = Arrangement.spacedBy(barGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GamepadButton(
                    label = stringResource(R.string.label_view),
                    pressed = gamepadState.view,
                    onPressChange = { onButtonChange(GamepadButtonType.VIEW, it) },
                    accentColor = TextPrimary,
                    shape = RoundedCornerShape(12.dp),
                    fontSize = 11.sp,
                    contentDescriptionText = stringResource(R.string.cd_view_button),
                    testTagName = "btn_view",
                    modifier = Modifier.size(width = systemBtnWidth, height = 48.dp),
                )

                BluetoothStatusPill(
                    connectionState = connectionState,
                    onClick = onOpenDevicePicker,
                    onDisconnectClick = onDisconnect,
                )

                IconButton(
                    onClick = onToggleTelemetry,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (showTelemetry) EmeraldPrimary.copy(alpha = 0.16f) else CarbonControlWell)
                        .border(
                            width = 1.dp,
                            color = if (showTelemetry) EmeraldPrimary else CarbonBorder,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .testTag("btn_telemetry_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Terminal,
                        contentDescription = stringResource(R.string.cd_telemetry_toggle),
                        tint = if (showTelemetry) EmeraldPrimary else TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                GamepadButton(
                    label = stringResource(R.string.label_menu),
                    pressed = gamepadState.menu,
                    onPressChange = { onButtonChange(GamepadButtonType.MENU, it) },
                    accentColor = TextPrimary,
                    shape = RoundedCornerShape(12.dp),
                    fontSize = 11.sp,
                    contentDescriptionText = stringResource(R.string.cd_menu_button),
                    testTagName = "btn_menu",
                    modifier = Modifier.size(width = systemBtnWidth, height = 48.dp),
                )
            }

            // Top-Right: RB & RT
            Row(
                horizontalArrangement = Arrangement.spacedBy(barGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShoulderButton(
                    label = stringResource(R.string.label_rb),
                    pressed = gamepadState.rb,
                    isTrigger = false,
                    onPressChange = { onButtonChange(GamepadButtonType.RB, it) },
                    accentColor = CyanStick,
                    modifier = Modifier.size(width = bumperWidth, height = 48.dp),
                )
                ShoulderButton(
                    label = stringResource(R.string.label_rt),
                    pressed = gamepadState.rightTrigger > 0.5f,
                    isTrigger = true,
                    onPressChange = { onButtonChange(GamepadButtonType.RT, it) },
                    accentColor = EmeraldPrimary,
                    modifier = Modifier.size(width = triggerWidth, height = 48.dp),
                )
            }
        }
    }
}

@Composable
private fun BluetoothStatusPill(
    connectionState: ConnectionState,
    onClick: () -> Unit,
    onDisconnectClick: () -> Unit,
) {
    val statusColor by animateColorAsState(
        targetValue = when (connectionState) {
            is ConnectionState.Connected -> StatusConnected
            is ConnectionState.Connecting -> StatusConnecting
            is ConnectionState.Error -> StatusError
            ConnectionState.Disconnected -> StatusDisconnected
        },
        label = "bt_status_color",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "bt_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bt_pulse_alpha",
    )

    val statusText = when (connectionState) {
        is ConnectionState.Connected -> connectionState.deviceName
        is ConnectionState.Connecting -> stringResource(R.string.status_connecting)
        is ConnectionState.Error -> stringResource(R.string.status_error)
        ConnectionState.Disconnected -> stringResource(R.string.action_select_device)
    }

    val statusIcon = when (connectionState) {
        is ConnectionState.Connected -> Icons.Filled.BluetoothConnected
        is ConnectionState.Connecting -> Icons.AutoMirrored.Filled.BluetoothSearching
        is ConnectionState.Error -> Icons.Filled.BluetoothDisabled
        ConnectionState.Disconnected -> Icons.Filled.Bluetooth
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CarbonSurfaceElevated)
            .border(1.5.dp, statusColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag("bt_device_picker_button"),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .alpha(if (connectionState is ConnectionState.Connecting) pulseAlpha else 1f)
                .clip(CircleShape)
                .background(statusColor),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = statusIcon,
            contentDescription = stringResource(R.string.cd_bluetooth_status),
            tint = statusColor,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = statusText,
            color = TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 140.dp),
        )
        if (connectionState is ConnectionState.Connected) {
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(
                onClick = onDisconnectClick,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("btn_quick_disconnect"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.action_disconnect),
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun TelemetryStrip(
    gamepadState: GamepadState,
    packetsSent: Long,
) {
    val packet = remember(gamepadState) { gamepadState.toPacket() }
    val hexDump = remember(packet) {
        packet.joinToString(" ") { byte -> "%02X".format(byte.toInt() and 0xFF) }
    }

    Surface(
        color = CarbonControlWell,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CarbonBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .testTag("telemetry_strip"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${stringResource(R.string.label_packet_hex)}: $hexDump",
                color = EmeraldPrimary,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "TX #$packetsSent",
                color = TextSecondary,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun LeftControlCluster(
    gamepadState: GamepadState,
    stickDiameter: Dp,
    dpadDiameter: Dp,
    onLeftStickMove: (Float, Float) -> Unit,
    onButtonChange: (GamepadButtonType, Boolean) -> Unit,
    onDpadChange: (Boolean, Boolean, Boolean, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(start = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left Analog Stick + L3
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AnalogJoystick(
                onMove = onLeftStickMove,
                accentColor = EmeraldPrimary,
                contentDescriptionText = stringResource(R.string.cd_left_stick),
                testTagName = "left_joystick",
                modifier = Modifier.size(stickDiameter),
            )
            Spacer(modifier = Modifier.height(6.dp))
            GamepadButton(
                label = stringResource(R.string.label_l3),
                pressed = gamepadState.l3,
                onPressChange = { onButtonChange(GamepadButtonType.L3, it) },
                accentColor = EmeraldPrimary,
                shape = RoundedCornerShape(14.dp),
                fontSize = 12.sp,
                testTagName = "btn_l3",
                modifier = Modifier.size(width = 58.dp, height = 48.dp),
            )
        }

        // D-Pad offset slightly lower for authentic Xbox asymmetry
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxHeight()
                .padding(bottom = 8.dp),
        ) {
            DPad(
                up = gamepadState.dpadUp,
                down = gamepadState.dpadDown,
                left = gamepadState.dpadLeft,
                right = gamepadState.dpadRight,
                onDirectionChange = onDpadChange,
                contentDescriptionText = stringResource(R.string.cd_dpad),
                testTagName = "dpad",
                modifier = Modifier.size(dpadDiameter),
            )
        }
    }
}

@Composable
private fun RightControlCluster(
    gamepadState: GamepadState,
    stickDiameter: Dp,
    faceButtonSize: Dp,
    onRightStickMove: (Float, Float) -> Unit,
    onButtonChange: (GamepadButtonType, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(end = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Right Analog Stick + R3 (lower-inner position matching Xbox layout)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
            modifier = Modifier
                .fillMaxHeight()
                .padding(bottom = 8.dp),
        ) {
            AnalogJoystick(
                onMove = onRightStickMove,
                accentColor = CyanStick,
                contentDescriptionText = stringResource(R.string.cd_right_stick),
                testTagName = "right_joystick",
                modifier = Modifier.size(stickDiameter),
            )
            Spacer(modifier = Modifier.height(6.dp))
            GamepadButton(
                label = stringResource(R.string.label_r3),
                pressed = gamepadState.r3,
                onPressChange = { onButtonChange(GamepadButtonType.R3, it) },
                accentColor = CyanStick,
                shape = RoundedCornerShape(14.dp),
                fontSize = 12.sp,
                testTagName = "btn_r3",
                modifier = Modifier.size(width = 58.dp, height = 48.dp),
            )
        }

        // Classic Xbox ABXY Diamond (Y top, X left, B right, A bottom)
        AbxyDiamondCluster(
            gamepadState = gamepadState,
            buttonSize = faceButtonSize,
            onButtonChange = onButtonChange,
        )
    }
}

@Composable
private fun AbxyDiamondCluster(
    gamepadState: GamepadState,
    buttonSize: Dp,
    onButtonChange: (GamepadButtonType, Boolean) -> Unit,
) {
    val diamondGap = 6.dp
    val clusterSize = buttonSize * 2.55f + diamondGap * 2

    Box(
        modifier = Modifier.size(clusterSize),
    ) {
        // Y - Top
        GamepadButton(
            label = "Y",
            pressed = gamepadState.y,
            onPressChange = { onButtonChange(GamepadButtonType.Y, it) },
            accentColor = XboxAmberY,
            fontSize = 18.sp,
            testTagName = "btn_y",
            modifier = Modifier
                .size(buttonSize)
                .align(Alignment.TopCenter),
        )

        // X - Left
        GamepadButton(
            label = "X",
            pressed = gamepadState.x,
            onPressChange = { onButtonChange(GamepadButtonType.X, it) },
            accentColor = XboxBlueX,
            fontSize = 18.sp,
            testTagName = "btn_x",
            modifier = Modifier
                .size(buttonSize)
                .align(Alignment.CenterStart),
        )

        // B - Right
        GamepadButton(
            label = "B",
            pressed = gamepadState.b,
            onPressChange = { onButtonChange(GamepadButtonType.B, it) },
            accentColor = XboxRedB,
            fontSize = 18.sp,
            testTagName = "btn_b",
            modifier = Modifier
                .size(buttonSize)
                .align(Alignment.CenterEnd),
        )

        // A - Bottom
        GamepadButton(
            label = "A",
            pressed = gamepadState.a,
            onPressChange = { onButtonChange(GamepadButtonType.A, it) },
            accentColor = XboxGreenA,
            fontSize = 18.sp,
            testTagName = "btn_a",
            modifier = Modifier
                .size(buttonSize)
                .align(Alignment.BottomCenter),
        )
    }
}

@Composable
fun PairedDevicesDialog(
    connectionState: ConnectionState,
    pairedDevices: List<PairedDeviceInfo>,
    hasBluetoothPermission: Boolean,
    isBluetoothEnabled: Boolean,
    isBluetoothSupported: Boolean,
    onSelectDevice: (PairedDeviceInfo) -> Unit,
    onDisconnect: () -> Unit,
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    onRequestEnableBluetooth: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = CarbonSurface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, CarbonBorder),
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .fillMaxHeight(0.86f)
                .widthIn(max = 560.dp)
                .testTag("paired_devices_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.dialog_devices_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        Text(
                            text = stringResource(R.string.dialog_devices_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_refresh_devices"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.action_refresh),
                                tint = EmeraldPrimary,
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_close_dialog"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = TextSecondary,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (connectionState is ConnectionState.Error) {
                    Surface(
                        color = StatusError.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusError.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                    ) {
                        Text(
                            text = connectionState.message,
                            color = StatusError,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when {
                        !isBluetoothSupported -> {
                            EmptyBluetoothState(
                                title = stringResource(R.string.bt_unsupported_title),
                                body = stringResource(R.string.bt_unsupported_body),
                                actionLabel = null,
                                onAction = {},
                            )
                        }

                        !hasBluetoothPermission -> {
                            EmptyBluetoothState(
                                title = stringResource(R.string.permission_banner_title),
                                body = stringResource(R.string.permission_banner_body),
                                actionLabel = stringResource(R.string.action_grant_permission),
                                onAction = onRequestPermission,
                            )
                        }

                        !isBluetoothEnabled -> {
                            EmptyBluetoothState(
                                title = stringResource(R.string.bt_disabled_title),
                                body = stringResource(R.string.bt_disabled_body),
                                actionLabel = stringResource(R.string.action_enable_bluetooth),
                                onAction = onRequestEnableBluetooth,
                            )
                        }

                        pairedDevices.isEmpty() -> {
                            EmptyBluetoothState(
                                title = stringResource(R.string.empty_devices_title),
                                body = stringResource(R.string.empty_devices_body),
                                actionLabel = stringResource(R.string.action_open_bt_settings),
                                onAction = onOpenBluetoothSettings,
                            )
                        }

                        else -> {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(vertical = 2.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(pairedDevices, key = { it.address }) { device ->
                                    val isConnectedToThis =
                                        connectionState is ConnectionState.Connected &&
                                            connectionState.address == device.address
                                    val isConnectingToThis =
                                        connectionState is ConnectionState.Connecting &&
                                            connectionState.address == device.address

                                    PairedDeviceRow(
                                        device = device,
                                        isConnected = isConnectedToThis,
                                        isConnecting = isConnectingToThis,
                                        onClick = {
                                            if (isConnectedToThis) {
                                                onDisconnect()
                                            } else {
                                                onSelectDevice(device)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onOpenBluetoothSettings,
                        border = BorderStroke(1.dp, CarbonBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("btn_bt_settings"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SettingsBluetooth,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_open_bt_settings),
                            color = TextSecondary,
                        )
                    }

                    if (connectionState is ConnectionState.Connected) {
                        Button(
                            onClick = onDisconnect,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("btn_dialog_disconnect"),
                        ) {
                            Text(
                                text = stringResource(R.string.action_disconnect),
                                color = TextPrimary,
                            )
                        }
                    } else {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.action_close),
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PairedDeviceRow(
    device: PairedDeviceInfo,
    isConnected: Boolean,
    isConnecting: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = when {
        isConnected -> EmeraldPrimary
        isConnecting -> StatusConnecting
        else -> CarbonBorder
    }

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (isConnected) EmeraldPrimary.copy(alpha = 0.12f) else CarbonSurfaceElevated,
        ),
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("device_row_${device.address}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = if (device.isComputer) Icons.Filled.Computer else Icons.Filled.Devices,
                    contentDescription = null,
                    tint = if (isConnected) EmeraldPrimary else TextSecondary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = device.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = device.address,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted,
                    )
                }
            }

            Text(
                text = when {
                    isConnected -> stringResource(R.string.status_connected)
                    isConnecting -> stringResource(R.string.status_connecting)
                    else -> "RFCOMM"
                },
                style = MaterialTheme.typography.labelMedium,
                color = when {
                    isConnected -> EmeraldPrimary
                    isConnecting -> StatusConnecting
                    else -> TextSecondary
                },
            )
        }
    }
}

@Composable
private fun EmptyBluetoothState(
    title: String,
    body: String,
    actionLabel: String?,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Bluetooth,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(40.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
        if (actionLabel != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.height(48.dp),
            ) {
                Text(
                    text = actionLabel,
                    color = CarbonVoid,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
