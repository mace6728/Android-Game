package com.example.campussupply.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.campussupply.R
import kotlin.math.roundToInt

/*
 * 像素風 UI 的共用元件。
 *  - 物品 / 地點 / 技能 / 小圖示是 16x16 的 PNG(res/drawable-nodpi/px_*.png),自己用程式畫的,見 docs/art/。
 *  - 按鈕與面板是 Kenney「Pixel UI Pack」的九宮格(res/drawable-nodpi/ui_*.png),CC0 授權。
 * 所有點陣圖一律用最近鄰(FilterQuality.None)放大,而且放大倍率取整數,邊緣才不會糊。
 */

/** 美術裡的 1 個像素在螢幕上占幾 dp。物品卡片(24 像素)= 72dp、物品圖(16 像素)= 48dp。 */
internal val PixelDp = 3.dp

/** 九宮格四個邊的寬度,單位是「素材裡的像素」。Kenney 彩色按鈕:左右上各 3、下緣(含立體陰影)5。 */
internal data class NineInsets(val left: Int = 3, val top: Int = 3, val right: Int = 3, val bottom: Int = 5)

/** 一個素材像素 = 幾個螢幕像素(取整數,至少 1)。 */
@Composable
internal fun rememberPixelPx(): Int {
    val density = LocalDensity.current
    return remember(density) { with(density) { PixelDp.toPx() }.roundToInt().coerceAtLeast(1) }
}

/** 把 [res] 當九宮格背景畫滿整個元件。角落不拉伸,邊與中間用最近鄰拉開。 */
@Composable
internal fun Modifier.ninePatch(@DrawableRes res: Int, insets: NineInsets = NineInsets()): Modifier {
    val image = ImageBitmap.imageResource(res)
    val unit = rememberPixelPx()
    return this.drawBehind { drawNinePatch(image, insets, unit) }
}

private fun DrawScope.drawNinePatch(image: ImageBitmap, ins: NineInsets, unit: Int) {
    val w = size.width.roundToInt()
    val h = size.height.roundToInt()
    if (w <= 0 || h <= 0) return
    var l = ins.left * unit
    var r = ins.right * unit
    var t = ins.top * unit
    var b = ins.bottom * unit
    // 元件比兩邊的邊框加起來還小時,等比例縮小邊框,避免左右(上下)重疊。
    if (l + r > w) {
        val k = w.toFloat() / (l + r)
        l = (l * k).toInt()
        r = w - l
    }
    if (t + b > h) {
        val k = h.toFloat() / (t + b)
        t = (t * k).toInt()
        b = h - t
    }
    val xs = intArrayOf(0, ins.left, image.width - ins.right, image.width)
    val ys = intArrayOf(0, ins.top, image.height - ins.bottom, image.height)
    val xd = intArrayOf(0, l, w - r, w)
    val yd = intArrayOf(0, t, h - b, h)
    for (j in 0..2) {
        for (i in 0..2) {
            val dw = xd[i + 1] - xd[i]
            val dh = yd[j + 1] - yd[j]
            if (dw <= 0 || dh <= 0) continue
            drawImage(
                image = image,
                srcOffset = IntOffset(xs[i], ys[j]),
                srcSize = IntSize(xs[i + 1] - xs[i], ys[j + 1] - ys[j]),
                dstOffset = IntOffset(xd[i], yd[j]),
                dstSize = IntSize(dw, dh),
                filterQuality = FilterQuality.None,
            )
        }
    }
}

/**
 * 介面點擊聲。由 CampusApp 提供(會跟著「音效」設定),預設什麼都不做,所以預覽與測試不需要設定。
 */
internal val LocalTapSound = staticCompositionLocalOf<() -> Unit> { {} }

/**
 * 像素按鈕:平常畫 [normal],按住時換成 [pressed] 並讓內容往下沉一點。
 * 九宮格下緣有立體陰影,所以內容會整體往上抬一些,看起來才在按鈕正面的中央。
 */
@Composable
internal fun PixelButton(
    @DrawableRes normal: Int,
    @DrawableRes pressed: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: Role = Role.Button,
    /** 單選的選項才需要:告訴 TalkBack 這個按鈕目前有沒有被選中。 */
    selected: Boolean? = null,
    /** 點下去是否播放介面點擊聲;技能鈕等本身就有音效的按鈕關掉,避免兩個聲音疊在一起。 */
    tapSound: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val tap = LocalTapSound.current
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val down = isPressed && enabled
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.7f)
            .ninePatch(if (down) pressed else normal)
            .then(if (selected != null) Modifier.semantics { this.selected = selected } else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = role,
                onClick = {
                    if (tapSound) tap()
                    onClick()
                },
            )
            .padding(top = if (down) 3.dp else 0.dp, bottom = if (down) 0.dp else 6.dp),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** 常用按鈕色。 */
internal enum class PixelTone(@param:DrawableRes val normal: Int, @param:DrawableRes val pressed: Int) {
    Blue(R.drawable.ui_btn_blue, R.drawable.ui_btn_blue_pressed),
    Green(R.drawable.ui_btn_green, R.drawable.ui_btn_green_pressed),
    Orange(R.drawable.ui_btn_orange, R.drawable.ui_btn_orange_pressed),
    Yellow(R.drawable.ui_btn_yellow, R.drawable.ui_btn_yellow_pressed),
    Grey(R.drawable.ui_btn_grey, R.drawable.ui_btn_grey_pressed),
    Slate(R.drawable.ui_panel_slate, R.drawable.ui_panel_slate_pressed),

    // 四個地點專用的顏色(Okabe-Ito 色盲友善色盤),由 docs/art/gen_bin_buttons.py 從藍色按鈕重新上色。
    BinLibrary(R.drawable.ui_bin_library, R.drawable.ui_bin_library_pressed),
    BinCafeteria(R.drawable.ui_bin_cafeteria, R.drawable.ui_bin_cafeteria_pressed),
    BinClub(R.drawable.ui_bin_club, R.drawable.ui_bin_club_pressed),
    BinDorm(R.drawable.ui_bin_dorm, R.drawable.ui_bin_dorm_pressed),
}

@Composable
internal fun PixelButton(
    tone: PixelTone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: Role = Role.Button,
    selected: Boolean? = null,
    tapSound: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) = PixelButton(tone.normal, tone.pressed, onClick, modifier, enabled, role, selected, tapSound, content)

/** 白底(或其他底色)的像素面板,內容自動留出邊框。 */
@Composable
internal fun PixelCard(
    modifier: Modifier = Modifier,
    @DrawableRes res: Int = R.drawable.ui_panel_white,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.ninePatch(res).padding(start = 18.dp, top = 15.dp, end = 18.dp, bottom = 24.dp),
        content = content,
    )
}

/**
 * 開關:綠色 = 開,灰色 = 關,白色方塊在左右滑動。
 * [onCheckedChange] 為 null 表示外層整列已經是開關(toggleable),這裡只負責畫面,不另外攔截點擊。
 */
@Composable
internal fun PixelToggle(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val tap = LocalTapSound.current
    Box(
        modifier = modifier
            .size(width = 66.dp, height = 42.dp)
            .ninePatch(if (checked) R.drawable.ui_btn_green else R.drawable.ui_panel_slate)
            .then(
                if (onCheckedChange != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Switch,
                    ) {
                        tap()
                        onCheckedChange(!checked)
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        Box(
            Modifier
                .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                .padding(horizontal = 6.dp)
                .padding(bottom = 6.dp)
                .size(30.dp)
                .ninePatch(R.drawable.ui_btn_grey, NineInsets(3, 3, 3, 5)),
        )
    }
}

/**
 * 像素圖示。[size] 會被調整成「16 的整數倍(螢幕像素)」,每個素材像素才會是整數個螢幕像素。
 * [grayed] 用來表示「已失去」(例如用掉的愛心)。
 */
@Composable
fun GameIcon(
    @DrawableRes res: Int,
    size: Dp = 32.dp,
    modifier: Modifier = Modifier,
    grayed: Boolean = false,
    /** 純裝飾時留空,讓 TalkBack 略過;單獨出現、有功能的圖示(例如按鈕)要提供說明。 */
    contentDescription: String? = null,
) {
    val image = ImageBitmap.imageResource(res)
    val density = LocalDensity.current
    val snappedPx = (with(density) { size.toPx() } / 16f).roundToInt().coerceAtLeast(1) * 16
    Image(
        bitmap = image,
        contentDescription = contentDescription,
        modifier = modifier.size(with(density) { snappedPx.toDp() }),
        alpha = if (grayed) 0.55f else 1f,
        colorFilter = if (grayed) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null,
        filterQuality = FilterQuality.None,
    )
}
