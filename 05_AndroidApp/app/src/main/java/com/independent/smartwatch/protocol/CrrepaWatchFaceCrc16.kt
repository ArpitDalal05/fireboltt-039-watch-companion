package com.independent.smartwatch.protocol

/**
 * Direct Kotlin port of Da Fit `com.crrepa.n0.e` (CRC-16) and `Y4.C2756b` (`CRPWatchFaceLayoutInfo`).
 */
object CrrepaWatchFaceCrc16 {
    const val INIT_FEEA = 0xFEEA // 65258

    fun computeInt(data: ByteArray, initCrc: Int = INIT_FEEA): Int {
        var crc = initCrc and 0xFFFF
        for (b in data) {
            crc = (((crc shl 8) and 0xFF00) or ((crc ushr 8) and 0xFF)) and 0xFFFF
            crc = crc xor (b.toInt() and 0xFF)
            crc = crc xor ((crc and 0xFF) ushr 4)
            crc = crc xor ((crc shl 8) shl 4)
            crc = crc and 0xFFFF
            crc = crc xor (((crc and 0xFF) shl 4) shl 1)
            crc = crc and 0xFFFF
        }
        return crc and 0xFFFF
    }

    fun computeBytesBigEndian(data: ByteArray, initCrc: Int = INIT_FEEA): ByteArray {
        val crc = computeInt(data, initCrc)
        return byteArrayOf(((crc ushr 8) and 0xFF).toByte(), (crc and 0xFF).toByte())
    }
}

enum class CrrepaCompressionType(val code: Int) {
    LZO(0),
    RGB_DEDUPLICATION(1),
    RGB_LINE(2),
    BLUETRUM(3),
    RTK_8773(4),
    JIELI(5),
    JIELI_707(21),
    SIFLI(254),
    ORIGINAL(255);

    companion object {
        fun fromCode(code: Int): CrrepaCompressionType? = entries.firstOrNull { it.code == code }
    }
}

data class CrrepaWatchFaceLayoutInfo(
    val timePosition: Int,
    val timeTopContent: Int,
    val timeBottomContent: Int,
    val textColor: Int,
    val backgroundPictureMd5: String,
    val width: Int,
    val height: Int,
    val thumWidth: Int,
    val thumHeight: Int,
    val compressionType: CrrepaCompressionType
)

/**
 * Direct Kotlin port of `Y4.C2756b.a(byte[])` for parsing `0x39` watch-face layout response.
 * Uses `ByteUtils.twoBytes2int(b0, b1)` which is BIG-ENDIAN: `((b0 & 0xFF) << 8) + (b1 & 0xFF)`.
 */
object CrrepaWatchFaceLayoutParser {
    private fun twoBytes2Int(high: Byte, low: Byte): Int =
        ((high.toInt() and 0xFF) shl 8) + (low.toInt() and 0xFF)

    fun parse(payload: ByteArray): CrrepaWatchFaceLayoutInfo? {
        if (payload.size < 37) return null
        val timePos = payload[0].toInt() and 0xFF
        val top = payload[1].toInt() and 0xFF
        val bottom = payload[2].toInt() and 0xFF
        val textColor = twoBytes2Int(payload[3], payload[4])
        val md5 = payload.copyOfRange(5, 37)
            .takeWhile { it != 0.toByte() }
            .toByteArray()
            .toString(Charsets.US_ASCII)
        val extraLen = payload.size - 37
        return when (extraLen) {
            4 -> {
                val size = twoBytes2Int(payload[37], payload[38])
                val thum = twoBytes2Int(payload[39], payload[40])
                CrrepaWatchFaceLayoutInfo(
                    timePosition = timePos,
                    timeTopContent = top,
                    timeBottomContent = bottom,
                    textColor = textColor,
                    backgroundPictureMd5 = md5,
                    width = size,
                    height = size,
                    thumWidth = thum,
                    thumHeight = thum,
                    compressionType = CrrepaCompressionType.LZO
                )
            }
            9 -> {
                val w = twoBytes2Int(payload[37], payload[38])
                val tw = twoBytes2Int(payload[39], payload[40])
                val h = twoBytes2Int(payload[41], payload[42])
                val th = twoBytes2Int(payload[43], payload[44])
                val comp = CrrepaCompressionType.fromCode(payload[45].toInt() and 0xFF)
                    ?: CrrepaCompressionType.ORIGINAL
                CrrepaWatchFaceLayoutInfo(
                    timePosition = timePos,
                    timeTopContent = top,
                    timeBottomContent = bottom,
                    textColor = textColor,
                    backgroundPictureMd5 = md5,
                    width = w,
                    height = h,
                    thumWidth = tw,
                    thumHeight = th,
                    compressionType = comp
                )
            }
            else -> CrrepaWatchFaceLayoutInfo(
                timePosition = timePos,
                timeTopContent = top,
                timeBottomContent = bottom,
                textColor = textColor,
                backgroundPictureMd5 = md5,
                width = 240,
                height = 240,
                thumWidth = 0,
                thumHeight = 0,
                compressionType = CrrepaCompressionType.ORIGINAL
            )
        }
    }
}

/**
 * Direct Kotlin port of `C4.a` (`BleFileTransEvent`) for `0x6E` and `0xB7` watch-face transfer responses.
 */
data class CrrepaFileTransEvent(
    val offset: Int,
    val isComplete: Boolean,
    val crc16: Int
) {
    companion object {
        const val COMPLETE_OFFSET = 0xFFFF

        fun parse(payload: ByteArray, isSifli: Boolean = false): CrrepaFileTransEvent? {
            if (payload.size < 2) return null
            if (isSifli) {
                if (payload.size < 4) return null
                val offset = ((payload[3].toInt() and 0xFF) shl 24) or
                    ((payload[2].toInt() and 0xFF) shl 16) or
                    ((payload[1].toInt() and 0xFF) shl 8) or
                    (payload[0].toInt() and 0xFF)
                return CrrepaFileTransEvent(offset = offset, isComplete = false, crc16 = 0)
            }
            val offset = ((payload[0].toInt() and 0xFF) shl 8) + (payload[1].toInt() and 0xFF)
            val complete = offset == COMPLETE_OFFSET
            // Matches C4.a.a(): 4-byte response uses big-endian [2,3]; 2-byte uses [1,0]
            val crc = if (payload.size == 4) {
                ((payload[2].toInt() and 0xFF) shl 8) + (payload[3].toInt() and 0xFF)
            } else {
                ((payload[1].toInt() and 0xFF) shl 8) + (payload[0].toInt() and 0xFF)
            }
            return CrrepaFileTransEvent(offset = offset, isComplete = complete, crc16 = crc)
        }
    }
}
