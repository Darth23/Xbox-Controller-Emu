package com.example.gamepad

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class GamepadStateTest {

    @Test
    fun neutralState_producesValid17BytePacketWithXorChecksum() {
        val packet = GamepadState().toPacket()

        assertEquals(17, packet.size)
        assertEquals(0xAA.toByte(), packet[0])
        for (i in 1..15) {
            assertEquals(0.toByte(), packet[i])
        }
        assertEquals(0xAA.toByte(), packet[16])
    }

    @Test
    fun allButtonsAndAxes_serializeInLittleEndianWithCorrectBitmaskAndChecksum() {
        val state = GamepadState(
            a = true,
            b = true,
            x = true,
            y = true,
            lb = true,
            rb = true,
            view = true,
            menu = true,
            l3 = true,
            r3 = true,
            dpadUp = true,
            dpadDown = true,
            dpadLeft = true,
            dpadRight = true,
            leftStickX = 1.0f,
            leftStickY = -1.0f,
            rightStickX = 0.5f,
            rightStickY = -0.5f,
            leftTrigger = 1.0f,
            rightTrigger = 0.0f,
        )

        val packet = state.toPacket()
        val buf = ByteBuffer.wrap(packet).order(ByteOrder.LITTLE_ENDIAN)

        assertEquals(0xAA.toByte(), buf.get(0))
        // 14 bits set: 0x3FFF
        assertEquals(0x3FFF, buf.getShort(1).toInt() and 0xFFFF)
        assertEquals(32767, buf.getShort(3).toInt())
        assertEquals(-32767, buf.getShort(5).toInt())
        assertEquals(16384, buf.getShort(7).toInt())
        assertEquals(-16383, buf.getShort(9).toInt())
        assertEquals(255, buf.get(11).toInt() and 0xFF)
        assertEquals(0, buf.get(12).toInt() and 0xFF)
        assertEquals(0, buf.get(13).toInt())
        assertEquals(0, buf.get(14).toInt())
        assertEquals(0, buf.get(15).toInt())

        var expectedXor = 0
        for (i in 0 until 16) {
            expectedXor = expectedXor xor (packet[i].toInt() and 0xFF)
        }
        assertEquals(expectedXor.toByte(), packet[16])
    }

    @Test
    fun individualButtonBits_matchSpecificationOffsets() {
        assertEquals(0x0001, GamepadState(a = true).toButtonMask())
        assertEquals(0x0002, GamepadState(b = true).toButtonMask())
        assertEquals(0x0004, GamepadState(x = true).toButtonMask())
        assertEquals(0x0008, GamepadState(y = true).toButtonMask())
        assertEquals(0x0010, GamepadState(lb = true).toButtonMask())
        assertEquals(0x0020, GamepadState(rb = true).toButtonMask())
        assertEquals(0x0040, GamepadState(view = true).toButtonMask())
        assertEquals(0x0080, GamepadState(menu = true).toButtonMask())
        assertEquals(0x0100, GamepadState(l3 = true).toButtonMask())
        assertEquals(0x0200, GamepadState(r3 = true).toButtonMask())
        assertEquals(0x0400, GamepadState(dpadUp = true).toButtonMask())
        assertEquals(0x0800, GamepadState(dpadDown = true).toButtonMask())
        assertEquals(0x1000, GamepadState(dpadLeft = true).toButtonMask())
        assertEquals(0x2000, GamepadState(dpadRight = true).toButtonMask())
    }

    @Test
    fun zeroAllocationBuffer_matchesToPacketExactly() {
        val state = GamepadState(
            a = true,
            rb = true,
            dpadLeft = true,
            leftStickX = -0.75f,
            rightStickY = 0.25f,
            leftTrigger = 0.5f,
            rightTrigger = 1.0f,
        )
        val expected = state.toPacket()
        val reusable = ByteArray(17)
        val buffer = ByteBuffer.wrap(reusable).order(ByteOrder.LITTLE_ENDIAN)
        state.writeToBuffer(buffer, reusable)

        assertEquals(expected.toList(), reusable.toList())
    }
}
