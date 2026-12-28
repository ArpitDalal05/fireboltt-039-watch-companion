package com.independent.smartwatch.protocol

import android.graphics.Bitmap
import com.crrepa.ble.lzo.MiniLzoHelper
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest

/**
 * Direct Kotlin port of Da Fit's RGB565 / RLE watch-face bitmap encoder:
 * - `com.crrepa.ble.util.RGBUtils.rgb565`
 * - `R4.b` + `R4.c` (ORIGINAL / RGB_DEDUPLICATION)
 * - `L4.d` (LZO line-table RLE)
 * - `com.crrepa.n0.i` (BLE chunk wrapper)
 */
object CrrepaWatchFaceEncoder {
    private const val COMPRESSION_HEAD = 2081 // 0x0821 -> [0x08, 0x21]

    fun rgb565(argb: Int): Int {
        val r = (((argb ushr 16) and 0xFF) ushr 3) and 0x1F
        val g = (((argb ushr 8) and 0xFF) ushr 2) and 0x3F
        val b = ((argb and 0xFF) ushr 3) and 0x1F
        val value = (r shl 11) + (g shl 5) + b
        return if (value == COMPRESSION_HEAD) value + 1 else value
    }

    /**
     * Port of `R4.b.a(Bitmap, boolean)` + `R4.c.f()`.
     * Encodes pixels to big-endian RGB565, optionally RLE-compressed with `[0x08, 0x21]` header
     * when RLE is smaller than raw RGB565.
     */
    fun encodeBitmapOriginal(bitmap: Bitmap, useRle: Boolean = true): ByteArray {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        return encodePixelsOriginal(pixels, width, height, useRle)
    }

    fun encodePixelsOriginal(pixels: IntArray, width: Int, height: Int, useRle: Boolean = true): ByteArray {
        val raw = ByteArray(width * height * 2)
        val rleColors = ArrayList<Int>()
        val rleCounts = ArrayList<Int>()

        var prev = -1
        var run = 0
        for (y in 0 until height) {
            for (x in 0 until width) {
                val idx = y * width + x
                val c = rgb565(pixels[idx])
                raw[idx * 2] = ((c ushr 8) and 0xFF).toByte()
                raw[idx * 2 + 1] = (c and 0xFF).toByte()

                if (useRle) {
                    if (x == 0 && y == 0) {
                        run = 1
                    } else {
                        if (c != prev || run == 255) {
                            rleColors.add(prev)
                            rleCounts.add(run)
                            run = 0
                        }
                        run++
                        if (y == height - 1 && x == width - 1) {
                            rleColors.add(c)
                            rleCounts.add(run)
                        }
                    }
                    prev = c
                }
            }
        }

        if (!useRle || rleColors.isEmpty()) return raw
        val rleSize = rleColors.size * 3 + 2
        if (raw.size < rleSize) return raw

        val rle = ByteArray(rleSize)
        rle[0] = 8
        rle[1] = 33 // 0x21
        for (i in rleColors.indices) {
            val c = rleColors[i]
            val base = i * 3 + 2
            rle[base] = ((c ushr 8) and 0xFF).toByte()
            rle[base + 1] = (c and 0xFF).toByte()
            rle[base + 2] = (rleCounts[i] and 0xFF).toByte()
        }
        return rle
    }

    /**
     * Port of `L4.d.a(Bitmap)` (LZO compression type: line-offset table + RLE `[0x08, 0x21]`,
     * falling back to raw big-endian RGB565 if compressed size >= raw or > 65535).
     */
    fun encodeBitmapLineRle(bitmap: Bitmap): ByteArray {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        return encodePixelsLineRle(pixels, width, height)
    }

    fun encodePixelsLineRle(pixels: IntArray, width: Int, height: Int): ByteArray {
        var canCompress = width >= 30
        val raw = ByteArray(width * height * 2)
        val rleColors = ArrayList<Int>()
        val rleCounts = ArrayList<Int>()
        val lineByteLengths = IntArray(height)

        for (y in 0 until height) {
            var prev = rgb565(pixels[y * width])
            raw[y * width * 2] = ((prev ushr 8) and 0xFF).toByte()
            raw[y * width * 2 + 1] = (prev and 0xFF).toByte()

            var lineBytes = 0
            var run = 1
            for (x in 1 until width) {
                val idx = y * width + x
                val c = rgb565(pixels[idx])
                raw[idx * 2] = ((c ushr 8) and 0xFF).toByte()
                raw[idx * 2 + 1] = (c and 0xFF).toByte()

                if (c == prev) {
                    run++
                    if (run > 255) {
                        rleColors.add(prev)
                        rleCounts.add(255)
                        lineBytes += 3
                        run = 1
                    }
                } else {
                    rleColors.add(prev)
                    rleCounts.add(run)
                    lineBytes += 3
                    run = 1
                    prev = c
                }
                if (x == width - 1) {
                    rleColors.add(prev)
                    rleCounts.add(run)
                    lineBytes += 3
                }
            }
            lineByteLengths[y] = lineBytes
        }

        var totalLength = height * 2 + 2
        for (y in 0 until height) {
            totalLength += lineByteLengths[y]
            if (totalLength > 65535) {
                canCompress = false
                break
            }
        }
        if (!canCompress || totalLength >= raw.size) return raw

        val out = ByteArray(totalLength)
        out[0] = 8
        out[1] = 33
        for (y in 0 until height) {
            val len = lineByteLengths[y]
            out[y * 2 + 2] = ((len ushr 8) and 0xFF).toByte()
            out[y * 2 + 3] = (len and 0xFF).toByte()
        }
        val dataStart = height * 2 + 2
        for (i in rleColors.indices) {
            val c = rleColors[i]
            val pos = dataStart + i * 3
            out[pos] = ((c ushr 8) and 0xFF).toByte()
            out[pos + 1] = (c and 0xFF).toByte()
            out[pos + 2] = (rleCounts[i] and 0xFF).toByte()
        }
        return out
    }

    /**
     * Encodes main watch-face bitmap + optional thumbnail bitmap according to [compressionType],
     * matching Da Fit's `com.crrepa.f1.i.a(i$b)` switch table from `classes6.dex`:
     * - `LZO (0)` -> `L4.e`: raw big-endian RGB565 -> `MiniLzoHelper().compress("wf.bin", "wf_lzo.bin")`
     * - `RGB_LINE (2)` -> `L4.d`: line-table RLE (`[0x08, 0x21]`)
     * - `ORIGINAL (255)` / `RGB_DEDUPLICATION (1)` -> `L4.b`: `R4.b` / `R4.c`
     */
    fun encodeWatchFace(
        mainBitmap: Bitmap,
        thumbBitmap: Bitmap?,
        compressionType: CrrepaCompressionType,
        workDir: File? = null
    ): ByteArray {
        if (compressionType == CrrepaCompressionType.LZO && workDir != null) {
            val rawOut = ByteArrayOutputStream()
            rawOut.write(encodeBitmapOriginal(mainBitmap, useRle = false))
            if (thumbBitmap != null) {
                rawOut.write(encodeBitmapOriginal(thumbBitmap, useRle = false))
            }
            val wfDir = File(workDir, "crrepa_wf").apply { mkdirs() }
            val rawFile = File(wfDir, "wf.bin")
            val lzoFile = File(wfDir, "wf_lzo.bin")
            if (lzoFile.exists()) lzoFile.delete()
            rawFile.writeBytes(rawOut.toByteArray())
            val rc = MiniLzoHelper().compress(rawFile.absolutePath, lzoFile.absolutePath)
            if (lzoFile.exists() && lzoFile.length() > 0L) {
                return lzoFile.readBytes()
            }
            throw IllegalStateException("MiniLzoHelper.compress failed (rc=$rc)")
        }

        val out = ByteArrayOutputStream()
        val encodeOne: (Bitmap) -> ByteArray = { bmp ->
            when (compressionType) {
                CrrepaCompressionType.RGB_LINE -> encodeBitmapLineRle(bmp)
                CrrepaCompressionType.RGB_DEDUPLICATION,
                CrrepaCompressionType.ORIGINAL -> encodeBitmapOriginal(bmp, useRle = false)
                else -> encodeBitmapOriginal(bmp, useRle = false)
            }
        }
        out.write(encodeOne(mainBitmap))
        if (thumbBitmap != null) {
            out.write(encodeOne(thumbBitmap))
        }
        return out.toByteArray()
    }

    /**
     * Port of `com.crrepa.n0.i.a(byte[], int)` for wrapping a `0x6E` BLE chunk.
     * When [hasLargeMtu] is true (negotiated MTU > 23), returns [chunk] raw.
     */
    fun wrapBleChunk(chunk: ByteArray, chunkCapacity: Int, hasLargeMtu: Boolean): ByteArray {
        if (hasLargeMtu) return chunk
        val crc = CrrepaWatchFaceCrc16.computeBytesBigEndian(chunk)
        return if (chunkCapacity == 64) {
            ByteArray(chunk.size + crc.size + 3).apply {
                this[0] = 0xFF.toByte()
                this[1] = 0xFF.toByte()
                crc.copyInto(this, 2)
                this[crc.size + 2] = chunk.size.toByte()
                chunk.copyInto(this, crc.size + 3)
            }
        } else {
            ByteArray(chunk.size + crc.size + 2).apply {
                this[0] = 0xFE.toByte()
                crc.copyInto(this, 1)
                this[crc.size + 1] = chunk.size.toByte()
                chunk.copyInto(this, crc.size + 2)
            }
        }
    }

    fun md5Hex32(data: ByteArray): String {
        val digest = MessageDigest.getInstance("MD5").digest(data)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
