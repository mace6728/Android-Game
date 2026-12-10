package com.example.campussupply.ui.play

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import com.example.campussupply.ui.Gold
import com.example.campussupply.ui.Ice
import com.example.campussupply.ui.Ink
import com.example.campussupply.ui.Success
import com.example.campussupply.ui.accent
import com.example.campussupply.ui.bannerRes
import com.example.campussupply.ui.color
import com.example.campussupply.ui.iconRes
import com.example.campussupply.ui.labelRes
import kotlin.math.roundToInt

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
internal fun Belt(state: GameState, modifier: Modifier) {
    val front = state.items.maxByOrNull { it.y }
    val description = if (front == null) {
        stringResource(R.string.a11y_belt_empty)
    } else {
        stringResource(R.string.a11y_belt_front, stringResource(front.type.labelRes()))
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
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
            // 輸送帶
            drawRoundRect(
                color = BeltGray,
                topLeft = Offset(beltLeft, 0f),
                size = Size(beltW, size.height),
                cornerRadius = CornerRadius(12f, 12f),
            )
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
                drawRoundRect(
                    color = state.theme.color().copy(alpha = 0.12f),
                    topLeft = Offset(beltLeft, 0f),
                    size = Size(beltW, size.height),
                    cornerRadius = CornerRadius(12f, 12f),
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
                    .offset { IntOffset(pos.x.roundToInt(), pos.y.roundToInt()) },
            )
        }

        // 提示橫幅:剛進入主題關、以及凍結中,可以同時顯示。
        val banners = buildList {
            if (state.themeBanner > 0f) {
                add(BannerSpec(state.theme.iconRes(), stringResource(state.theme.bannerRes()), state.theme.color()))
            }
            if (state.noticeLeft > 0f) {
                add(BannerSpec(R.drawable.ic_ui_shake, stringResource(R.string.banner_shuffled), Danger))
            }
            if (state.isFrozen) {
                add(BannerSpec(R.drawable.ic_skill_freeze, stringResource(R.string.banner_frozen, state.freezeLeft), Ice))
            }
        }
        if (banners.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(top = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                banners.forEach { Banner(it.icon, it.text, it.color) }
            }
        }
    }
}

private class BannerSpec(val icon: Int, val text: String, val color: Color)

@Composable
private fun Banner(icon: Int, text: String, color: Color) {
    Row(
        modifier = Modifier
            .shadow(4.dp, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(color)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        GameIcon(icon, Color.White, 20.dp)
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

/** 輸送帶上的一件物品:白色圓角卡片 + 陰影 + 各自的點綴色圖示,微微傾斜;最前面那件會輕輕跳動並有金框。 */
@Composable
internal fun ItemCard(
    item: BeltItem,
    isFront: Boolean,
    modifier: Modifier,
    animatePulse: Boolean = true,
    frontBorder: Color = Gold,
    /** 大霧關卡:遠處的物品只顯示問號。 */
    fogged: Boolean = false,
) {
    val shape = RoundedCornerShape(Dimens.CardRadius)
    val tilt = ((item.id * 37) % 13 - 6).toFloat() // -6°..+6°,每件固定,看起來像隨手放上去的
    val scale = if (isFront && animatePulse) rememberPulse() else 1f
    // 特殊物品一眼就要認得出來:炸彈是深色卡片加紅框(不管在不在最前面),金色物品是金色漸層加星星徽章。
    val background = when {
        item.isBomb -> Brush.verticalGradient(listOf(Color(0xFF3A3D52), Color(0xFF22243A)))
        item.golden -> Brush.verticalGradient(listOf(Color(0xFFFFEFB0), Color(0xFFFFC93D)))
        else -> Brush.verticalGradient(listOf(Color.White, Color.White))
    }
    val border = when {
        item.isBomb -> Danger
        isFront -> frontBorder
        else -> null
    }
    val iconTint = when {
        item.isBomb -> Color(0xFFFF6B6B)
        else -> item.type.accent().copy(alpha = if (isFront) 1f else 0.85f)
    }
    Box(
        modifier = modifier
            .size(Dimens.ItemSize)
            .graphicsLayer {
                rotationZ = tilt
                scaleX = scale
                scaleY = scale
            }
            .shadow(if (isFront) 10.dp else 4.dp, shape)
            .clip(shape)
            .background(background)
            .then(if (border != null) Modifier.border(3.dp, border, shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (fogged) {
            Text("?", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Ink.copy(alpha = 0.35f))
        } else {
            GameIcon(item.type.iconRes(), tint = iconTint, size = 38.dp)
        }
        if (item.golden && !fogged) {
            GameIcon(
                R.drawable.ic_ui_star,
                tint = Color(0xFFB87800),
                size = 18.dp,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 3.dp, end = 3.dp),
            )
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
