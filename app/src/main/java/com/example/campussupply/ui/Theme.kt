package com.example.campussupply.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.campussupply.game.Category

val Cream = Color(0xFFFFF8E7)
val Ink = Color(0xFF2B2B3A)
val BeltBackdrop = Color(0xFFDDE3EC)
val BeltGray = Color(0xFF4A4E5A)
val BeltStripe = Color(0xFF5E6370)
val Danger = Color(0xFFE5484D)
val Success = Color(0xFF30A46C)
val Ice = Color(0xFF7CC8F2)
val Gold = Color(0xFFF5B301)

/** 共用的尺寸。可點的元件至少 [TouchTarget](Android 無障礙建議的 48dp)。 */
object Dimens {
    val TouchTarget = 48.dp
    /** 物品卡片的邊長:24 個素材像素 × 3dp;裡面放 16x16 的物品圖(48dp)。 */
    val ItemSize = 72.dp
    val BinRowHeight = 112.dp
    val CardRadius = 16.dp
}

/** 地點的代表色,和地點按鈕同一組(Okabe-Ito 色盲友善色盤,見 docs/art/gen_bin_buttons.py)。 */
fun Category.color(): Color = when (this) {
    Category.LIBRARY -> Color(0xFF0072B2)
    Category.CAFETERIA -> Color(0xFFE69F00)
    Category.CLUB -> Color(0xFF009E73)
    Category.DORM -> Color(0xFFCC79A7)
}

private val Scheme = lightColorScheme(
    primary = Color(0xFF3F7CE0),
    onPrimary = Color.White,
    secondary = Color(0xFFF29A2E),
    background = Cream,
    surface = Color.White,
    onBackground = Ink,
    onSurface = Ink,
)

@Composable
fun CampusTheme(content: @Composable () -> Unit) {
    // 這款遊戲固定使用明亮的校園配色,不跟隨系統深色模式。
    MaterialTheme(colorScheme = Scheme, content = content)
}
