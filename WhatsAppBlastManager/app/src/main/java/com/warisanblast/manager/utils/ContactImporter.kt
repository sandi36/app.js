package com.warisanblast.manager.utils

import android.content.Context
import android.provider.ContactsContract
import com.warisanblast.manager.data.Contact

/**
 * Helper untuk import kontak dari device
 */
object ContactImporter {
    
    /**
     * Import semua kontak dari device yang punya nomor telepon
     */
    fun importContacts(context: Context): List<Contact> {
        val contacts = mutableListOf<Contact>()
        val contentResolver = context.contentResolver
        
        try {
            val cursor = contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null,
                null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
            )
            
            cursor?.use {
                val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                
                while (it.moveToNext()) {
                    val name = it.getString(nameIndex) ?: "Unknown"
                    val number = it.getString(numberIndex) ?: continue
                    
                    // Filter hanya nomor yang valid
                    val cleanNumber = number.replace(Regex("[^0-9+]"), "")
                    if (cleanNumber.length >= 10) {
                        contacts.add(
                            Contact(
                                name = name,
                                phoneNumber = cleanNumber,
                                isSelected = false
                            )
                        )
                    }
                }
            }
            
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        return contacts
    }
    
    /**
     * Format nomor telepon untuk display
     */
    fun formatPhoneNumber(phoneNumber: String): String {
        val clean = phoneNumber.replace(Regex("[^0-9]"), "")
        
        return when {
            clean.startsWith("62") -> "+$clean"
            clean.startsWith("0") -> "+62${clean.substring(1)}"
            else -> "+62$clean"
        }
    }
}
