package com.independent.smartwatch.protocol

import android.graphics.Bitmap
import com.independent.smartwatch.ble.CrrepaSppClient
import com.independent.smartwatch.diag.DiagnosticLogger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

enum class WatchFaceUploadStage {
    IDLE,
    QUERYING_LAYOUT,
    ENCODING,
    CONNECTING_TRANSPORT,
    UPLOADING,
    VERIFYING_CRC,
    APPLYING_LAYOUT,
    COMPLETED,
    FAILED
}

data class WatchFaceUploadState(
    val stage: WatchFaceUploadStage = WatchFaceUploadStage.IDLE,
    val progressPercent: Int = 0,
    val message: String = "",
    val totalBytes: Int = 0
)

/**
 * Orchestrates full custom watch-face bitmap upload to FireBoltt 039 using Da Fit's verified flow:
 * 1. Query `0x39` (`CRPWatchFaceLayoutInfo`) for exact watch resolution & `CompressionType`.
 * 2. Scale & encode main + thumbnail bitmaps (`CrrepaWatchFaceEncoder`).
 * 3. Upload via Classic BT SPP + `0xB7` (`com.crrepa.n0.d` / `p082e5.a`) when Classic MAC is known,
 *    or fall back to BLE `0x6E` + `FEE5` (`com.crrepa.n0.b` / `com.crrepa.n0.i`).
 * 4. Apply `0x38` (`SET_WATCH_FACE_LAYOUT`) with the real 32-char MD5 of the uploaded `.bin`.
 */
class CrrepaWatchFaceUploader(
    private val logger: DiagnosticLogger,
    private val sppClient: CrrepaSppClient
) {
    private val _state = MutableStateFlow(WatchFaceUploadState())
    val state: StateFlow<WatchFaceUploadState> = _state.asStateFlow()

    @Volatile
    private var pendingLayoutDeferred: CompletableDeferred<CrrepaWatchFaceLayoutInfo?>? = null

    @Volatile
    private var pendingFileEventDeferred: CompletableDeferred<CrrepaFileTransEvent>? = null

    fun onWatchFaceLayoutResponse(payload: ByteArray) {
        val parsed = CrrepaWatchFaceLayoutParser.parse(payload)
        pendingLayoutDeferred?.complete(parsed)
    }

    fun onFileTransEvent(opcode: Int, payload: ByteArray) {
        if (opcode != 0x6E && opcode != 0xB7) return
        val event = CrrepaFileTransEvent.parse(payload) ?: return
        pendingFileEventDeferred?.complete(event)
    }

    fun reset() {
        _state.value = WatchFaceUploadState()
    }

    suspend fun uploadWatchFace(
        sourceBitmap: Bitmap,
        timePosition: Int,
        textColorRgb565: Int = 0xFFFF,
        classicBtMac: String?,
        bleMac: String?,
        currentMtu: Int,
        sendBleCommand: suspend (commandId: String, payload: ByteArray?) -> CommandResult,
        writeMediaBytes: suspend (ByteArray) -> Boolean
    ): Boolean = withContext(Dispatchers.Default) {
        try {
            // 1. Query watch-face layout (0x39)
            _state.value = WatchFaceUploadState(
                stage = WatchFaceUploadStage.QUERYING_LAYOUT,
                progressPercent = 2,
                message = "Querying watch screen layout..."
            )
            val layoutDef = CompletableDeferred<CrrepaWatchFaceLayoutInfo?>()
            pendingLayoutDeferred = layoutDef
            sendBleCommand("QUERY_WATCH_FACE_LAYOUT", null)
            val layout = withTimeoutOrNull(3500L) { layoutDef.await() }
            pendingLayoutDeferred = null

            val targetW = layout?.width?.takeIf { it in 80..600 } ?: 240
            val targetH = layout?.height?.takeIf { it in 80..600 } ?: 280
            val thumW = layout?.thumWidth?.takeIf { it in 40..400 } ?: (targetW / 2)
            val thumH = layout?.thumHeight?.takeIf { it in 40..400 } ?: (targetH / 2)
            val compType = layout?.compressionType ?: CrrepaCompressionType.LZO

            logger.ble(
                "WatchFaceUploader",
                "Target ${targetW}x${targetH} thumb=${thumW}x${thumH} comp=$compType mac=${classicBtMac ?: bleMac}"
            )

            // 2. Encode main + thumbnail bitmaps
            _state.value = WatchFaceUploadState(
                stage = WatchFaceUploadStage.ENCODING,
                progressPercent = 8,
                message = "Compressing watch face (${targetW}x${targetH})..."
            )
            val mainScaled = Bitmap.createScaledBitmap(sourceBitmap, targetW, targetH, true)
            val thumbScaled = if (thumW > 0 && thumH > 0) {
                Bitmap.createScaledBitmap(sourceBitmap, thumW, thumH, true)
            } else {
                null
            }
            val binBytes = CrrepaWatchFaceEncoder.encodeWatchFace(mainScaled, thumbScaled, compType)
            val expectedCrc = CrrepaWatchFaceCrc16.computeInt(binBytes)
            val md5Hex = CrrepaWatchFaceEncoder.md5Hex32(binBytes)

            // 3. Apply layout metadata (0x38) with real MD5
            _state.value = WatchFaceUploadState(
                stage = WatchFaceUploadStage.APPLYING_LAYOUT,
                progressPercent = 12,
                message = "Updating watch face layout...",
                totalBytes = binBytes.size
            )
            val layoutPayload = ByteArray(37).apply {
                this[0] = timePosition.toByte()
                this[1] = (layout?.timeTopContent ?: 1).toByte()
                this[2] = (layout?.timeBottomContent ?: 2).toByte()
                this[3] = ((textColorRgb565 ushr 8) and 0xFF).toByte()
                this[4] = (textColorRgb565 and 0xFF).toByte()
                md5Hex.toByteArray(Charsets.US_ASCII).copyInto(this, destinationOffset = 5, startIndex = 0, endIndex = 32)
            }
            sendBleCommand("SET_WATCH_FACE_LAYOUT", layoutPayload)

            // 4. Try Classic BT SPP + 0xB7 (Da Fit com.crrepa.n0.d + p082e5.a) if MAC available
            val sppMac = classicBtMac ?: bleMac
            var uploaded = false
            if (!sppMac.isNullOrBlank()) {
                _state.value = WatchFaceUploadState(
                    stage = WatchFaceUploadStage.CONNECTING_TRANSPORT,
                    progressPercent = 15,
                    message = "Connecting SPP transfer channel...",
                    totalBytes = binBytes.size
                )
                if (sppClient.connect(sppMac)) {
                    try {
                        uploaded = uploadViaSpp0xB7(binBytes, expectedCrc, sendBleCommand)
                    } finally {
                        sppClient.close()
                    }
                }
            }

            // 5. Fallback to pure BLE 0x6E + FEE5 (Da Fit com.crrepa.n0.b)
            if (!uploaded) {
                _state.value = WatchFaceUploadState(
                    stage = WatchFaceUploadStage.CONNECTING_TRANSPORT,
                    progressPercent = 15,
                    message = "Uploading via BLE watch-face channel...",
                    totalBytes = binBytes.size
                )
                uploaded = uploadViaBle0x6E(
                    binBytes = binBytes,
                    expectedCrc = expectedCrc,
                    currentMtu = currentMtu,
                    sendBleCommand = sendBleCommand,
                    writeMediaBytes = writeMediaBytes
                )
            }

            if (uploaded) {
                sendBleCommand("QUERY_WATCH_FACE_LAYOUT", null)
                _state.value = WatchFaceUploadState(
                    stage = WatchFaceUploadStage.COMPLETED,
                    progressPercent = 100,
                    message = "Watch face uploaded & applied!",
                    totalBytes = binBytes.size
                )
                true
            } else {
                _state.value = WatchFaceUploadState(
                    stage = WatchFaceUploadStage.FAILED,
                    progressPercent = 0,
                    message = "Watch did not acknowledge watch-face transfer (layout updated).",
                    totalBytes = binBytes.size
                )
                false
            }
        } catch (ex: Exception) {
            logger.warn("WatchFaceUploader", "Upload failed: ${ex.message}")
            sppClient.close()
            _state.value = WatchFaceUploadState(
                stage = WatchFaceUploadStage.FAILED,
                progressPercent = 0,
                message = "Upload error: ${ex.message ?: "unknown"}"
            )
            false
        }
    }

    /**
     * Port of `com.crrepa.n0.d`:
     * Start: `0xB7` `[0x00, 0x07, size(4B BE), "wf.bin"]`
     * Loop: wait for `0xB7` `C4.a` offset -> send 256B chunks over SPP
     * End: on `offset == 0xFFFF`, check CRC16 -> send `0xB7` `[0x03]` (ok) or `[0x04]` (fail)
     */
    private suspend fun uploadViaSpp0xB7(
        binBytes: ByteArray,
        expectedCrc: Int,
        sendBleCommand: suspend (String, ByteArray?) -> CommandResult
    ): Boolean {
        val fileName = "wf.bin".toByteArray(Charsets.UTF_8)
        val startPayload = ByteArray(6 + fileName.size).apply {
            this[0] = 0x00
            this[1] = 0x07
            this[2] = ((binBytes.size ushr 24) and 0xFF).toByte()
            this[3] = ((binBytes.size ushr 16) and 0xFF).toByte()
            this[4] = ((binBytes.size ushr 8) and 0xFF).toByte()
            this[5] = (binBytes.size and 0xFF).toByte()
            fileName.copyInto(this, 6)
        }
        val firstDef = CompletableDeferred<CrrepaFileTransEvent>()
        pendingFileEventDeferred = firstDef
        if (sendBleCommand("WATCH_FACE_SPP_CONTROL", startPayload) !is CommandResult.Sent) {
            pendingFileEventDeferred = null
            return false
        }

        val chunkSize = 256
        val totalChunks = (binBytes.size / chunkSize) + 1
        var event = withTimeoutOrNull(6000L) { firstDef.await() } ?: run {
            pendingFileEventDeferred = null
            return false
        }

        while (!event.isComplete) {
            val start = event.offset * chunkSize
            if (start >= binBytes.size) break
            val end = minOf(start + chunkSize, binBytes.size)
            val chunk = binBytes.copyOfRange(start, end)
            val nextDef = CompletableDeferred<CrrepaFileTransEvent>()
            pendingFileEventDeferred = nextDef
            if (!sppClient.write(chunk)) {
                pendingFileEventDeferred = null
                return false
            }
            val pct = (15 + ((event.offset * 80) / totalChunks.coerceAtLeast(1))).coerceIn(15, 95)
            _state.value = WatchFaceUploadState(
                stage = WatchFaceUploadStage.UPLOADING,
                progressPercent = pct,
                message = "Uploading via SPP ($pct%)...",
                totalBytes = binBytes.size
            )
            event = withTimeoutOrNull(8000L) { nextDef.await() } ?: run {
                pendingFileEventDeferred = null
                return false
            }
        }
        pendingFileEventDeferred = null

        _state.value = WatchFaceUploadState(
            stage = WatchFaceUploadStage.VERIFYING_CRC,
            progressPercent = 97,
            message = "Verifying watch-face CRC...",
            totalBytes = binBytes.size
        )
        val crcMatch = event.crc16 == expectedCrc
        logger.ble("WatchFaceUploader", "SPP CRC16 watch=0x${event.crc16.toString(16)} local=0x${expectedCrc.toString(16)}")
        sendBleCommand("WATCH_FACE_SPP_CONTROL", byteArrayOf(if (crcMatch) 0x03 else 0x04))
        return crcMatch
    }

    /**
     * Port of `com.crrepa.n0.b`:
     * Start: `0x6E` `[size(4B BE)]`
     * Loop: wait for `0x6E` `C4.a` offset -> send chunk wrapped with `com.crrepa.n0.i` on `FEE5`
     */
    private suspend fun uploadViaBle0x6E(
        binBytes: ByteArray,
        expectedCrc: Int,
        currentMtu: Int,
        sendBleCommand: suspend (String, ByteArray?) -> CommandResult,
        writeMediaBytes: suspend (ByteArray) -> Boolean
    ): Boolean {
        val sizePayload = byteArrayOf(
            ((binBytes.size ushr 24) and 0xFF).toByte(),
            ((binBytes.size ushr 16) and 0xFF).toByte(),
            ((binBytes.size ushr 8) and 0xFF).toByte(),
            (binBytes.size and 0xFF).toByte()
        )
        val firstDef = CompletableDeferred<CrrepaFileTransEvent>()
        pendingFileEventDeferred = firstDef
        if (sendBleCommand("WATCH_FACE_BLE_TRANSFER", sizePayload) !is CommandResult.Sent) {
            pendingFileEventDeferred = null
            return false
        }

        val hasLargeMtu = currentMtu > 23
        val chunkSize = if (hasLargeMtu) ((currentMtu - 3) and 3.inv()).coerceIn(20, 256) else 256
        val totalChunks = (binBytes.size / chunkSize) + 1
        var event = withTimeoutOrNull(6000L) { firstDef.await() } ?: run {
            pendingFileEventDeferred = null
            return false
        }

        while (!event.isComplete) {
            val start = event.offset * chunkSize
            if (start >= binBytes.size) break
            val end = minOf(start + chunkSize, binBytes.size)
            val rawChunk = binBytes.copyOfRange(start, end)
            val wrapped = CrrepaWatchFaceEncoder.wrapBleChunk(rawChunk, chunkSize, hasLargeMtu)
            val nextDef = CompletableDeferred<CrrepaFileTransEvent>()
            pendingFileEventDeferred = nextDef
            if (!writeMediaBytes(wrapped)) {
                pendingFileEventDeferred = null
                return false
            }
            val pct = (15 + ((event.offset * 80) / totalChunks.coerceAtLeast(1))).coerceIn(15, 95)
            _state.value = WatchFaceUploadState(
                stage = WatchFaceUploadStage.UPLOADING,
                progressPercent = pct,
                message = "Uploading via BLE ($pct%)...",
                totalBytes = binBytes.size
            )
            event = withTimeoutOrNull(8000L) { nextDef.await() } ?: run {
                pendingFileEventDeferred = null
                return false
            }
        }
        pendingFileEventDeferred = null
        val crcMatch = event.crc16 == expectedCrc
        logger.ble("WatchFaceUploader", "BLE 0x6E CRC16 watch=0x${event.crc16.toString(16)} local=0x${expectedCrc.toString(16)}")
        return crcMatch
    }
}
