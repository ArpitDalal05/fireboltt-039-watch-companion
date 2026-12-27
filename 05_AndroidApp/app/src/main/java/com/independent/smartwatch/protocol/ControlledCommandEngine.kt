package com.independent.smartwatch.protocol

/**
 * Controlled Command Engine.
 * Commands registered from verified Da Fit source & classes9.dex disassembly.
 * OTA/DFU, factory reset, and unbinding (0xF8/0xFB) remain excluded.
 */
data class WatchCommandSpec(
    val id: String,
    val opcode: Int,
    val description: String,
    val isHardwareValidated: Boolean
)

sealed interface CommandResult {
    data class Sent(val commandId: String) : CommandResult
    data class BlockedUnvalidated(val commandId: String, val reason: String) : CommandResult
    data class Failed(val commandId: String, val reason: String) : CommandResult
}

class ControlledCommandEngine(
    private val protocol: WatchProtocol
) {
    private val registry: Map<String, WatchCommandSpec> = listOf(
        WatchCommandSpec("QUERY_STEPS_TODAY", 0x32, "Query today's step summary (M4.C2678c0)", isHardwareValidated = true),
        WatchCommandSpec("TIME_SYNC", 0x31, "Synchronize watch time GMT+8 (M4.C0.b)", isHardwareValidated = true),
        WatchCommandSpec("TIMEZONE_SYNC", 0xBB, "Synchronize timezone offset (M4.C0.c)", isHardwareValidated = true),
        WatchCommandSpec("QUERY_BT_ADDRESS", 0xF1, "Query Classic BT Audio MAC (crrepa.i.a.queryBtAddress)", isHardwareValidated = true),
        WatchCommandSpec("SEND_BOND_STATE", 0x87, "Notify watch of bond state (M4.Y.a)", isHardwareValidated = true),
        WatchCommandSpec("QUERY_ALARMS", 0x21, "Query alarms (crrepa.i.a.queryAllAlarm)", isHardwareValidated = true),
        WatchCommandSpec("SET_ALARM", 0x11, "Set alarm (crrepa.i.a.sendAlarm / M4.x)", isHardwareValidated = true),
        WatchCommandSpec("SET_NEW_ALARM", 0xB9, "Set new alarm [0x05,0x00,...] (M4.x.a)", isHardwareValidated = true),
        WatchCommandSpec("FIND_DEVICE", 0x61, "Ring / find watch (crrepa.i.a.findDevice)", isHardwareValidated = true),
        WatchCommandSpec("ENTER_CAMERA_SHUTTER", 0x66, "Open watch camera shutter (crrepa.i.a.enterCameraView)", isHardwareValidated = true),
        WatchCommandSpec("EXIT_CAMERA_SHUTTER", 0x53, "Exit watch camera shutter [0x0E]", isHardwareValidated = true),
        WatchCommandSpec("SEND_NOTIFICATION", 0x44, "Send notification alert (M4.C2686g0)", isHardwareValidated = true),
        WatchCommandSpec("CLEAR_CONTACTS", 0xF2, "Clear contacts [0x00] (M4.C.c)", isHardwareValidated = true),
        WatchCommandSpec("SEND_CONTACT", 0xF2, "Sync contact (crrepa.i.a.sendContact / M4.C)", isHardwareValidated = true),
        WatchCommandSpec("QUERY_WATCH_FACE_LAYOUT", 0x39, "Query watch face layout (crrepa.i.a)", isHardwareValidated = true),
        WatchCommandSpec("SET_WATCH_FACE_LAYOUT", 0x38, "Set watch face layout (M4.C2689j)", isHardwareValidated = true),
        WatchCommandSpec("WATCH_FACE_BLE_TRANSFER", 0x6E, "BLE watch face file size/control (com.crrepa.n0.b)", isHardwareValidated = true),
        WatchCommandSpec("WATCH_FACE_SPP_CONTROL", 0xB7, "SPP watch face file control (com.crrepa.n0.d)", isHardwareValidated = true),
        WatchCommandSpec("START_MEASURE_SPO2", 0x6B, "Start SpO2 measurement [0x00] (M4.Q.a)", isHardwareValidated = true),
        WatchCommandSpec("STOP_MEASURE_SPO2", 0x6B, "Stop SpO2 measurement [0xFF] (M4.Q.a)", isHardwareValidated = true),
        WatchCommandSpec("START_MEASURE_BP", 0x69, "Start BP measurement [0x00,0x00,0x00] (M4.U.c)", isHardwareValidated = true),
        WatchCommandSpec("STOP_MEASURE_BP", 0x69, "Stop BP measurement [0xFF,0xFF,0xFF] (M4.U.d)", isHardwareValidated = true),
        WatchCommandSpec("QUERY_HISTORY_SPO2", 0xAB, "Query SpO2 history [0x02] (crrepa.i.a)", isHardwareValidated = true),
        WatchCommandSpec("QUERY_HISTORY_BP", 0xAB, "Query BP history [0x01] (crrepa.i.a)", isHardwareValidated = true),
        WatchCommandSpec("QUERY_SLEEP_TIME", 0xB8, "Query sleep time [0x03] (crrepa.i.a)", isHardwareValidated = true),
        WatchCommandSpec("QUERY_SLEEP_HISTORY", 0x33, "Query sleep history [0x03] (M4.C2678c0.a)", isHardwareValidated = true),
        WatchCommandSpec("QUERY_TODAY_HR", 0x35, "Query today HR [0x00] (crrepa.i.a)", isHardwareValidated = true),
        WatchCommandSpec("FACTORY_RESET", 0xFB, "Unbind / factory reset (prohibited)", isHardwareValidated = false)
    ).associateBy { it.id }

    fun getRegisteredCommands(): List<WatchCommandSpec> = registry.values.toList()

    suspend fun execute(
        commandId: String,
        payload: ByteArray? = null,
        chunkSize: Int = 20,
        isConnected: Boolean,
        writer: suspend (ByteArray) -> Boolean
    ): CommandResult {
        val spec = registry[commandId]
            ?: return CommandResult.Failed(commandId, "Unregistered command: $commandId")
        if (!spec.isHardwareValidated) {
            return CommandResult.BlockedUnvalidated(
                commandId,
                "Command 0x${spec.opcode.toString(16)} is disabled"
            )
        }
        if (!isConnected) {
            return CommandResult.Failed(commandId, "Watch is not connected")
        }
        val frame = protocol.encodeFrame(spec.opcode, payload, chunkSize)
        return if (writer(frame)) {
            CommandResult.Sent(commandId)
        } else {
            CommandResult.Failed(commandId, "BLE write failed or timed out")
        }
    }
}
