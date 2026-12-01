package com.akshay.wavy.core.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(WavyCorners.Large),
    content: @Composable BoxScope.() -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.88f)
    Box(
        modifier = modifier
            .drawBehind {
                val radius = shape.topStart.toPx(size, this)
                drawRoundRect(surface, cornerRadius = CornerRadius(radius), style = Fill)
                drawRoundRect(outlineColor, cornerRadius = CornerRadius(radius), style = Stroke(1.dp.toPx()))
            },
        content = content,
    )
}
