package com.example.campussupply.ui.play

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.ui.GameIcon
import com.example.campussupply.ui.PixelTone
import com.example.campussupply.ui.ninePatch
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 一局結束的那一刻蓋在遊玩畫面上:畫面變暗、彈出「過關!」或「沒送完」的牌子(過關再加上掉落的星星),
 * 停一下讓玩家看清楚,再呼叫 [onDone] 切到結算頁。
 * 這段時間會吃掉所有點擊,最後一下點箱子不會誤點到結算頁剛出現的按鈕。
 */
@Composable
internal fun EndOverlay(
    won: Boolean,
    title: String,
    reduceMotion: Boolean,
    onDone: () -> Unit,
) {
    val dim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val pop = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val done by rememberUpdatedState(onDone)

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            // 不播動畫,但還是停一下,讓玩家(和 TalkBack)知道這局結束了。
            delay(REDUCED_HOLD_MS)
        } else {
            launch { dim.animateTo(1f, tween(DIM_MS)) }
            delay(POP_DELAY_MS)
            pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
            delay(HOLD_MS)
        }
        done()
    }

    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black.copy(alpha = MAX_DIM * dim.value)) }
            // 真的把觸控吃掉,底下的箱子與技能鈕點不到。
            .pointerInput(Unit) { detectTapGestures { } }
            .semantics { paneTitle = title },
        contentAlignment = Alignment.Center,
    ) {
        if (won && !reduceMotion) FallingStars()
        Row(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                    alpha = pop.value.coerceIn(0f, 1f)
                    rotationZ = if (won) -3f else 2f
                }
                .ninePatch(if (won) PixelTone.Green.normal else PixelTone.Orange.normal)
                .padding(start = 24.dp, top = 14.dp, end = 24.dp, bottom = 24.dp)
                .semantics(mergeDescendants = true) {
                    heading()
                    liveRegion = LiveRegionMode.Assertive
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GameIcon(if (won) R.drawable.px_ui_trophy else R.drawable.px_ui_heart_broken, 48.dp)
            Text(
                title,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** 過關時從上方飄下來的星星,純裝飾。 */
@Composable
private fun FallingStars() {
    val stars = remember {
        val rnd = Random(7)
        List(STAR_COUNT) {
            StarSpec(
                x = rnd.nextFloat(),
                start = rnd.nextFloat() * 0.35f,
                speed = 0.8f + rnd.nextFloat() * 0.5f,
                spin = (rnd.nextFloat() - 0.5f) * 540f,
            )
        }
    }
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(STARS_MS, easing = LinearEasing)) }

    BoxWithConstraints(Modifier.fillMaxSize().clearAndSetSemantics { }) {
        val density = LocalDensity.current
        val w = with(density) { maxWidth.toPx() }
        val h = with(density) { maxHeight.toPx() }
        val starPx = with(density) { 32.dp.toPx() }
        stars.forEach { s ->
            GameIcon(
                R.drawable.px_ui_star,
                32.dp,
                Modifier
                    .align(Alignment.TopStart)
                    .graphicsLayer {
                        val p = ((t.value - s.start) * s.speed).coerceAtLeast(0f)
                        translationX = s.x * (w - starPx)
                        translationY = -starPx + p * (h + starPx)
                        rotationZ = p * s.spin
                        alpha = if (p <= 0f) 0f else (1.3f - p).coerceIn(0f, 1f)
                    },
            )
        }
    }
}

private class StarSpec(val x: Float, val start: Float, val speed: Float, val spin: Float)

private const val MAX_DIM = 0.5f
private const val DIM_MS = 450
private const val POP_DELAY_MS = 200L
private const val HOLD_MS = 750L
private const val REDUCED_HOLD_MS = 1_000L
private const val STARS_MS = 1_600
private const val STAR_COUNT = 14
