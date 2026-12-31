package com.gitaapp.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.gitaapp.BuildConfig
import com.gitaapp.core.di.PreferencesManager
import com.gitaapp.data.api.GithubApiService
import com.gitaapp.data.api.GithubRelease
import com.gitaapp.data.model.AppUpdate
import com.gitaapp.data.model.isNewerVersion
import com.gitaapp.data.model.releaseNews
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

sealed interface UpdateStep {
    data object Idle : UpdateStep
    data object Checking : UpdateStep
    data object UpToDate : UpdateStep
    /** GitHub didn't answer. */
    data object Unreachable : UpdateStep
    data class Downloading(val progress: Float) : UpdateStep
    data class Ready(val file: File) : UpdateStep
    data object DownloadFailed : UpdateStep
}

data class UpdateState(
    val update: AppUpdate? = null,
    /** "Later" was tapped for this version. */
    val isPutOff: Boolean = false,
    val step: UpdateStep = UpdateStep.Idle
)

/**
 * Finds newer versions among the GitHub releases, downloads them and hands them to Android's installer.
 * Android itself refuses a file that isn't signed with the key of the installed app.
 */
@Singleton
class AppUpdater @Inject constructor(
    private val context: Context,
    private val github: GithubApiService,
    private val preferences: PreferencesManager
) {
    // Not the scope of a screen: a download goes on while the reader reads.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val folder get() = File(context.cacheDir, "updates")
    private val step = MutableStateFlow<UpdateStep>(UpdateStep.Idle)

    val state: Flow<UpdateState> = combine(preferences.foundUpdate, preferences.putOffUpdate, step) { update, putOff, step ->
        // A file from before a still newer version came out is no use any more.
        val isOld = step is UpdateStep.Ready && step.file.name != update?.fileName
        UpdateState(update, update != null && update.version == putOff, if (isOld) UpdateStep.Idle else step)
    }

    private val AppUpdate.fileName get() = "BhagwatGita_$version.apk"

    /** Asks GitHub. False when there was no answer. */
    suspend fun check(): Boolean = try {
        val update = github.getLatestRelease().toUpdate()
        preferences.setFoundUpdate(update)
        true
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }

    /** The same, for somebody who is waiting for the answer. */
    fun checkNow() {
        if (step.value is UpdateStep.Checking || step.value is UpdateStep.Downloading) return
        step.value = UpdateStep.Checking
        scope.launch {
            val answered = check()
            step.value = when {
                !answered -> UpdateStep.Unreachable
                preferences.foundUpdate.first() == null -> UpdateStep.UpToDate
                else -> UpdateStep.Idle
            }
        }
    }

    fun putOff() { scope.launch { preferences.foundUpdate.first()?.let { preferences.setPutOffUpdate(it.version) } } }

    fun download() {
        if (step.value is UpdateStep.Downloading) return
        step.value = UpdateStep.Downloading(0f)
        scope.launch {
            step.value = try {
                UpdateStep.Ready(fetch(preferences.foundUpdate.first() ?: throw IOException("no update")))
            } catch (_: Exception) {
                UpdateStep.DownloadFailed
            }
        }
    }

    private suspend fun fetch(update: AppUpdate): File {
        val file = File(folder, update.fileName)
        if (file.exists() && file.length() == update.size) return file
        folder.deleteRecursively()
        folder.mkdirs()
        val part = File(folder, "download")
        val hash = MessageDigest.getInstance("SHA-256")
        github.download(update.url).byteStream().use { input ->
            part.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var done = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                    hash.update(buffer, 0, count)
                    done += count
                    step.value = UpdateStep.Downloading((done.toFloat() / update.size).coerceIn(0f, 1f))
                }
            }
        }
        val sha256 = hash.digest().joinToString("") { "%02x".format(it) }
        if (part.length() != update.size || update.sha256 != null && update.sha256 != sha256) throw IOException("damaged download")
        if (!part.renameTo(file)) throw IOException("no space")
        return file
    }

    /** Opens Android's installer, which asks before it changes anything. */
    fun install(activity: Context) {
        // The phone may have cleared its cache since the download.
        val file = (step.value as? UpdateStep.Ready)?.file?.takeIf { it.exists() } ?: return download()
        val uri = FileProvider.getUriForFile(activity, "${BuildConfig.APPLICATION_ID}.updates", file)
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try { activity.startActivity(intent) } catch (_: Exception) { step.value = UpdateStep.DownloadFailed }
    }

    /** Removes the downloaded file once its version is installed. */
    fun tidy() { scope.launch { if (preferences.foundUpdate.first() == null) folder.deleteRecursively() } }

    private fun GithubRelease.toUpdate(): AppUpdate? {
        if (!isNewerVersion(tagName, BuildConfig.VERSION_NAME)) return null
        val apk = assets.orEmpty().firstOrNull { it.name.endsWith(".apk", ignoreCase = true) } ?: return null
        return AppUpdate(
            version = tagName.removePrefix("v"), url = apk.downloadUrl, size = apk.size,
            sha256 = apk.digest?.takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:"),
            newsEn = releaseNews(body.orEmpty(), isHindi = false), newsHi = releaseNews(body.orEmpty(), isHindi = true)
        )
    }
}
