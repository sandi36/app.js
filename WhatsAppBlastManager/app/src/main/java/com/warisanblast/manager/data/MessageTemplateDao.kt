package com.warisanblast.manager.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageTemplateDao {
    @Query("SELECT * FROM message_templates ORDER BY createdTime DESC")
    fun getAllTemplates(): Flow<List<MessageTemplate>>

    @Query("SELECT * FROM message_templates WHERE isActive = 1 LIMIT 1")
    fun getActiveTemplate(): Flow<MessageTemplate?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: MessageTemplate): Long

    @Update
    suspend fun updateTemplate(template: MessageTemplate)

    @Delete
    suspend fun deleteTemplate(template: MessageTemplate)

    @Query("UPDATE message_templates SET isActive = 0")
    suspend fun deactivateAllTemplates()

    @Query("UPDATE message_templates SET isActive = 1 WHERE id = :templateId")
    suspend fun activateTemplate(templateId: Long)

    @Query("UPDATE message_templates SET usageCount = usageCount + 1 WHERE id = :templateId")
    suspend fun incrementUsage(templateId: Long)
}
