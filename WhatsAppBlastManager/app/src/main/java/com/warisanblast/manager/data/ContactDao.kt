package com.warisanblast.manager.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY name ASC")
    fun getAllContacts(): Flow<List<Contact>>

    @Query("SELECT * FROM contacts WHERE isSelected = 1")
    fun getSelectedContacts(): Flow<List<Contact>>

    @Query("SELECT COUNT(*) FROM contacts WHERE isSelected = 1")
    fun getSelectedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: Contact): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContacts(contacts: List<Contact>)

    @Update
    suspend fun updateContact(contact: Contact)

    @Delete
    suspend fun deleteContact(contact: Contact)

    @Query("DELETE FROM contacts")
    suspend fun deleteAllContacts()

    @Query("UPDATE contacts SET isSelected = :isSelected WHERE id = :contactId")
    suspend fun updateSelection(contactId: Long, isSelected: Boolean)

    @Query("UPDATE contacts SET isSelected = :isSelected")
    suspend fun updateAllSelection(isSelected: Boolean)

    @Query("UPDATE contacts SET lastSentTime = :timestamp, sentCount = sentCount + 1 WHERE id = :contactId")
    suspend fun updateSentInfo(contactId: Long, timestamp: Long)
}
