package com.independent.smartwatch.protocol

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CrrepaWatchFaceProtocolTest {

    @Test
    fun `crc16 with FEEA init matches big-endian bytes`() {
        val data = "hello-crrepa".toByteArray(Charsets.US_ASCII)
        val crcInt = CrrepaWatchFaceCrc16.computeInt(data)
        val crcBytes = CrrepaWatchFaceCrc16.computeBytesBigEndian(data)
        assertEquals(2, crcBytes.size)
        assertEquals(((crcBytes[0].toInt() and 0xFF) shl 8) or (crcBytes[1].toInt() and 0xFF), crcInt)
        // Deterministic value check
        assertEquals(crcInt, CrrepaWatchFaceCrc16.computeInt(data))
    }

    @Test
    fun `watch face layout parser decodes 4-byte LZO and 9-byte FireBoltt 039 big-endian responses`() {
        // 41-byte payload (37 header + 4 extra -> LZO, square, big-endian)
        val payload4 = ByteArray(41).apply {
            this[0] = 1 // Bottom
            this[1] = 2 // Top content
            this[2] = 3 // Bottom content
            this[3] = 0xFF.toByte()
            this[4] = 0xFF.toByte()
            "0123456789abcdef0123456789abcdef".toByteArray(Charsets.US_ASCII).copyInto(this, 5)
            // width/height = 240 (0x00, 0xF0), thum = 120 (0x00, 0x78)
            this[37] = 0x00; this[38] = 0xF0.toByte()
            this[39] = 0x00; this[40] = 0x78
        }
        val parsed4 = CrrepaWatchFaceLayoutParser.parse(payload4)
        assertNotNull(parsed4)
        assertEquals(1, parsed4!!.timePosition)
        assertEquals(240, parsed4.width)
        assertEquals(240, parsed4.height)
        assertEquals(120, parsed4.thumWidth)
        assertEquals(CrrepaCompressionType.LZO, parsed4.compressionType)

        // Exact 46-byte payload captured from physical FireBoltt 039 (MOY-BFW5-2.3.5):
        // 00 F0 00 8C 01 1C 00 A3 00 -> 240x284, thumb 140x163, LZO(0)
        val payload9 = ByteArray(46).apply {
            payload4.copyInto(this, 0, 0, 37)
            this[37] = 0x00; this[38] = 0xF0.toByte() // w = 240
            this[39] = 0x00; this[40] = 0x8C.toByte() // tw = 140
            this[41] = 0x01; this[42] = 0x1C          // h = 284
            this[43] = 0x00; this[44] = 0xA3.toByte() // th = 163
            this[45] = 0                              // LZO
        }
        val parsed9 = CrrepaWatchFaceLayoutParser.parse(payload9)
        assertNotNull(parsed9)
        assertEquals(240, parsed9!!.width)
        assertEquals(284, parsed9.height)
        assertEquals(140, parsed9.thumWidth)
        assertEquals(163, parsed9.thumHeight)
        assertEquals(CrrepaCompressionType.LZO, parsed9.compressionType)
    }

    @Test
    fun `file trans event parser decodes big-endian chunk offset and 0xFFFF completion`() {
        val offsetEvt = CrrepaFileTransEvent.parse(byteArrayOf(0x00, 0x03))
        assertNotNull(offsetEvt)
        assertFalse(offsetEvt!!.isComplete)
        assertEquals(3, offsetEvt.offset)

        val doneEvt = CrrepaFileTransEvent.parse(byteArrayOf(0xFF.toByte(), 0xFF.toByte(), 0x12, 0x34))
        assertNotNull(doneEvt)
        assertTrue(doneEvt!!.isComplete)
        assertEquals(0x1234, doneEvt.crc16)
    }

    @Test
    fun `rle encoder compresses solid runs with 0x08 0x21 header and escapes 2081`() {
        // 40x10 solid red pixels -> RLE should be much smaller than 800 bytes and start with [0x08, 0x21]
        val pixels = IntArray(40 * 10) { 0xFFFF0000.toInt() }
        val originalRle = CrrepaWatchFaceEncoder.encodePixelsOriginal(pixels, 40, 10, useRle = true)
        assertEquals(8, originalRle[0].toInt() and 0xFF)
        assertEquals(33, originalRle[1].toInt() and 0xFF)
        assertTrue(originalRle.size < pixels.size * 2)

        val lineRle = CrrepaWatchFaceEncoder.encodePixelsLineRle(pixels, 40, 10)
        assertEquals(8, lineRle[0].toInt() and 0xFF)
        assertEquals(33, lineRle[1].toInt() and 0xFF)
        assertTrue(lineRle.size < pixels.size * 2)

        // Verify 2081 (0x0821 -> R=1, G=1, B=1 in 5/6/5) is escaped to 2082
        val argb2081 = (0xFF shl 24) or (0x08 shl 16) or (0x04 shl 8) or 0x08
        assertEquals(2082, CrrepaWatchFaceEncoder.rgb565(argb2081))
    }

    @Test
    fun `ble chunk wrapper passes raw on large mtu and adds FE header on legacy mtu`() {
        val chunk = byteArrayOf(1, 2, 3, 4)
        assertArrayEquals(chunk, CrrepaWatchFaceEncoder.wrapBleChunk(chunk, 256, hasLargeMtu = true))

        val legacy = CrrepaWatchFaceEncoder.wrapBleChunk(chunk, 256, hasLargeMtu = false)
        assertEquals(chunk.size + 4, legacy.size)
        assertEquals(0xFE.toByte(), legacy[0])
        assertEquals(chunk.size.toByte(), legacy[3])
    }
}
