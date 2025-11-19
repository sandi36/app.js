package com.warisanblast.manager.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contacts")
data class Contact(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val phoneNumber: String,
    val isSelected: Boolean = false,
    val lastSentTime: Long = 0,
    val sentCount: Int = 0,
    val isBlocked: Boolean = false,
    val addedTime: Long = System.currentTimeMillis()
)
