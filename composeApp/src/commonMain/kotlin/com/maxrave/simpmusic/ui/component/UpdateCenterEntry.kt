package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxrave.domain.update.UpdateCenterStatus
import com.maxrave.domain.update.UpdateFailureKind
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.UpdateCenterViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.cancel
import simpmusic.composeapp.generated.resources.check_for_update
import simpmusic.composeapp.generated.resources.download
import simpmusic.composeapp.generated.resources.retry
import simpmusic.composeapp.generated.resources.update_apk_size
import simpmusic.composeapp.generated.resources.update_centre
import simpmusic.composeapp.generated.resources.update_channel_stable
import simpmusic.composeapp.generated.resources.update_current_version
import simpmusic.composeapp.generated.resources.update_download_progress
import simpmusic.composeapp.generated.resources.update_error_apk_identity
import simpmusic.composeapp.generated.resources.update_error_cancelled
import simpmusic.composeapp.generated.resources.update_error_checksum
import simpmusic.composeapp.generated.resources.update_error_installer
import simpmusic.composeapp.generated.resources.update_error_installer_permission
import simpmusic.composeapp.generated.resources.update_error_manifest
import simpmusic.composeapp.generated.resources.update_error_network
import simpmusic.composeapp.generated.resources.update_error_policy
import simpmusic.composeapp.generated.resources.update_error_signer
import simpmusic.composeapp.generated.resources.update_error_size
import simpmusic.composeapp.generated.resources.update_error_storage
import simpmusic.composeapp.generated.resources.update_error_unknown
import simpmusic.composeapp.generated.resources.update_install
import simpmusic.composeapp.generated.resources.update_install_hint
import simpmusic.composeapp.generated.resources.update_install_settings
import simpmusic.composeapp.generated.resources.update_latest_version
import simpmusic.composeapp.generated.resources.update_no_release_notes
import simpmusic.composeapp.generated.resources.update_release_notes
import simpmusic.composeapp.generated.resources.update_status_available
import simpmusic.composeapp.generated.resources.update_status_checking
import simpmusic.composeapp.generated.resources.update_status_downloading
import simpmusic.composeapp.generated.resources.update_status_failed
import simpmusic.composeapp.generated.resources.update_status_ready
import simpmusic.composeapp.generated.resources.update_status_unavailable
import simpmusic.composeapp.generated.resources.update_status_up_to_date
import simpmusic.composeapp.generated.resources.update_status_verifying

/** One Settings group body. No separate screen, dialog or navigation destination. */
@Composable
fun UpdateCenterEntry(
    viewModel: UpdateCenterViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Reconcile with the installed version when the user returns from the system installer.
    LaunchedEffect(Unit) { viewModel.onResume() }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
            text = stringResource(Res.string.update_centre),
            style = typo().titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(Res.string.update_current_version, state.currentVersion, state.currentVersionCode),
            style = typo().bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = statusText(state.status, state.failure),
            style = typo().bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        val release = state.latest
        if (release != null && (state.status == UpdateCenterStatus.AVAILABLE || state.status == UpdateCenterStatus.DOWNLOADING || state.status == UpdateCenterStatus.VERIFYING || state.status == UpdateCenterStatus.READY_TO_INSTALL || state.status == UpdateCenterStatus.FAILED)) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(Res.string.update_latest_version, release.versionName, release.versionCode),
                style = typo().bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(Res.string.update_channel_stable),
                style = typo().bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.artifact?.let { artifact ->
                Text(
                    text = stringResource(Res.string.update_apk_size, formatBytes(artifact.sizeBytes)),
                    style = typo().bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(Res.string.update_release_notes),
                style = typo().labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = state.releaseNotes ?: stringResource(Res.string.update_no_release_notes),
                style = typo().bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (state.status == UpdateCenterStatus.DOWNLOADING || state.status == UpdateCenterStatus.VERIFYING) {
            Spacer(Modifier.height(10.dp))
            val progress = state.progress
            if (progress != null && progress.totalBytes > 0) {
                LinearProgressIndicator(
                    progress = { (progress.downloadedBytes.toFloat() / progress.totalBytes.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text =
                        stringResource(
                            Res.string.update_download_progress,
                            formatBytes(progress.downloadedBytes),
                            formatBytes(progress.totalBytes),
                        ),
                    style = typo().bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (state.status == UpdateCenterStatus.VERIFYING) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        Spacer(Modifier.height(10.dp))
        Row {
            when (state.status) {
                UpdateCenterStatus.AVAILABLE ->
                    Button(onClick = { viewModel.download() }) {
                        Text(stringResource(Res.string.download))
                    }

                UpdateCenterStatus.DOWNLOADING, UpdateCenterStatus.VERIFYING ->
                    TextButton(onClick = { viewModel.cancelDownload() }) {
                        Text(stringResource(Res.string.cancel))
                    }

                UpdateCenterStatus.FAILED -> {
                    Button(onClick = { viewModel.download() }) {
                        Text(stringResource(Res.string.retry))
                    }
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    TextButton(onClick = { viewModel.check() }) {
                        Text(stringResource(Res.string.check_for_update))
                    }
                }

                UpdateCenterStatus.READY_TO_INSTALL -> {
                    Button(onClick = { viewModel.install() }) {
                        Text(stringResource(Res.string.update_install))
                    }
                    Text(
                        text = stringResource(Res.string.update_install_hint),
                        style = typo().bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }

                else ->
                    TextButton(onClick = { viewModel.check() }) {
                        Text(stringResource(Res.string.check_for_update))
                    }
            }
        }
        if (state.failure == UpdateFailureKind.INSTALLER_PERMISSION) {
            TextButton(onClick = { viewModel.openInstallSettings() }) {
                Text(stringResource(Res.string.update_install_settings))
            }
        }
        if (state.status == UpdateCenterStatus.UP_TO_DATE && state.message == null) {
            // No action needed; the Check button above remains available.
        }
    }
}

@Composable
private fun statusText(
    status: UpdateCenterStatus,
    failure: UpdateFailureKind?,
): String =
    when (status) {
        UpdateCenterStatus.CHECKING -> stringResource(Res.string.update_status_checking)
        UpdateCenterStatus.DOWNLOADING -> stringResource(Res.string.update_status_downloading)
        UpdateCenterStatus.VERIFYING -> stringResource(Res.string.update_status_verifying)
        UpdateCenterStatus.READY_TO_INSTALL -> stringResource(Res.string.update_status_ready)
        UpdateCenterStatus.AVAILABLE -> stringResource(Res.string.update_status_available)
        UpdateCenterStatus.UNAVAILABLE -> stringResource(Res.string.update_status_unavailable)
        UpdateCenterStatus.FAILED ->
            when (failure) {
                UpdateFailureKind.NETWORK -> stringResource(Res.string.update_error_network)
                UpdateFailureKind.MANIFEST -> stringResource(Res.string.update_error_manifest)
                UpdateFailureKind.CANCELLED -> stringResource(Res.string.update_error_cancelled)
                UpdateFailureKind.SIZE_MISMATCH -> stringResource(Res.string.update_error_size)
                UpdateFailureKind.CHECKSUM_MISMATCH -> stringResource(Res.string.update_error_checksum)
                UpdateFailureKind.APK_IDENTITY -> stringResource(Res.string.update_error_apk_identity)
                UpdateFailureKind.UNTRUSTED_SIGNER -> stringResource(Res.string.update_error_signer)
                UpdateFailureKind.UNSUPPORTED_VARIANT -> stringResource(Res.string.update_error_policy)
                UpdateFailureKind.STORAGE -> stringResource(Res.string.update_error_storage)
                UpdateFailureKind.INSTALLER_PERMISSION -> stringResource(Res.string.update_error_installer_permission)
                UpdateFailureKind.INSTALLER_LAUNCH -> stringResource(Res.string.update_error_installer)
                UpdateFailureKind.UNKNOWN -> stringResource(Res.string.update_error_unknown)
                null -> stringResource(Res.string.update_error_unknown)
            }
        UpdateCenterStatus.IDLE, UpdateCenterStatus.UP_TO_DATE -> stringResource(Res.string.update_status_up_to_date)
    }

private fun formatBytes(bytes: Long): String =
    when {
        bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> "%.1f KB".format(bytes / 1024.0)
        else -> "$bytes B"
    }
