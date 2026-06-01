package com.example.nimmaguru

import java.util.UUID

data class AvailabilitySlot(
    val id: String = UUID.randomUUID().toString(),
    val guruId: String = "",
    val day: String = "", // e.g., "Monday"
    val startTime: String = "", // e.g., "17:00"
    val endTime: String = "", // e.g., "19:00"
    val subject: String = "General",
    val isOnline: Boolean = false,
    @field:JvmField
    val isBooked: Boolean = false,
    val bookedBy: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class Session(
    val id: String = UUID.randomUUID().toString(),
    val guruId: String = "",
    val guruName: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val date: String = "", // e.g., "2023-10-27"
    val startTime: String = "",
    val endTime: String = "",
    val status: String = "scheduled", // "scheduled", "completed", "cancelled"
    val createdAt: Long = System.currentTimeMillis()
)
