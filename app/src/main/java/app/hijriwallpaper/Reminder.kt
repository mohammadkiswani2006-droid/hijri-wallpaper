package app.hijriwallpaper

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** One quiet notification on the evening before a recommended day of fasting. */
class Reminder : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = Settings(context)
        if (!settings.fastingReminder) return
        Occasions.fastingReason(LocalDate.now().plusDays(1), settings.adjustment)?.let { notify(context, it) }
        schedule(context)
    }

    private fun notify(context: Context, reason: String) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        manager.notify(
            1,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(context.getString(R.string.reminder_title))
                .setContentText(reason)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
    }

    companion object {
        private const val CHANNEL = "fasting"
        private val TIME = LocalTime.of(20, 0)

        fun schedule(context: Context) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val alarm = PendingIntent.getBroadcast(
                context, 1, Intent(context, Reminder::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            if (!Settings(context).fastingReminder) {
                alarms.cancel(alarm)
                return
            }
            val now = LocalDateTime.now()
            val today = now.toLocalDate().atTime(TIME)
            val next = if (now < today) today else today.plusDays(1)
            alarms.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), alarm,
            )
        }
    }
}
