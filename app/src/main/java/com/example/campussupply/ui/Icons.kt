package com.example.campussupply.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.campussupply.R
import com.example.campussupply.game.Category
import com.example.campussupply.game.Difficulty
import com.example.campussupply.game.ItemType
import com.example.campussupply.game.LevelTheme
import com.example.campussupply.game.Skill

/*
 * 所有圖示來自 Google「Material Symbols」(Rounded、填滿樣式),授權為 Apache License 2.0,
 * 已轉成 Android 向量圖(res/drawable/ic_*.xml),可用顏色著色、任意縮放,不受手機 emoji 字型影響。
 * 這個檔案是「遊戲規則」與「圖示資源」之間唯一的對應表,game/ 套件因此不必依賴 Android。
 */

@DrawableRes
fun ItemType.iconRes(): Int = when (this) {
    ItemType.BOOK -> R.drawable.ic_item_book
    ItemType.NOTES -> R.drawable.ic_item_notes
    ItemType.PENCIL -> R.drawable.ic_item_pencil
    ItemType.TEXTBOOK -> R.drawable.ic_item_textbook
    ItemType.NOODLES -> R.drawable.ic_item_noodles
    ItemType.RICE_BOWL -> R.drawable.ic_item_rice_bowl
    ItemType.BURGER -> R.drawable.ic_item_burger
    ItemType.APPLE -> R.drawable.ic_item_apple
    ItemType.SOCCER -> R.drawable.ic_item_soccer
    ItemType.MUSIC -> R.drawable.ic_item_music
    ItemType.BASKETBALL -> R.drawable.ic_item_basketball
    ItemType.PALETTE -> R.drawable.ic_item_palette
    ItemType.BED -> R.drawable.ic_item_bed
    ItemType.SHIRT -> R.drawable.ic_item_shirt
    ItemType.LAUNDRY -> R.drawable.ic_item_laundry
    ItemType.TOY -> R.drawable.ic_item_toy
    ItemType.BOMB -> R.drawable.ic_item_bomb
}

@DrawableRes
fun Category.iconRes(): Int = when (this) {
    Category.LIBRARY -> R.drawable.ic_cat_library
    Category.CAFETERIA -> R.drawable.ic_cat_cafeteria
    Category.CLUB -> R.drawable.ic_cat_club
    Category.DORM -> R.drawable.ic_cat_dorm
}

@DrawableRes
fun Skill.iconRes(): Int = when (this) {
    Skill.FREEZE -> R.drawable.ic_skill_freeze
    Skill.CLEAR -> R.drawable.ic_skill_clear
}

/* 顯示用的文字也放在 UI 層(strings.xml),game/ 只放規則,不碰語言。 */

@StringRes
fun ItemType.labelRes(): Int = when (this) {
    ItemType.BOOK -> R.string.item_book
    ItemType.NOTES -> R.string.item_notes
    ItemType.PENCIL -> R.string.item_pencil
    ItemType.TEXTBOOK -> R.string.item_textbook
    ItemType.NOODLES -> R.string.item_noodles
    ItemType.RICE_BOWL -> R.string.item_rice_bowl
    ItemType.BURGER -> R.string.item_burger
    ItemType.APPLE -> R.string.item_apple
    ItemType.SOCCER -> R.string.item_soccer
    ItemType.MUSIC -> R.string.item_music
    ItemType.BASKETBALL -> R.string.item_basketball
    ItemType.PALETTE -> R.string.item_palette
    ItemType.BED -> R.string.item_bed
    ItemType.SHIRT -> R.string.item_shirt
    ItemType.LAUNDRY -> R.string.item_laundry
    ItemType.TOY -> R.string.item_toy
    ItemType.BOMB -> R.string.item_bomb
}

@StringRes
fun Category.labelRes(): Int = when (this) {
    Category.LIBRARY -> R.string.cat_library
    Category.CAFETERIA -> R.string.cat_cafeteria
    Category.CLUB -> R.string.cat_club
    Category.DORM -> R.string.cat_dorm
}

@StringRes
fun Skill.labelRes(): Int = when (this) {
    Skill.FREEZE -> R.string.skill_freeze
    Skill.CLEAR -> R.string.skill_clear
}

@StringRes
fun Difficulty.labelRes(): Int = when (this) {
    Difficulty.EASY -> R.string.difficulty_easy
    Difficulty.NORMAL -> R.string.difficulty_normal
    Difficulty.HARD -> R.string.difficulty_hard
}

@StringRes
fun LevelTheme.labelRes(): Int = when (this) {
    LevelTheme.NORMAL -> R.string.theme_normal
    LevelTheme.RUSH -> R.string.theme_rush
    LevelTheme.BOMBS -> R.string.theme_bombs
    LevelTheme.GOLD -> R.string.theme_gold
    LevelTheme.FOCUS -> R.string.theme_focus
}

/** 剛進入主題關時橫幅上的說明(比名稱多一句該怎麼玩)。 */
@StringRes
fun LevelTheme.bannerRes(): Int = when (this) {
    LevelTheme.NORMAL -> R.string.theme_normal
    LevelTheme.RUSH -> R.string.theme_rush_banner
    LevelTheme.BOMBS -> R.string.theme_bombs_banner
    LevelTheme.GOLD -> R.string.theme_gold_banner
    LevelTheme.FOCUS -> R.string.theme_focus_banner
}

@DrawableRes
fun LevelTheme.iconRes(): Int = when (this) {
    LevelTheme.NORMAL -> R.drawable.ic_ui_package
    LevelTheme.RUSH -> R.drawable.ic_ui_bolt
    LevelTheme.BOMBS -> R.drawable.ic_item_bomb
    LevelTheme.GOLD -> R.drawable.ic_ui_star
    LevelTheme.FOCUS -> R.drawable.ic_ui_shipping
}

/** 主題的代表色:橫幅底色,也用來把輸送帶微微染色,讓玩家一眼看出這關不一樣。 */
fun LevelTheme.color(): Color = when (this) {
    LevelTheme.NORMAL -> Color(0xFF3D7EDD)
    LevelTheme.RUSH -> Color(0xFFF29A2E)
    LevelTheme.BOMBS -> Color(0xFFD64550)
    LevelTheme.GOLD -> Color(0xFFE0A100)
    LevelTheme.FOCUS -> Color(0xFF2E86AB)
}

/**
 * 每件物品自己的點綴色。
 * 刻意「不」跟地點顏色綁在一起,否則玩家只要比對顏色就能分類,遊戲就失去意義;
 * 同一個地點的四件物品會用到不同的顏色,色盤也在各地點之間混用。
 */
private val ItemAccents = listOf(
    Color(0xFFD64550), // 紅
    Color(0xFF2E86AB), // 藍
    Color(0xFFE08E0B), // 橘黃
    Color(0xFF3A9D6B), // 綠
    Color(0xFF7B5EA7), // 紫
)

fun ItemType.accent(): Color = ItemAccents[(ordinal * 3 + ordinal / 4) % ItemAccents.size]

/** 圖示。純裝飾時 [contentDescription] 留空,讓 TalkBack 略過;單獨出現、有功能的圖示(例如按鈕)要提供說明。 */
@Composable
fun GameIcon(
    @DrawableRes res: Int,
    tint: Color,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Icon(
        painter = painterResource(res),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size),
    )
}
