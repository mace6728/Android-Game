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
import com.example.campussupply.game.MissEffect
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
private const val WRONG_FLIGHT_MS = 760

/** 答錯時物品撞到箱子的時間點(飛行進度);撞到之前一路加速衝向箱子。 */
private const val WRONG_HIT = 0.3f

/** 答錯時物品撞到箱子的時刻(毫秒),箱子抖動、畫面震動要等到這時才開始。 */
internal const val WRONG_HIT_MS = (WRONG_FLIGHT_MS * WRONG_HIT).toLong()
private const val POPUP_MS = 800

/**
 * 只在「出現新的一次分類」時執行 [block];畫面重組或旋轉後不會把舊的動畫再播一次。
 * 動畫在獨立的 scope 裡跑,連點時前一個動畫不會被中途砍掉而卡在半路。
 */
@Composable
internal fun OnNewSort(fx: SortEffect?, block: suspend (SortEffect) -> Unit) = OnNewEffect(fx, fx?.seq, block)

/** 同 [OnNewSort],給「物品掉過分類線」用。 */
@Composable
internal fun OnNewMiss(fx: MissEffect?, block: suspend (MissEffect) -> Unit) = OnNewEffect(fx, fx?.seq, block)

@Composable
private fun <T : Any> OnNewEffect(fx: T?, seq: Int?, block: suspend (T) -> Unit) {
    var handled by remember { mutableIntStateOf(seq ?: 0) }
    val scope = rememberCoroutineScope()
    val currentBlock by rememberUpdatedState(block)
    LaunchedEffect(seq) {
        val e = fx ?: return@LaunchedEffect
        if (seq == null || seq == handled) return@LaunchedEffect
        handled = seq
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
    val fallPx = with(density) { 170.dp.toPx() }
    val driftPx = with(density) { 80.dp.toPx() }
    val hopPx = with(density) { 44.dp.toPx() }
    val binHalfPx = with(density) { Dimens.BinRowHeight.toPx() } / 2f
    // 答錯彈開後的拋物線 y = -a·t + (a + fall)·t²:先往上彈到 hopPx 高,再加速掉下 fallPx。
    val hopA = 2f * hopPx + 2f * kotlin.math.sqrt(hopPx * hopPx + hopPx * fallPx)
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

    /** 依進度算出卡片中心。答對:拋物線衝進箱子;答錯:撞向箱子一小段,被彈得往上跳,再受重力掉下去。 */
    fun center(p: Float): Offset {
        if (fx.correct) {
            val e = FastOutLinearInEasing.transform(p)
            val base = lerpOffset(from, entry.target, e)
            return base.copy(y = base.y - sin(p * PI.toFloat()) * arcPx)
        }
        // 撞擊點:卡片下緣剛好壓到箱子上緣一點點。
        val bump = Offset(entry.target.x, entry.target.y - binHalfPx - itemPx * 0.35f)
        return if (p < WRONG_HIT) {
            lerpOffset(from, bump, FastOutLinearInEasing.transform(p / WRONG_HIT))
        } else {
            val e = (p - WRONG_HIT) / (1f - WRONG_HIT)
            Offset(bump.x + dir * driftPx * e, bump.y - hopA * e + (hopA + fallPx) * e * e)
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
                    val back = ((p - WRONG_HIT) / (1f - WRONG_HIT)).coerceIn(0f, 1f)
                    // 撞到箱子的瞬間壓扁一下,看得出「被擋回來」。
                    val squash = 0.18f * sin(((p - WRONG_HIT) / 0.14f).coerceIn(0f, 1f) * PI.toFloat())
                    alpha = 1f - ((back - 0.55f) / 0.45f).coerceIn(0f, 1f)
                    scaleX = (1f - 0.15f * back) * (1f + squash)
                    scaleY = (1f - 0.15f * back) * (1f - squash)
                    rotationZ = dir * 55f * back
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
                val p = popupProgress(fx, progress.value)
                IntOffset(
                    (target.x - widthPx / 2f).roundToInt(),
                    (target.y - liftPx - risePx * FastOutSlowInEasing.transform(p)).roundToInt(),
                )
            }
            .graphicsLayer {
                val p = popupProgress(fx, progress.value)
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
                LifeLostContent()
            }
        }
    }
}

/** 飄字的進度:答對等物品快入箱、答錯等物品撞到箱子才出現。 */
private fun popupProgress(fx: SortEffect, raw: Float): Float {
    val start = if (fx.correct) 0.15f else WRONG_HIT_MS.toFloat() / POPUP_MS
    return ((raw - start) / (1f - start)).coerceIn(0f, 1f)
}

/** 「愛心 −1」飄字的內容,答錯與漏接共用。 */
@Composable
internal fun LifeLostContent() {
    GameIcon(R.drawable.px_ui_heart, 32.dp)
    Text("−1", color = Danger, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
}


private fun lerpOffset(a: Offset, b: Offset, t: Float) = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
