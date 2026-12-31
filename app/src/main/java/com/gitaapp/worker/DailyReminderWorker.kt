package com.gitaapp.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.gitaapp.MainActivity
import com.gitaapp.R
import com.gitaapp.core.repository.GitaRepository
import com.gitaapp.data.model.cleanTranslation
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.Locale

@HiltWorker
class DailyReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: GitaRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return Result.success()

        val verse = repository.getRandomVerse() ?: return Result.success()
        val language = repository.getAppLanguage()
        val text = app.createConfigurationContext(
            Configuration(app.resources.configuration).apply { setLocale(Locale(language)) }
        )
        val body = cleanTranslation(if (language == "hi") verse.translationHi else verse.translation)

        app.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID, text.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = text.getString(R.string.notification_channel_desc) }
        )
        val open = PendingIntent.getActivity(
            app, 0,
            Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        NotificationManagerCompat.from(app).notify(
            NOTIFICATION_ID,
            NotificationCompat.Builder(app, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_heart_filled)
                .setContentTitle(text.getString(R.string.notification_title, verse.id))
                .setContentText(body)
                .setSubText(text.getString(R.string.notification_tap))
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        )
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "DailyReminderWork"
        private const val CHANNEL_ID = "daily_reminder"
        private const val NOTIFICATION_ID = 1001
    }
}
