package com.example.campussupply.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.campussupply.R

/**
 * 結算頁逐項出現用:[shown] 變成 true 時淡入並往上滑一點。
 * 版面一開始就排好(只是透明),出現時不會把下面的東西擠來擠去;還沒出現前也點不到,避免誤觸。
 */
@Composable
internal fun Reveal(
    shown: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val progress by animateFloatAsState(if (shown) 1f else 0f, tween(REVEAL_MS), label = "reveal")
    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = progress
                translationY = (1f - progress) * 20.dp.toPx()
            }
            .then(if (shown) Modifier else Modifier.pointerInput(Unit) { blockTouches() }),
        content = content,
    )
}

/** 在子元件之前攔下所有觸控。 */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.blockTouches() {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
}

/**
 * 結算頁的三顆星:前 [shownCount] 顆已經出現。拿到的星星「蹦」出來,沒拿到的灰色星星安靜淡入。
 */
@Composable
internal fun RevealStars(earned: Int, shownCount: Int, size: Dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(3) { i ->
            val gotIt = i < earned
            val scale by animateFloatAsState(
                targetValue = if (i < shownCount) 1f else 0f,
                animationSpec = if (gotIt) spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium) else tween(REVEAL_MS),
                label = "star$i",
            )
            GameIcon(
                R.drawable.px_ui_star,
                size,
                Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = scale.coerceIn(0f, 1f)
                },
                grayed = !gotIt,
            )
        }
    }
}

private const val REVEAL_MS = 260
