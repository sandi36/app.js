package com.warisanblast.manager.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromSendStatus(value: SendStatus): String {
        return value.name
    }

    @TypeConverter
    fun toSendStatus(value: String): SendStatus {
        return SendStatus.valueOf(value)
    }

    @TypeConverter
    fun fromWhatsAppType(value: WhatsAppType): String {
        return value.name
    }

    @TypeConverter
    fun toWhatsAppType(value: String): WhatsAppType {
        return WhatsAppType.valueOf(value)
    }
}
