package com.warisanblast.manager.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "message_templates")
data class MessageTemplate(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val content: String,
    val isActive: Boolean = false,
    val createdTime: Long = System.currentTimeMillis(),
    val usageCount: Int = 0
)
