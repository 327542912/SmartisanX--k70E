package com.smartisanx.k70e

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val text = intent.getStringExtra("reminder_text").orEmpty().ifBlank { "你有一条闪念胶囊提醒" }
        val manager = context.getSystemService(NotificationManager::class.java)
        val channelId = "smartisanx_reminders"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(channelId, "闪念胶囊提醒", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.Notification.Builder(context, channelId)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(context)
        }.setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("闪念胶囊")
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify((text + System.currentTimeMillis()).hashCode(), notification)
        } catch (_: SecurityException) {
            // Notification permission may have been denied by the user.
        }
    }
}
