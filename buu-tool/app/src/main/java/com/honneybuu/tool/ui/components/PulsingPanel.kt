package com.honneybuu.tool.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.honneybuu.tool.ui.state.BuuToolSession
import com.honneybuu.tool.ui.utils.parseThemeColor

@Composable
fun PulsingPanel(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable BoxScope.() -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "pulse")
    val alpha = infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    val borderColor = parseThemeColor(BuuToolSession.baseColorHex, MaterialTheme.colorScheme.primary)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .border(1.5.dp, borderColor.copy(alpha = alpha.value), RoundedCornerShape(22.dp))
            .background(backgroundColor)
            .padding(1.dp)
            .clip(RoundedCornerShape(21.dp))
            .background(backgroundColor),
        content = content
    )
}
