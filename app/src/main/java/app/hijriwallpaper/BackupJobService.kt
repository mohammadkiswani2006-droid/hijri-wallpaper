package app.hijriwallpaper

import android.app.job.JobParameters
import android.app.job.JobService
import kotlin.concurrent.thread

class BackupJobService : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        thread {
            Updater.schedule(applicationContext)
            Updater.update(applicationContext)
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters) = true
}
