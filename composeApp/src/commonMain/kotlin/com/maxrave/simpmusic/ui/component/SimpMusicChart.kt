package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxrave.simpmusic.ui.theme.LocalIsDarkTheme
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.simpmusic_charts

@Composable
fun SimpMusicChartButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    // Compact pill: warm dark surface on dark theme, warm cream on light.
    val containerColor = if (isDark) Color(0xFF1A0F0F) else Color(0xFFFBE6D4)
    val labelColor = if (isDark) Color(0xFFE0E0E0) else Color(0xFF5C3D2A)
    Surface(
        modifier = modifier
            .size(150.dp, 40.dp)
            .padding(horizontal = 4.dp),
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // Sparkles icon
            Text(
                text = "✨",
                fontSize = 14.sp,
                modifier = Modifier.padding(end = 6.dp)
            )

            // Text
            Text(
                text = stringResource(Res.string.simpmusic_charts),
                fontSize = 14.sp,
                color = labelColor,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

@Preview
@Composable
fun PreviewSimpMusicChartButton() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        SimpMusicChartButton(onClick = {})
    }
}