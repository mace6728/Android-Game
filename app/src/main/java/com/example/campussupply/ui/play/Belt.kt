package com.example.campussupply.ui.play

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.game.BeltItem
import com.example.campussupply.game.GameEngine
import com.example.campussupply.game.GameState
import com.example.campussupply.game.LevelTheme
import com.example.campussupply.game.SortResult
import com.example.campussupply.ui.BeltBackdrop
import com.example.campussupply.ui.BeltGray
import com.example.campussupply.ui.BeltStripe
import com.example.campussupply.ui.Danger
import com.example.campussupply.ui.Dimens
import com.example.campussupply.ui.GameIcon
import com.example.campussupply.ui.Ice
import com.example.campussupply.ui.Ink
import com.example.campussupply.ui.PixelTone
import com.example.campussupply.ui.Success
import com.example.campussupply.ui.bannerRes
import com.example.campussupply.ui.color
import com.example.campussupply.ui.iconRes
import com.example.campussupply.ui.labelRes
import com.example.campussupply.ui.ninePatch
import com.example.campussupply.ui.tone
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** 物品卡片左上角在輸送帶(寬 [widthPx]、高 [heightPx])裡的位置。輸送帶本身與飛行動畫共用,才不會對不上。 */
internal fun itemTopLeft(item: BeltItem, widthPx: Float, heightPx: Float, itemPx: Float): Offset {
    val beltW = widthPx * 0.62f
    val beltLeft = (widthPx - beltW) / 2f
    val left = beltLeft + (beltW - itemPx) * ((item.x - 0.35f) / 0.3f)
    return Offset(left, item.y * (heightPx - itemPx))
}

/**
 * 輸送帶。對 TalkBack 整條帶子是一個節點,只朗讀「最前面的物品是什麼」(也就是玩家下一步要分類的那一件),
 * 前面那件換了就會自動再唸一次;帶子上每件物品的圖示本身不另外朗讀。
 */
@Composable
internal fun Belt(
    state: GameState,
    modifier: Modifier,
    /** 一局結束時物品離場的進度 0..1;用 lambda 讀,動畫每一格只重畫、不重組。 */
    exitProgress: () -> Float = { 0f },
    /** 過關時物品往上飛走,失敗時往下掉出畫面。 */
    exitUp: Boolean = false,
) {
    val front = state.items.maxByOrNull { it.y }
    val description = if (front == null) {
        stringResource(R.string.a11y_belt_empty)
    } else {
        stringResource(R.string.a11y_belt_front, stringResource(front.type.labelRes()))
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds() // 條紋會畫到範圍外,要裁掉
            .background(BeltBackdrop)
            .clearAndSetSemantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        val density = LocalDensity.current
        val heightPx = with(density) { maxHeight.toPx() }
        val widthPx = with(density) { maxWidth.toPx() }
        val itemPx = with(density) { Dimens.ItemSize.toPx() }
        val beltW = widthPx * 0.62f
        val beltLeft = (widthPx - beltW) / 2f

        Canvas(Modifier.fillMaxSize()) {
            // 輸送帶(直角,配合像素風)
            drawRect(color = BeltGray, topLeft = Offset(beltLeft, 0f), size = Size(beltW, size.height))
            // 會移動的條紋,讓畫面有輸送帶往下動的感覺。
            val spacing = 56f
            val shift = (state.beltOffset * size.height) % spacing
            var y = -spacing + shift
            while (y < size.height) {
                drawRect(BeltStripe, Offset(beltLeft, y), Size(beltW, 10f))
                y += spacing
            }
            // 分類線
            drawLine(
                color = Danger,
                start = Offset(beltLeft - 12f, size.height - 4f),
                end = Offset(beltLeft + beltW + 12f, size.height - 4f),
                strokeWidth = 8f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 14f)),
            )
            // 結果閃光
            val flashAlpha = (state.resultFlash / GameEngine.RESULT_FLASH_SECONDS).coerceIn(0f, 1f) * 0.35f
            when (state.lastResult) {
                SortResult.Correct -> drawRect(Success.copy(alpha = flashAlpha))
                SortResult.Wrong, SortResult.Missed -> drawRect(Danger.copy(alpha = flashAlpha))
                SortResult.None -> Unit
            }
            if (state.isFrozen) drawRect(Ice.copy(alpha = 0.35f))
            // 主題關把輸送帶染一層淡淡的顏色,一眼看出這關不一樣。
            if (state.theme != LevelTheme.NORMAL) {
                drawRect(
                    color = state.theme.color().copy(alpha = 0.12f),
                    topLeft = Offset(beltLeft, 0f),
                    size = Size(beltW, size.height),
                )
            }
        }

        state.items.forEach { item ->
            val pos = itemTopLeft(item, widthPx, heightPx, itemPx)
            ItemCard(
                item = item,
                isFront = item.id == front?.id,
                // 大霧:離開頂端一小段之前,只看得到一個問號。
                fogged = state.levelDef?.fog == true && item.y < FOG_CLEAR_Y,
                // 容器是 TopCenter 對齊(給提示橫幅用),物品要明確靠左上再用 offset 定位,否則會多偏移半個寬度。
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(pos.x.roundToInt(), pos.y.roundToInt()) }
                    .graphicsLayer {
                        val p = exitProgress()
                        if (p > 0f) {
                            // 每件物品速度、旋轉方向稍微不同,看起來比較像「散掉」而不是整片平移。
                            val spread = 0.8f + (item.id % 3) * 0.2f
                            translationY = (if (exitUp) -1f else 1f) * p * heightPx * spread
                            rotationZ = p * ((item.id % 5) - 2) * 14f
                            alpha = 1f - p
                        }
                    },
            )
        }

        // 漏接:掉過分類線的物品不會瞬間消失,而是往外側翻倒、從帶子末端掉下去(被裁掉),上方飄出「愛心 −1」。
        val missed = remember { mutableStateListOf<MissedEntry>() }
        OnNewMiss(state.lastMiss) { e -> e.items.forEach { missed += MissedEntry(e.seq, it) } }
        missed.forEach { entry ->
            key(entry.seq, entry.item.id) {
                MissedItem(entry.item, itemTopLeft(entry.item, widthPx, heightPx, itemPx), itemPx) { missed.remove(entry) }
            }
        }

        // 提示橫幅:剛進入主題關、以及凍結中,可以同時顯示。
        val banners = buildList {
            if (state.themeBanner > 0f) {
                add(BannerSpec(state.theme.iconRes(), stringResource(state.theme.bannerRes()), state.theme.tone()))
            }
            if (state.noticeLeft > 0f) {
                add(BannerSpec(R.drawable.px_ui_shake, stringResource(R.string.banner_shuffled), PixelTone.Orange))
            }
            if (state.isFrozen) {
                add(BannerSpec(R.drawable.px_skill_freeze, stringResource(R.string.banner_frozen, state.freezeLeft), PixelTone.Blue))
            }
        }
        if (banners.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(top = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                banners.forEach { Banner(it.icon, it.text, it.tone) }
            }
        }
    }
}

private class MissedEntry(val seq: Int, val item: BeltItem)

private const val MISS_MS = 650

/** 一件漏接的物品從 [topLeft] 翻倒掉落;炸彈掉下去不扣命,只掉落不飄字。播完呼叫 [onDone]。 */
@Composable
private fun BoxScope.MissedItem(item: BeltItem, topLeft: Offset, itemPx: Float, onDone: () -> Unit) {
    val density = LocalDensity.current
    val risePx = with(density) { 40.dp.toPx() }
    val badgeW = with(density) { 96.dp.toPx() }
    val badgeLift = with(density) { 56.dp.toPx() }
    val dir = if (item.id % 2 == 0) 1f else -1f
    val progress = remember { Animatable(0f) }
    val finish by rememberUpdatedState(onDone)
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(MISS_MS, easing = LinearEasing))
        finish()
    }
    ItemCard(
        item = item,
        isFront = false,
        animatePulse = false,
        cardRes = if (item.isBomb) null else PixelTone.Orange.normal,
        modifier = Modifier
            .align(Alignment.TopStart)
            .offset { IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()) }
            .graphicsLayer {
                val p = progress.value
                // 先稍微往外側傾,再像越過邊緣一樣加速往下掉出輸送帶。
                translationX = dir * itemPx * 0.25f * p
                translationY = itemPx * 1.3f * p * p
                rotationZ = dir * 40f * FastOutSlowInEasing.transform(p)
                alpha = 1f - ((p - 0.6f) / 0.4f).coerceIn(0f, 1f)
            },
    )
    if (!item.isBomb) {
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset {
                    val p = FastOutSlowInEasing.transform(progress.value)
                    IntOffset(
                        (topLeft.x + itemPx / 2f - badgeW / 2f).roundToInt(),
                        (topLeft.y - badgeLift - risePx * p).roundToInt(),
                    )
                }
                .graphicsLayer {
                    val p = progress.value
                    alpha = 1f - ((p - 0.65f) / 0.35f).coerceIn(0f, 1f)
                    val pop = 1f + 0.25f * sin((p / 0.25f).coerceAtMost(1f) * (PI.toFloat() / 2f))
                    scaleX = pop
                    scaleY = pop
                }
                .ninePatch(PixelTone.Grey.normal)
                .padding(start = 12.dp, top = 4.dp, end = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) { LifeLostContent() }
    }
}

private class BannerSpec(val icon: Int, val text: String, val tone: PixelTone)

@Composable
private fun Banner(icon: Int, text: String, tone: PixelTone) {
    Row(
        modifier = Modifier
            .ninePatch(tone.normal)
            .padding(start = 16.dp, top = 6.dp, end = 16.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        GameIcon(icon, 32.dp)
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

/**
 * 輸送帶上的一件物品:Kenney 的卡片(最前面那件是黃色、其餘灰白)+ 16x16 的物品圖;最前面那件會輕輕跳動。
 * [cardRes] 可以指定別的底色,飛行動畫用它表示答對(黃)或答錯(橘)。
 */
@Composable
internal fun ItemCard(
    item: BeltItem,
    isFront: Boolean,
    modifier: Modifier,
    animatePulse: Boolean = true,
    cardRes: Int? = null,
    /** 大霧關卡:遠處的物品只顯示問號。 */
    fogged: Boolean = false,
) {
    val scale = if (isFront && animatePulse) rememberPulse() else 1f
    // 特殊物品要一眼認得出來:炸彈是深色卡片,金色物品是橘色卡片加星星徽章。
    val res = cardRes ?: when {
        item.isBomb -> PixelTone.Slate.normal
        item.golden -> PixelTone.Orange.normal
        isFront -> PixelTone.Yellow.normal
        else -> PixelTone.Grey.normal
    }
    Box(
        modifier = modifier
            .size(Dimens.ItemSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .ninePatch(res),
        contentAlignment = Alignment.Center,
    ) {
        if (fogged) {
            Text(
                "?",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink.copy(alpha = 0.35f),
                modifier = Modifier.padding(bottom = 6.dp),
            )
        } else {
            // 卡片下緣有立體陰影,物品圖往上抬一點才會在正面中央。
            GameIcon(item.type.iconRes(), 48.dp, Modifier.padding(bottom = 6.dp))
            if (item.golden) {
                GameIcon(
                    R.drawable.px_ui_star,
                    size = 22.dp,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 4.dp),
                )
            }
        }
    }
}

/** 大霧關卡中,物品要掉到這個位置(0 = 頂端,1 = 底線)以下才看得清楚。 */
private const val FOG_CLEAR_Y = 0.32f

@Composable
private fun rememberPulse(): Float {
    val transition = rememberInfiniteTransition(label = "frontPulse")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "frontPulseScale",
    )
    return scale
}
