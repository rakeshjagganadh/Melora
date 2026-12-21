package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maxrave.simpmusic.ui.theme.typo
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.gratitude_body
import simpmusic.composeapp.generated.resources.gratitude_footer
import simpmusic.composeapp.generated.resources.gratitude_signature
import simpmusic.composeapp.generated.resources.gratitude_title
import simpmusic.composeapp.generated.resources.ok

/**
 * The occasional gratitude dialog, shown once every 25 launches (see GratitudeDialogPolicy
 * in core/domain and its hosting in HomeScreen). Compact on purpose: a short note, its
 * footer line and the brand signature, dismissed with the same OK the other launch
 * dialogs use. Every dismissal path (button, Back, tap outside) lands on [onDismiss].
 */
@Composable
fun GratitudeDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    stringResource(Res.string.ok),
                    color = LocalContentColor.current,
                )
            }
        },
        title = {
            Text(
                stringResource(Res.string.gratitude_title),
                style = typo().titleMedium,
            )
        },
        text = {
            Column {
                Text(
                    stringResource(Res.string.gratitude_body),
                    style = typo().bodyMedium,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(Res.string.gratitude_footer),
                    style = typo().bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(Res.string.gratitude_signature),
                    style = typo().labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}
