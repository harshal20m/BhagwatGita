package com.gitaapp.notification

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.gitaapp.worker.DailyReminderWorker
import java.util.Calendar
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Schedules the daily "read the Gita" reminder. */
@Singleton
class NotificationScheduler @Inject constructor(private val context: Context) {

    // Resolved on use: this class is injected into the Application before
    // WorkManager's configuration is ready.
    private val workManager get() = WorkManager.getInstance(context)

    /**
     * @param replace true when the user changed the time. Must be false on app start: the reminder
     * itself can start the process, and replacing the work then would cancel it before it runs.
     */
    fun schedule(hour: Int, minute: Int, replace: Boolean = true) {
        val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(millisUntil(hour, minute), TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniquePeriodicWork(
            DailyReminderWorker.WORK_NAME,
            if (replace) ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE else ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun cancel() {
        workManager.cancelUniqueWork(DailyReminderWorker.WORK_NAME)
    }

    private fun millisUntil(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val next = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        return next.timeInMillis - now.timeInMillis
    }
}
