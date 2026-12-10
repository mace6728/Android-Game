package com.example.campussupply.ui.play

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.game.SortEffect
import com.example.campussupply.ui.Danger
import com.example.campussupply.ui.Dimens
import com.example.campussupply.ui.GameIcon
import com.example.campussupply.ui.Gold
import com.example.campussupply.ui.PixelTone
import com.example.campussupply.ui.Success
import com.example.campussupply.ui.ninePatch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * 分類回饋動畫:引擎只負責在 GameState.lastSort 記下「剛剛分了什麼、送去哪、對不對」,
 * 這裡把它變成畫面上的飛行、彈跳、抖動與得分飄字。規則與動畫分開,game/ 仍然不依賴 Android。
 */

/** 一次正在播放的飛行動畫。座標都已換算成「特效層」的像素座標。 */
internal class FlyingSortEntry(
    val fx: SortEffect,
    /** 物品卡片左上角的起點。 */
    val start: Offset,
    /** 目標箱子的中心點。 */
    val target: Offset,
)

internal const val CORRECT_FLIGHT_MS = 300
private const val WRONG_FLIGHT_MS = 520
private const val POPUP_MS = 800

/**
 * 只在「出現新的一次分類」時執行 [block];畫面重組或旋轉後不會把舊的動畫再播一次。
 * 動畫在獨立的 scope 裡跑,連點時前一個動畫不會被中途砍掉而卡在半路。
 */
@Composable
internal fun OnNewSort(fx: SortEffect?, block: suspend (SortEffect) -> Unit) {
    var handled by remember { mutableIntStateOf(fx?.seq ?: 0) }
    val scope = rememberCoroutineScope()
    val currentBlock by rememberUpdatedState(block)
    LaunchedEffect(fx?.seq) {
        val e = fx ?: return@LaunchedEffect
        if (e.seq == handled) return@LaunchedEffect
        handled = e.seq
        scope.launch { currentBlock(e) }
    }
}

/** 螢幕左右抖動的位移(像素)。[progress] 0→1,衰減的正弦波。 */
internal fun shakeOffset(progress: Float, amplitudePx: Float, cycles: Int = 5): Float =
    sin(progress * cycles * 2f * PI.toFloat()) * (1f - progress) * amplitudePx

/** 一件被分類的物品飛向箱子(答對)或被彈回去(答錯),加上得分/扣命的飄字。播完會呼叫 [onDone]。 */
@Composable
internal fun FlyingSort(entry: FlyingSortEntry, onDone: () -> Unit) {
    val fx = entry.fx
    val density = LocalDensity.current
    val itemPx = with(density) { Dimens.ItemSize.toPx() }
    val arcPx = with(density) { 36.dp.toPx() }
    val fallPx = with(density) { 120.dp.toPx() }
    val driftPx = with(density) { 70.dp.toPx() }
    val dir = if (fx.item.id % 2 == 0) 1f else -1f // 被彈走的方向,每件固定

    val flight = remember { Animatable(0f) }
    val popup = remember { Animatable(0f) }
    val finish by rememberUpdatedState(onDone)
    LaunchedEffect(Unit) {
        launch { popup.animateTo(1f, tween(POPUP_MS, easing = LinearEasing)) }
        flight.animateTo(1f, tween(if (fx.correct) CORRECT_FLIGHT_MS else WRONG_FLIGHT_MS, easing = LinearEasing))
        delay((POPUP_MS - (if (fx.correct) CORRECT_FLIGHT_MS else WRONG_FLIGHT_MS)).toLong().coerceAtLeast(0))
        finish()
    }

    val half = Offset(itemPx / 2f, itemPx / 2f)
    val from = entry.start + half

    /** 依進度算出卡片中心。答對:拋物線衝進箱子;答錯:撞向箱子一小段,再被彈開、掉下去。 */
    fun center(p: Float): Offset {
        if (fx.correct) {
            val e = FastOutLinearInEasing.transform(p)
            val base = lerpOffset(from, entry.target, e)
            return base.copy(y = base.y - sin(p * PI.toFloat()) * arcPx)
        }
        val bump = lerpOffset(from, entry.target, 0.42f)
        return if (p < 0.3f) {
            lerpOffset(from, entry.target, 0.42f * FastOutSlowInEasing.transform(p / 0.3f))
        } else {
            val e = (p - 0.3f) / 0.7f
            Offset(bump.x + dir * driftPx * e, bump.y + fallPx * e * e)
        }
    }

    ItemCard(
        item = fx.item,
        isFront = true,
        animatePulse = false,
        cardRes = if (fx.correct) PixelTone.Yellow.normal else PixelTone.Orange.normal,
        modifier = Modifier
            .offset {
                val c = center(flight.value)
                IntOffset((c.x - itemPx / 2f).roundToInt(), (c.y - itemPx / 2f).roundToInt())
            }
            .graphicsLayer {
                val p = flight.value
                if (fx.correct) {
                    val e = FastOutLinearInEasing.transform(p)
                    scaleX = 1.1f - 0.75f * e
                    scaleY = scaleX
                    alpha = 1f - ((p - 0.7f) / 0.3f).coerceIn(0f, 1f)
                    rotationZ = dir * 25f * e
                } else {
                    val back = ((p - 0.3f) / 0.7f).coerceIn(0f, 1f)
                    alpha = 1f - ((back - 0.4f) / 0.6f).coerceIn(0f, 1f)
                    scaleX = 1f - 0.2f * back
                    scaleY = scaleX
                    rotationZ = dir * 70f * back
                }
            },
    )

    ScorePopup(fx, entry.target, popup)
}

/** 答對:+分數(綠);答錯:失去一顆心(紅)。從箱子上方往上飄再淡出。 */
@Composable
private fun ScorePopup(fx: SortEffect, target: Offset, progress: Animatable<Float, *>) {
    val density = LocalDensity.current
    val widthPx = with(density) { 96.dp.toPx() }
    val risePx = with(density) { 64.dp.toPx() }
    val liftPx = with(density) { 70.dp.toPx() } // 從箱子中心往上抬,避免蓋住箱子本身
    val color = if (fx.correct) Success else Danger
    Box(
        modifier = Modifier
            .width(96.dp)
            .offset {
                // 答對的飄字等物品入箱後才出現(進度 0.35 之後)。
                val p = ((progress.value - 0.15f) / 0.85f).coerceIn(0f, 1f)
                IntOffset(
                    (target.x - widthPx / 2f).roundToInt(),
                    (target.y - liftPx - risePx * FastOutSlowInEasing.transform(p)).roundToInt(),
                )
            }
            .graphicsLayer {
                val p = ((progress.value - 0.15f) / 0.85f).coerceIn(0f, 1f)
                alpha = if (p <= 0f) 0f else 1f - ((p - 0.6f) / 0.4f).coerceIn(0f, 1f)
                val pop = 1f + 0.25f * sin(p.coerceAtMost(0.3f) / 0.3f * (PI.toFloat() / 2f))
                scaleX = pop
                scaleY = pop
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .ninePatch(PixelTone.Grey.normal)
                .padding(start = 12.dp, top = 4.dp, end = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (fx.correct) {
                Text("+${fx.points}", color = color, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            } else {
                GameIcon(R.drawable.px_ui_heart, 32.dp)
                Text("−1", color = color, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

private fun lerpOffset(a: Offset, b: Offset, t: Float) = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
