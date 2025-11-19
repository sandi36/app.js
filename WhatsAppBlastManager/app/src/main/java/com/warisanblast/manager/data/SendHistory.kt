package com.warisanblast.manager.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "send_history")
data class SendHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val contactId: Long,
    val contactName: String,
    val phoneNumber: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: SendStatus = SendStatus.PENDING,
    val whatsappType: WhatsAppType = WhatsAppType.REGULAR
)

enum class SendStatus {
    PENDING,
    SENT,
    FAILED,
    SKIPPED
}

enum class WhatsAppType {
    REGULAR,
    BUSINESS
}
