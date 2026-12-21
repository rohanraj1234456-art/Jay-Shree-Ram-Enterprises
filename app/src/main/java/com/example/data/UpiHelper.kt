package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log

data class UpiPaymentResult(
    val submitted: Boolean,
    val status: String,
    val txnRef: String,
    val approvalRefNo: String,
    val rawMessage: String
)

object UpiHelper {

    fun buildUpiIntent(
        upiId: String,
        merchantName: String,
        amountPaise: Long,
        orderNumber: String,
        targetApp: UpiApp
    ): Intent {
        val uri = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", upiId.trim())
            .appendQueryParameter("pn", merchantName.trim())
            .appendQueryParameter("tr", orderNumber.trim())
            .appendQueryParameter("tn", "Order $orderNumber - Jay Shree Ram Enterprises")
            .appendQueryParameter("am", formatPaiseDecimal(amountPaise))
            .appendQueryParameter("cu", "INR")
            .build()

        return Intent(Intent.ACTION_VIEW, uri).apply {
            targetApp.packageName?.let { pkg -> setPackage(pkg) }
        }
    }

    fun isAppAvailable(context: Context, intent: Intent): Boolean {
        return try {
            intent.resolveActivity(context.packageManager) != null
        } catch (e: Exception) {
            Log.w("UpiHelper", "Unable to resolve UPI intent", e)
            false
        }
    }

    fun parseUpiResponse(data: Intent?): UpiPaymentResult {
        val response = data?.getStringExtra("response").orEmpty()
        if (response.isBlank()) {
            return UpiPaymentResult(
                submitted = false,
                status = "UNKNOWN",
                txnRef = "",
                approvalRefNo = "",
                rawMessage = "No response received from the UPI app. If debited, enter your 12-digit UTR below for verification."
            )
        }
        val params = response.split("&").mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) null
            else pair.substring(0, idx).lowercase() to pair.substring(idx + 1)
        }.toMap()

        val status = (params["status"] ?: "UNKNOWN").uppercase()
        val txnId = params["txnid"].orEmpty()
        val approvalRef = params["approvalrefno"] ?: params["txnref"] ?: txnId
        val submitted = status == "SUCCESS" || status == "SUBMITTED"

        val message = when (status) {
            "SUCCESS" -> "UPI app reported payment submitted (Ref: ${approvalRef.ifBlank { "check app" }}). Your order will be confirmed after merchant verification."
            "SUBMITTED" -> "UPI payment is processing in your bank app. Enter the UTR once settled for verification."
            "FAILURE", "FAILED" -> "UPI payment was declined or failed in your app. You can retry anytime."
            else -> "Payment status returned: $status. If money was debited, submit your UTR below."
        }
        return UpiPaymentResult(
            submitted = submitted,
            status = status,
            txnRef = txnId,
            approvalRefNo = approvalRef,
            rawMessage = message
        )
    }
}
