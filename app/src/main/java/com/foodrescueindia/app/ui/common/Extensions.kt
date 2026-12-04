package com.foodrescueindia.app.ui.common

import android.content.Context
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import com.foodrescueindia.app.R
import com.foodrescueindia.app.model.Donation
import com.foodrescueindia.app.model.DonationStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Small shared UI helpers for Food Rescue India. */

/** End of today (23:59:59.999 local time), for "pickup today" filters. */
fun todayEndMillis(): Long {
    val calendar = java.util.Calendar.getInstance()
    calendar.set(java.util.Calendar.HOUR_OF_DAY, 23)
    calendar.set(java.util.Calendar.MINUTE, 59)
    calendar.set(java.util.Calendar.SECOND, 59)
    calendar.set(java.util.Calendar.MILLISECOND, 999)
    return calendar.timeInMillis
}

fun Context.toast(message: String) {
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

fun hideKeyboard(view: View) {
    val imm = view.context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    imm.hideSoftInputFromWindow(view.windowToken, 0)
}

fun Int.toLocaleString(): String = String.format(Locale.getDefault(), "%,d", this)

fun Double.toKgString(): String {
    val rounded = kotlin.math.round(this * 10.0) / 10.0
    return if (rounded == rounded.toLong().toDouble()) {
        String.format(Locale.getDefault(), "%,d", rounded.toLong())
    } else {
        String.format(Locale.getDefault(), "%.1f", rounded)
    }
}

fun formatDayMonth(epochMillis: Long): String =
    SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(epochMillis))

fun formatFullDate(epochMillis: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(epochMillis))

fun formatDateTime(epochMillis: Long): String =
    SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(epochMillis))

fun formatTime(epochMillis: Long): String =
    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(epochMillis))

/** Human-friendly time left before food is no longer fresh. */
fun Donation.timeLeftText(): String {
    val diff = freshUntil - System.currentTimeMillis()
    if (diff <= 0) return ""
    val minutes = diff / (60L * 1000)
    val hours = minutes / 60
    return when {
        hours < 1 -> String.format(Locale.getDefault(), "%d min left", minutes)
        hours < 24 -> String.format(Locale.getDefault(), "%dh left", hours)
        else -> String.format(Locale.getDefault(), "%dd left", hours / 24)
    }
}

fun Donation.areaLine(): String = when {
    area.isNotEmpty() && distanceKm > 0 -> String.format(
        Locale.getDefault(), "%s · %.1f km", area, distanceKm
    )
    area.isNotEmpty() -> area
    else -> city
}

fun Donation.isRescueLive(): Boolean =
    status == DonationStatus.AVAILABLE || status == DonationStatus.CLAIMED ||
        status == DonationStatus.PICKED_UP
