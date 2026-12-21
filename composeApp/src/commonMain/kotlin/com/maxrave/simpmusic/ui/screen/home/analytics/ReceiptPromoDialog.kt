package com.maxrave.simpmusic.ui.screen.home.analytics

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyant.backdrop.highlight.Highlight
import com.maxrave.simpmusic.expect.ui.layerBackdrop
import com.maxrave.simpmusic.expect.ui.rememberBackdrop
import com.maxrave.simpmusic.ui.component.LiquidGlassIconButton
import com.maxrave.simpmusic.ui.icon.Close
import com.maxrave.simpmusic.ui.icon.SimpIcons
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.melora_app_icon
import simpmusic.composeapp.generated.resources.receipt_promo_body
import simpmusic.composeapp.generated.resources.receipt_promo_eyebrow
import simpmusic.composeapp.generated.resources.receipt_promo_open
import simpmusic.composeapp.generated.resources.receipt_promo_title

/**
 * Local MELORA replacement for the upstream "receipt" launch promo.
 *
 * Like the wrapped promo, the upstream banner is a single remote bitmap with SimpMusic
 * branding baked into the artwork. MELORA renders this local dialog for the same promo
 * slot instead — same open/close/show-once semantics, opening the Analytics screen where
 * the receipt itself is printed — so the branding shown is MELORA's own icon and name.
 * The receipt printed there is unchanged.
 */
@Composable
fun ReceiptPromoDialog(
    onOpen: () -> Unit,
    onClose: () -> Unit,
) {
    Dialog(
        onDismissRequest = {},
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
            ),
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            val maxBannerWidth =
                min(
                    if (maxWidth < maxHeight) 320.dp else 360.dp,
                    maxHeight * 0.8f * BANNER_ASPECT_RATIO,
                )
            val backdrop = rememberBackdrop(Color.Black)
            Box(modifier = Modifier.widthIn(max = maxBannerWidth)) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .layerBackdrop(backdrop)
                            .clickable(onClick = onOpen),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(Res.drawable.melora_app_icon),
                                contentDescription = null,
                                modifier =
                                    Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(Res.string.receipt_promo_eyebrow).uppercase(),
                                style =
                                    MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.18.em,
                                    ),
                            )
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = stringResource(Res.string.receipt_promo_title),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(Res.string.receipt_promo_body),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(onClick = onOpen) {
                            Text(
                                text = stringResource(Res.string.receipt_promo_open),
                                color = LocalContentColor.current,
                            )
                        }
                    }
                }
                // A sibling of the card, never inside it: the glass samples what lies under it.
                LiquidGlassIconButton(
                    backdrop = backdrop,
                    imageVector = SimpIcons.Close,
                    highlight = Highlight(width = 1.dp),
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(48.dp),
                    onClick = onClose,
                )
            }
        }
    }
}

private const val BANNER_ASPECT_RATIO = 9f / 16f
