package com.foodrescueindia.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.foodrescueindia.app.data.DataStore

/**
 * FOOD RESCUE INDIA — Save Food. Share Hope.
 * Application entry point: initialises the local demo data store
 * and the rescue-update notification channel.
 */
class FoodRescueApp : Application() {

    override fun onCreate() {
        super.onCreate()
        DataStore.init(this)
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_RESCUES,
                getString(R.string.notif_channel_rescues),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.notif_channel_rescues_desc)
            }
            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_RESCUES = "rescue_updates"
    }
}
