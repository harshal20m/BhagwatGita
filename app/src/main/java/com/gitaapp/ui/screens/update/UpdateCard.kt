package com.gitaapp.ui.screens.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.withResumed
import com.gitaapp.R
import com.gitaapp.ui.components.ChunkyButton
import com.gitaapp.ui.components.ChunkyProgress
import com.gitaapp.ui.components.TileCard
import com.gitaapp.ui.theme.Ink
import com.gitaapp.ui.theme.tileColor
import com.gitaapp.update.AppUpdater
import com.gitaapp.update.UpdateState
import com.gitaapp.update.UpdateStep
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class UpdateViewModel @Inject constructor(val updater: AppUpdater) : ViewModel() {
    val state: StateFlow<UpdateState> = updater.state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UpdateState())
}

/** Tells about a new version and takes the reader from the download to Android's installer. */
@Composable
fun UpdateCard(state: UpdateState, updater: AppUpdater, isHindi: Boolean, modifier: Modifier = Modifier, onLater: (() -> Unit)? = null) {
    val update = state.update ?: return
    val step = state.step
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current

    // Only a download that was watched here opens the installer by itself, and only with the app on screen.
    var isWaiting by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(step, isWaiting) {
        if (isWaiting && step is UpdateStep.Ready) owner.lifecycle.withResumed { isWaiting = false; updater.install(context) }
    }

    TileCard(tileColor(4), modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.SystemUpdate, null, Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(stringResource(R.string.update_title, update.version), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.update_size, String.format(Locale.ENGLISH, "%.0f", update.size / 1_000_000f)),
                    style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(10.dp))
        update.news(isHindi).take(3).forEach {
            Row {
                Text("•  ", style = MaterialTheme.typography.bodyMedium)
                Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(14.dp))
        when (step) {
            is UpdateStep.Downloading -> {
                Text(stringResource(R.string.update_downloading, (step.progress * 100).toInt()), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                ChunkyProgress(step.progress, color = Ink, track = Ink.copy(alpha = 0.15f))
            }
            is UpdateStep.Ready -> {
                Text(stringResource(R.string.update_hint), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                Buttons(R.string.update_install, { updater.install(context) }, null)
            }
            else -> {
                if (step is UpdateStep.DownloadFailed) {
                    Text(stringResource(R.string.update_failed), style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                }
                Buttons(R.string.update_now, { isWaiting = true; updater.download() }, onLater)
            }
        }
    }
}

@Composable
private fun Buttons(label: Int, onClick: () -> Unit, onLater: (() -> Unit)?) = Row(verticalAlignment = Alignment.CenterVertically) {
    ChunkyButton(stringResource(label), onClick, Modifier.weight(1f), color = Ink, contentColor = Color.White)
    if (onLater != null) TextButton(onLater) {
        Text(stringResource(R.string.update_later), style = MaterialTheme.typography.titleSmall, color = Ink)
    }
}

/** The button under the version in Profile, and what came of it. */
@Composable
fun UpdateCheck(step: UpdateStep, onCheck: () -> Unit) = Column(
    Modifier.fillMaxWidth(), Arrangement.spacedBy(2.dp), Alignment.CenterHorizontally
) {
    TextButton(onCheck, enabled = step !is UpdateStep.Checking) {
        Text(stringResource(if (step is UpdateStep.Checking) R.string.update_checking else R.string.update_check),
            style = MaterialTheme.typography.titleSmall)
    }
    val answer = when (step) {
        is UpdateStep.UpToDate -> R.string.update_none
        is UpdateStep.Unreachable -> R.string.update_unreachable
        else -> return@Column
    }
    Text(stringResource(answer), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
}
