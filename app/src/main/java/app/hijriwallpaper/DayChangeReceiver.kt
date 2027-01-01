package app.hijriwallpaper

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlin.concurrent.thread

/** Runs just after midnight, and after a reboot, an app update or a clock change. */
class DayChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        thread {
            try {
                Updater.schedule(app)
                Reminder.schedule(app)
                Updater.update(app)
            } finally {
                pending.finish()
            }
        }
    }
}
