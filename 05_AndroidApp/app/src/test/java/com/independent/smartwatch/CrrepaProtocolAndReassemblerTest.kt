package com.independent.smartwatch

import com.independent.smartwatch.protocol.CommandResult
import com.independent.smartwatch.protocol.ControlledCommandEngine
import com.independent.smartwatch.protocol.CrrepaFrameProtocol
import com.independent.smartwatch.protocol.CrrepaFrameReassembler
import com.independent.smartwatch.protocol.CrrepaGattUuids
import com.independent.smartwatch.protocol.ProtocolError
import com.independent.smartwatch.protocol.WatchProtocolEvent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrrepaProtocolAndReassemblerTest {
    @Test
    fun encodeAndDecodeShortFrame() {
        val proto = CrrepaFrameProtocol()
        val encoded = proto.encodeFrame(0x31, byteArrayOf(0x01, 0x02), chunkSize = 20)
        assertArrayEquals(byteArrayOf(0xFE.toByte(), 0xEA.toByte(), 0x10, 0x07, 0x31, 0x01, 0x02), encoded)

        val events = proto.onCharacteristicChanged(CrrepaGattUuids.CHAR_FEE3_NOTIFY, encoded)
        assertEquals(1, events.size)
        val frame = events[0] as WatchProtocolEvent.CrrepaFrame
        assertEquals(0x31, frame.opcode)
        assertArrayEquals(byteArrayOf(0x01, 0x02), frame.payload)
    }

    @Test
    fun reassembleSplitAndMultiFrame() {
        val reassembler = CrrepaFrameReassembler()
        val f1 = byteArrayOf(0xFE.toByte(), 0xEA.toByte(), 0x10, 0x06, 0x32, 0xAA.toByte())
        val f2 = byteArrayOf(0xFE.toByte(), 0xEA.toByte(), 0x10, 0x05, 0x33)

        // Split f1 across two chunks, with f2 appended to second chunk
        assertTrue(reassembler.feed(f1.copyOfRange(0, 3)).isEmpty())
        val events = reassembler.feed(f1.copyOfRange(3, f1.size) + f2)
        assertEquals(2, events.size)
        assertEquals(0x32, (events[0] as WatchProtocolEvent.CrrepaFrame).opcode)
        assertEquals(0x33, (events[1] as WatchProtocolEvent.CrrepaFrame).opcode)
    }

    @Test
    fun extendedLengthFrame260Bytes() {
        val proto = CrrepaFrameProtocol()
        val payload = ByteArray(255) { it.toByte() }
        val encoded = proto.encodeFrame(0x47, payload, chunkSize = 244)
        assertEquals(0x21.toByte(), encoded[2])
        assertEquals(0x04.toByte(), encoded[3])

        val events = proto.onCharacteristicChanged(CrrepaGattUuids.CHAR_FEE3_NOTIFY, encoded)
        assertEquals(1, events.size)
        val frame = events[0] as WatchProtocolEvent.CrrepaFrame
        assertEquals(0x47, frame.opcode)
        assertEquals(255, frame.payload.size)
    }

    @Test
    fun invalidPrefixAndInvalidLengthEmitErrors() {
        val reassembler = CrrepaFrameReassembler()
        val badPrefix = reassembler.feed(byteArrayOf(0x11, 0x22, 0x33, 0x44))
        assertTrue((badPrefix[0] as WatchProtocolEvent.Error).error is ProtocolError.InvalidPrefix)

        val badLen = reassembler.feed(byteArrayOf(0xFE.toByte(), 0xEA.toByte(), 0x10, 0x03, 0x32))
        assertTrue((badLen[0] as WatchProtocolEvent.Error).error is ProtocolError.InvalidLength)
    }

    @Test
    fun commandEngineBlocksUnvalidatedCommands() = runTest {
        val engine = ControlledCommandEngine(CrrepaFrameProtocol())
        val result = engine.execute("FACTORY_RESET", isConnected = true) { true }
        assertTrue(result is CommandResult.BlockedUnvalidated)
    }
}
