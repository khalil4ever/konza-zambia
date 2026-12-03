package zm.konza.app.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object WhatsAppHelper {
    const val KONZA_SUPPORT_PHONE = "+260971000200"

    fun openWhatsAppChat(context: Context, phoneNumber: String, prefilledMessage: String) {
        val digitsOnly = phoneNumber.filter { it.isDigit() }
        val encoded = Uri.encode(prefilledMessage)
        val uri = Uri.parse("https://wa.me/$digitsOnly?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "Could not open WhatsApp. Call $phoneNumber instead.", Toast.LENGTH_LONG).show()
        }
    }

    fun openPhoneDialer(context: Context, phoneNumber: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "Phone number: $phoneNumber", Toast.LENGTH_LONG).show()
        }
    }
}
