package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.gamepad.ConnectionState
import com.example.gamepad.GamepadState
import com.example.gamepad.PairedDeviceInfo
import com.example.gamepad.ui.GamepadScreen
import com.example.ui.theme.BTGamepadTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h400dp-land-xxhdpi")
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun readAppNameFromContext_matchesUpdatedName() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("BT Gamepad", appName)
    }

    @Test
    fun gamepadScreen_rendersControlsAndOpensPairedDevicesDialog() {
        composeTestRule.setContent {
            BTGamepadTheme {
                GamepadScreen(
                    gamepadState = GamepadState(),
                    connectionState = ConnectionState.Disconnected,
                    packetsSent = 0L,
                    pairedDevices = listOf(
                        PairedDeviceInfo("Gaming-PC", "AA:BB:CC:DD:EE:FF", isComputer = true),
                    ),
                    hasBluetoothPermission = true,
                    isBluetoothEnabled = true,
                    isBluetoothSupported = true,
                    onLeftStickMove = { _, _ -> },
                    onRightStickMove = { _, _ -> },
                    onButtonChange = { _, _ -> },
                    onDpadChange = { _, _, _, _ -> },
                    onSelectDevice = {},
                    onDisconnect = {},
                    onRefreshDevices = {},
                    onRequestPermission = {},
                    onRequestEnableBluetooth = {},
                    onOpenBluetoothSettings = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("left_joystick").assertIsDisplayed()
        composeTestRule.onNodeWithTag("right_joystick").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dpad").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_a").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_b").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_x").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_y").assertIsDisplayed()

        composeTestRule.onNodeWithTag("btn_telemetry_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("telemetry_strip").assertIsDisplayed()

        composeTestRule.onNodeWithTag("bt_device_picker_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("paired_devices_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("device_row_AA:BB:CC:DD:EE:FF").assertIsDisplayed()
    }
}
