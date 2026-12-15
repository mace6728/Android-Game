package com.example.campussupply.ui.play

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.game.GameState
import com.example.campussupply.ui.Danger
import com.example.campussupply.ui.Dimens
import com.example.campussupply.ui.GameIcon
import com.example.campussupply.ui.iconRes
import com.example.campussupply.ui.labelRes
import com.example.campussupply.ui.ninePatch
import com.example.campussupply.ui.rememberPixelPx
import com.example.campussupply.ui.tone
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

/** 下方一排分類箱(地點)。點哪個箱子,就把最前面的物品送去那裡。 */
@Composable
internal fun BinRow(state: GameState, showHint: Boolean, onSort: (Int) -> Unit, onBounds: (Int, Rect) -> Unit) {
    val unit = rememberPixelPx()
    Row(
        Modifier
            .fillMaxWidth()
            .height(Dimens.BinRowHeight),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.bins.forEachIndexed { index, category ->
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (pressed) 0.93f else 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
                label = "binScale",
            )

            // 分類回饋:點對的箱子「接住」物品時彈一下;點錯的箱子抖動並閃紅光;
            // 答錯時再讓正確的箱子輕輕亮一下,告訴玩家本來該送去哪。
            val fxProgress = remember { Animatable(1f) } // 0→1,1 = 靜止
            var fxKind by remember { mutableStateOf(BinFx.None) }
            val shakePx = with(LocalDensity.current) { 8.dp.toPx() }
            OnNewSort(state.lastSort) { e ->
                val kind = when {
                    index == e.slot && e.correct -> BinFx.Hit
                    index == e.slot -> BinFx.Wrong
                    index == e.correctSlot && !e.correct && showHint -> BinFx.Hint
                    else -> return@OnNewSort
                }
                fxKind = kind
                // 等物品飛到箱子才有反應:答對時彈一下,答錯時被撞到才抖動。
                if (kind == BinFx.Hit) delay(CORRECT_FLIGHT_MS * 3L / 4L) else delay(WRONG_HIT_MS)
                fxProgress.snapTo(0f)
                fxProgress.animateTo(1f, tween(if (kind == BinFx.Wrong) 380 else 320, easing = LinearEasing))
            }

            val tone = category.tone()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    // 位置要在套用縮放/抖動之前記錄,飛行動畫才會飛到箱子「本來」的位置。
                    .onGloballyPositioned { onBounds(index, it.boundsInWindow()) }
                    .graphicsLayer {
                        val p = fxProgress.value
                        val bump = when (fxKind) {
                            BinFx.Hit -> 0.09f * sin(p * PI.toFloat())
                            BinFx.Hint -> 0.06f * sin(p * PI.toFloat())
                            else -> 0f
                        }
                        scaleX = scale * (1f + bump)
                        scaleY = scale * (1f + bump)
                        if (fxKind == BinFx.Wrong) translationX = shakeOffset(p, shakePx, cycles = 4)
                    }
                    .ninePatch(if (pressed) tone.pressed else tone.normal)
                    .drawWithContent {
                        drawContent()
                        // 回饋色只蓋在按鈕正面(扣掉邊框與下緣陰影),不蓋到像素外框。
                        val u = unit.toFloat()
                        val topLeft = Offset(3f * u, 3f * u)
                        val area = Size(size.width - 6f * u, size.height - 8f * u)
                        val fade = 1f - fxProgress.value
                        when (fxKind) {
                            BinFx.Hit -> drawRect(Color.White.copy(alpha = 0.45f * fade), topLeft, area)
                            BinFx.Hint -> drawRect(Color.White.copy(alpha = 0.35f * sin(fxProgress.value * PI.toFloat())), topLeft, area)
                            BinFx.Wrong -> drawRect(Danger.copy(alpha = 0.55f * fade), topLeft, area)
                            BinFx.None -> Unit
                        }
                    }
                    // 地點名稱(箱子裡的文字)會被合併成這顆按鈕的朗讀內容,
                    // onClickLabel 告訴 TalkBack 點下去會做什麼:「按兩下以把最前面的物品送到這裡」。
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClickLabel = stringResource(R.string.a11y_bin_action),
                        role = Role.Button,
                    ) { onSort(index) }
                    // 按鈕下緣有立體陰影,內容往上抬一點才會在正面中央。
                    .padding(bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    GameIcon(category.iconRes(), 48.dp)
                    Spacer(Modifier.height(2.dp))
                    Text(stringResource(category.labelRes()), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

/** 箱子上正在播放的回饋種類。 */
private enum class BinFx { None, Hit, Wrong, Hint }
