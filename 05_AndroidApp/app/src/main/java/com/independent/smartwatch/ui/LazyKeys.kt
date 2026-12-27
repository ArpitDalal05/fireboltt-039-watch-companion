package com.independent.smartwatch.ui

/**
 * Pure, deterministic key generators for all LazyColumn / LazyRow layouts.
 * Ensures every item across heterogeneous sections has a globally unique, stable key.
 */
object LazyKeys {
    fun todaySection(name: String): String = "today_section_$name"
    fun homeSection(name: String): String = "home_section_$name"
    fun activitySection(name: String): String = "activity_section_$name"
    fun insightsSection(name: String): String = "insights_section_$name"
    fun recordsSection(name: String): String = "records_section_$name"
    fun profileSection(name: String): String = "profile_section_$name"
    fun settingsSection(name: String): String = "settings_section_$name"
    fun healthSection(name: String): String = "health_section_$name"
    fun heartRate(id: Long): String = "hr_$id"
    fun battery(id: Long): String = "bat_$id"
    fun syncRecord(id: Long): String = "sync_$id"
    fun deviceSection(name: String): String = "device_section_$name"
    fun scanDevice(address: String): String = "scan_$address"
    fun cccd(index: Int, uuid: String): String = "cccd_${index}_$uuid"
    fun gattService(index: Int, uuid: String): String = "svc_${index}_$uuid"
    fun savedDevice(address: String): String = "saved_$address"
    fun logEntry(id: Long): String = "log_$id"
}
