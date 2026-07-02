package com.example.ui.widgets

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.net.URLEncoder

object WhatsAppUtils {
    // Default contact number for Sri Sai Eswar Pharma
    private const val CONTACT_NUMBER = "919989960594" // Indian country-code format

    fun openWhatsAppChat(context: Context, message: String) {
        try {
            val encodedMessage = URLEncoder.encode(message, "UTF-8")
            val url = "https://api.whatsapp.com/send?phone=$CONTACT_NUMBER&text=$encodedMessage"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse(url)
            }
            
            // Try to force WhatsApp if available, otherwise launch browser
            intent.setPackage("com.whatsapp")
            
            try {
                context.startActivity(intent)
            } catch (ex: Exception) {
                // If WhatsApp is not installed, open in browser as a fallback
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                context.startActivity(webIntent)
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Unable to open WhatsApp: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun initiateProductInquiry(context: Context, productName: String, packSize: String) {
        val msg = "Hello Sri Sai Eswar Pharma,\n\nI am interested in\nProduct Name: $productName\nPack Size: $packSize\n\nPlease provide complete details."
        openWhatsAppChat(context, msg)
    }

    fun initiateGeneralInquiry(context: Context) {
        val msg = "Hello Sri Sai Eswar Pharma,\n\nI would like to make a general inquiry about your pharmaceutical products."
        openWhatsAppChat(context, msg)
    }

    fun initiateCall(context: Context) {
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+919989960594"))
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Unable to open phone dialer: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
