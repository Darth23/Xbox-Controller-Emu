package com.example.gamepad

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/**
 * Inmutable representation of the virtual Xbox controller state.
 *
 * Normalized ranges:
 * - Analog sticks: -1.0f .. 1.0f (X: -1 left .. +1 right, Y: -1 down .. +1 up)
 * - Triggers (LT / RT): 0.0f .. 1.0f
 * - Digital buttons: Boolean
 */
data class GamepadState(
    val a: Boolean = false,
    val b: Boolean = false,
    val x: Boolean = false,
    val y: Boolean = false,
    val lb: Boolean = false,
    val rb: Boolean = false,
    val view: Boolean = false,
    val menu: Boolean = false,
    val l3: Boolean = false,
    val r3: Boolean = false,
    val dpadUp: Boolean = false,
    val dpadDown: Boolean = false,
    val dpadLeft: Boolean = false,
    val dpadRight: Boolean = false,
    val leftStickX: Float = 0f,
    val leftStickY: Float = 0f,
    val rightStickX: Float = 0f,
    val rightStickY: Float = 0f,
    val leftTrigger: Float = 0f,
    val rightTrigger: Float = 0f,
) {
    /**
     * Builds the 16-bit digital button bitmask matching the binary protocol specification.
     */
    fun toButtonMask(): Int {
        var mask = 0
        if (a) mask = mask or BIT_A
        if (b) mask = mask or BIT_B
        if (x) mask = mask or BIT_X
        if (y) mask = mask or BIT_Y
        if (lb) mask = mask or BIT_LB
        if (rb) mask = mask or BIT_RB
        if (view) mask = mask or BIT_VIEW
        if (menu) mask = mask or BIT_MENU
        if (l3) mask = mask or BIT_L3
        if (r3) mask = mask or BIT_R3
        if (dpadUp) mask = mask or BIT_DPAD_UP
        if (dpadDown) mask = mask or BIT_DPAD_DOWN
        if (dpadLeft) mask = mask or BIT_DPAD_LEFT
        if (dpadRight) mask = mask or BIT_DPAD_RIGHT
        return mask
    }

    /**
     * Serializes the state into a 17-byte Little-Endian packet ready for RFCOMM transmission.
     */
    fun toPacket(): ByteArray {
        val bytes = ByteArray(PACKET_SIZE)
        writeToBuffer(ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN), bytes)
        return bytes
    }

    /**
     * Zero-allocation serializer for use inside the hot Bluetooth transmission loop.
     * [reusableBuffer] must wrap [backingArray] with [ByteOrder.LITTLE_ENDIAN].
     */
    fun writeToBuffer(reusableBuffer: ByteBuffer, backingArray: ByteArray) {
        reusableBuffer.clear()
        reusableBuffer.put(PACKET_HEADER)
        reusableBuffer.putShort(toButtonMask().toShort())
        reusableBuffer.putShort(scaleAxis(leftStickX))
        reusableBuffer.putShort(scaleAxis(leftStickY))
        reusableBuffer.putShort(scaleAxis(rightStickX))
        reusableBuffer.putShort(scaleAxis(rightStickY))
        reusableBuffer.put(scaleTrigger(leftTrigger))
        reusableBuffer.put(scaleTrigger(rightTrigger))
        reusableBuffer.put(0)
        reusableBuffer.put(0)
        reusableBuffer.put(0)

        var xor = 0
        for (i in 0 until CHECKSUM_INDEX) {
            xor = xor xor (backingArray[i].toInt() and 0xFF)
        }
        backingArray[CHECKSUM_INDEX] = xor.toByte()
    }

    companion object {
        const val PACKET_SIZE = 17
        const val PACKET_HEADER: Byte = 0xAA.toByte()
        private const val CHECKSUM_INDEX = 16
        private const val AXIS_MAX = 32767f
        private const val TRIGGER_MAX = 255f

        const val BIT_A = 0x0001
        const val BIT_B = 0x0002
        const val BIT_X = 0x0004
        const val BIT_Y = 0x0008
        const val BIT_LB = 0x0010
        const val BIT_RB = 0x0020
        const val BIT_VIEW = 0x0040
        const val BIT_MENU = 0x0080
        const val BIT_L3 = 0x0100
        const val BIT_R3 = 0x0200
        const val BIT_DPAD_UP = 0x0400
        const val BIT_DPAD_DOWN = 0x0800
        const val BIT_DPAD_LEFT = 0x1000
        const val BIT_DPAD_RIGHT = 0x2000

        fun scaleAxis(normalized: Float): Short {
            val clamped = normalized.coerceIn(-1.0f, 1.0f)
            return (clamped * AXIS_MAX).roundToInt().toShort()
        }

        fun scaleTrigger(normalized: Float): Byte {
            val clamped = normalized.coerceIn(0.0f, 1.0f)
            return (clamped * TRIGGER_MAX).roundToInt().toByte()
        }
    }
}
