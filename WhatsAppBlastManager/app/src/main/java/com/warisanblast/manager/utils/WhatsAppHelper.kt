package com.warisanblast.manager.utils

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import com.warisanblast.manager.data.WhatsAppType

/**
 * Helper untuk integrasi dengan WhatsApp
 */
object WhatsAppHelper {
    
    private const val WHATSAPP_PACKAGE = "com.whatsapp"
    private const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"
    
    /**
     * Cek apakah WhatsApp terinstall
     */
    fun isWhatsAppInstalled(context: Context): Boolean {
        return isPackageInstalled(context, WHATSAPP_PACKAGE)
    }
    
    /**
     * Cek apakah WhatsApp Business terinstall
     */
    fun isWhatsAppBusinessInstalled(context: Context): Boolean {
        return isPackageInstalled(context, WHATSAPP_BUSINESS_PACKAGE)
    }
    
    /**
     * Buka WhatsApp dengan pesan pre-filled
     */
    fun openWhatsAppWithMessage(
        context: Context,
        phoneNumber: String,
        message: String,
        whatsAppType: WhatsAppType = WhatsAppType.REGULAR
    ): Boolean {
        try {
            // Format nomor telepon (hapus karakter non-digit)
            val cleanNumber = phoneNumber.replace(Regex("[^0-9]"), "")
            
            // Tambahkan kode negara jika belum ada
            val formattedNumber = if (cleanNumber.startsWith("62")) {
                cleanNumber
            } else if (cleanNumber.startsWith("0")) {
                "62${cleanNumber.substring(1)}"
            } else {
                "62$cleanNumber"
            }
            
            // Encode message untuk URL
            val encodedMessage = Uri.encode(message)
            
            // Buat intent dengan WhatsApp API
            val url = "https://api.whatsapp.com/send?phone=$formattedNumber&text=$encodedMessage"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse(url)
                
                // Set package berdasarkan tipe WhatsApp
                `package` = when (whatsAppType) {
                    WhatsAppType.REGULAR -> WHATSAPP_PACKAGE
                    WhatsAppType.BUSINESS -> WHATSAPP_BUSINESS_PACKAGE
                }
                
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            context.startActivity(intent)
            return true
            
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }
    
    /**
     * Get available WhatsApp types
     */
    fun getAvailableWhatsAppTypes(context: Context): List<WhatsAppType> {
        val types = mutableListOf<WhatsAppType>()
        
        if (isWhatsAppInstalled(context)) {
            types.add(WhatsAppType.REGULAR)
        }
        
        if (isWhatsAppBusinessInstalled(context)) {
            types.add(WhatsAppType.BUSINESS)
        }
        
        return types
    }
    
    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }
}
