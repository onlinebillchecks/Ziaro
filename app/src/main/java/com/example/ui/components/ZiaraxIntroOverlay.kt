package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AntonFontFamily
import com.example.ui.theme.ZiaraxRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val RibbonColors = listOf(
    Color(0xFFE50914),
    Color(0xFFFF2E63),
    Color(0xFF08D9D6),
    Color(0xFF4285F4),
    Color(0xFF9B72CB),
    Color(0xFFF59E0B),
    Color(0xFFE50914),
    Color(0xFFFF0050),
    Color(0xFF25F4EE),
    Color(0xFF7C3AED),
    Color(0xFFE50914),
)

@Composable
fun ZiaraxIntroOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(420)),
    ) {
        val letters = listOf("Z", "I", "A", "R", "A", "X")
        val scales = listOf(1.12f, 1.02f, 0.94f, 0.94f, 1.02f, 1.12f)
        val letterAnims = remember { letters.map { Animatable(0f) } }
        val zoomAnim = remember { Animatable(0.94f) }
        val ribbonsAlpha = remember { Animatable(0f) }
        val ribbonsSpread = remember { Animatable(0.3f) }
        val ribbonsSweep = remember { Animatable(0f) }

        LaunchedEffect(Unit) {
            launch {
                letters.indices.forEach { i ->
                    launch {
                        delay(180L + i * 120L)
                        letterAnims[i].animateTo(
                            1f,
                            animationSpec = tween(260, easing = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1.18f))
                        )
                    }
                }
            }
            launch {
                delay(1150L)
                launch { ribbonsAlpha.animateTo(0.88f, tween(380)) }
                launch { ribbonsSpread.animateTo(2.4f, tween(1150, easing = FastOutSlowInEasing)) }
                launch { ribbonsSweep.animateTo(1f, tween(1150, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) }
                delay(650L)
                ribbonsAlpha.animateTo(0f, tween(450))
            }
            launch {
                zoomAnim.animateTo(1.18f, tween(2600, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)))
            }
            delay(2700L)
            onDismiss()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .semantics { contentDescription = "Ziarax intro animation, tap to skip" }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Netflix-inspired ribbon strips burst
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = ribbonsAlpha.value
                        scaleX = ribbonsSpread.value
                    },
                horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RibbonColors.forEachIndexed { idx, color ->
                    val yOffset = (1f - ribbonsSweep.value) * (if (idx % 2 == 0) 220f else -220f)
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .fillMaxHeight(1.2f)
                            .graphicsLayer {
                                translationY = yOffset
                                scaleY = 0.25f + ribbonsSweep.value * 1.1f
                            }
                            .background(color, RoundedCornerShape(99.dp))
                    )
                }
            }

            // Bold condensed ZIARAX wordmark
            Row(
                modifier = Modifier
                    .scale(zoomAnim.value)
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                letters.forEachIndexed { i, ch ->
                    val progress = letterAnims[i].value
                    Text(
                        text = ch,
                        fontFamily = AntonFontFamily,
                        fontSize = (76f * scales[i]).sp,
                        color = ZiaraxRed,
                        modifier = Modifier
                            .alpha(progress.coerceIn(0f, 1f))
                            .offset(y = ((1f - progress) * 14f).dp)
                            .graphicsLayer {
                                scaleY = 0.72f + progress * 0.44f
                            }
                    )
                }
            }
        }
    }
}
