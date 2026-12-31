package com.gitaapp.update

import android.Manifest
import android.app.ActivityManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.gitaapp.GitaActivity
import com.gitaapp.R
import com.gitaapp.core.di.PreferencesManager
import com.gitaapp.data.model.AppUpdate
import com.gitaapp.widget.inLanguage
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** Looks for a new version once a day and tells about each one only once. */
@HiltWorker
class UpdateWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val updater: AppUpdater,
    private val preferences: PreferencesManager
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!updater.check()) return if (runAttemptCount < 3) Result.retry() else Result.success()
        val update = preferences.foundUpdate.first() ?: return Result.success()
        if (update.version == preferences.announcedUpdate.first()) return Result.success()
        // Whoever has the app open sees the card on Home.
        if (!isAppOpen()) announce(update)
        preferences.setAnnouncedUpdate(update.version)
        return Result.success()
    }

    private fun isAppOpen() = ActivityManager.RunningAppProcessInfo().also(ActivityManager::getMyMemoryState)
        .importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND

    private suspend fun announce(update: AppUpdate) {
        val app = applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val text = app.inLanguage(preferences.readingPreferences.first().language.code)
        app.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, text.getString(R.string.update_channel), NotificationManager.IMPORTANCE_DEFAULT)
        )
        val open = PendingIntent.getActivity(
            app, 1, GitaActivity.intent(app, null), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        NotificationManagerCompat.from(app).notify(
            NOTIFICATION_ID,
            NotificationCompat.Builder(app, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_heart_filled)
                .setContentTitle(text.getString(R.string.update_title, update.version))
                .setContentText(text.getString(R.string.update_notification))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        )
    }

    companion object {
        private const val CHANNEL_ID = "updates"
        private const val NOTIFICATION_ID = 1002

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<UpdateWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("UpdateCheck", ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
