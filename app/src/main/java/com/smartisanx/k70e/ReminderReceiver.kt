package com.smartisanx.k70e

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("smartisanx", Context.MODE_PRIVATE)
        val schedules = prefs.getStringSet("reminderSchedules", emptySet()).orEmpty().toMutableSet()
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val alarm = context.getSystemService(AlarmManager::class.java)
            val remaining = mutableSetOf<String>()
            schedules.forEach { row ->
                val parts = row.split('\u001f', limit = 3)
                if (parts.size == 3) {
                    val time = parts[0].toLongOrNull()
                    val code = parts[1].toIntOrNull()
                    val text = parts[2]
                    if (time != null && code != null && time > System.currentTimeMillis()) {
                        val alarmIntent = Intent(context, ReminderReceiver::class.java)
                            .putExtra("reminder_text", text)
                            .putExtra("reminder_request_code", code)
                        val pending = PendingIntent.getBroadcast(context, code, alarmIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending)
                        remaining.add(row)
                    }
                }
            }
            prefs.edit().putStringSet("reminderSchedules", remaining).apply()
            return
        }

        val requestCode = intent.getIntExtra("reminder_request_code", Int.MIN_VALUE)
        if (requestCode != Int.MIN_VALUE) {
            schedules.removeAll { row -> row.split('\u001f', limit = 3).getOrNull(1) == requestCode.toString() }
            prefs.edit().putStringSet("reminderSchedules", schedules).apply()
        }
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
