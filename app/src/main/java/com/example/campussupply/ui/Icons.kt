package com.example.campussupply.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.campussupply.R
import com.example.campussupply.game.Category
import com.example.campussupply.game.Difficulty
import com.example.campussupply.game.ItemType
import com.example.campussupply.game.LevelTheme
import com.example.campussupply.game.Skill

/*
 * 這個檔案是「遊戲規則」與「美術資源」之間唯一的對應表,game/ 套件因此不必依賴 Android。
 * 物品、地點、技能與小圖示都是自己用程式畫的 16x16 像素圖(res/drawable-nodpi/px_*.png,產生腳本在 docs/art/);
 * 按鈕與面板來自 Kenney「Pixel UI Pack」(CC0)。顯示元件在 PixelUi.kt。
 */

@DrawableRes
fun ItemType.iconRes(): Int = when (this) {
    ItemType.BOOK -> R.drawable.px_item_book
    ItemType.NOTES -> R.drawable.px_item_notes
    ItemType.PENCIL -> R.drawable.px_item_pencil
    ItemType.TEXTBOOK -> R.drawable.px_item_textbook
    ItemType.RULER -> R.drawable.px_item_ruler
    ItemType.ERASER -> R.drawable.px_item_eraser
    ItemType.CALCULATOR -> R.drawable.px_item_calculator
    ItemType.LIBRARY_CARD -> R.drawable.px_item_library_card
    ItemType.NOODLES -> R.drawable.px_item_noodles
    ItemType.RICE_BOWL -> R.drawable.px_item_rice_bowl
    ItemType.BURGER -> R.drawable.px_item_burger
    ItemType.APPLE -> R.drawable.px_item_apple
    ItemType.BUBBLE_TEA -> R.drawable.px_item_bubble_tea
    ItemType.BENTO -> R.drawable.px_item_bento
    ItemType.PIZZA -> R.drawable.px_item_pizza
    ItemType.DONUT -> R.drawable.px_item_donut
    ItemType.SOCCER -> R.drawable.px_item_soccer
    ItemType.MUSIC -> R.drawable.px_item_music
    ItemType.BASKETBALL -> R.drawable.px_item_basketball
    ItemType.PALETTE -> R.drawable.px_item_palette
    ItemType.BADMINTON -> R.drawable.px_item_badminton
    ItemType.VOLLEYBALL -> R.drawable.px_item_volleyball
    ItemType.BASEBALL_GLOVE -> R.drawable.px_item_baseball_glove
    ItemType.CHESS -> R.drawable.px_item_chess
    ItemType.BED -> R.drawable.px_item_bed
    ItemType.SHIRT -> R.drawable.px_item_shirt
    ItemType.LAUNDRY -> R.drawable.px_item_laundry
    ItemType.TOY -> R.drawable.px_item_toy
    ItemType.PILLOW -> R.drawable.px_item_pillow
    ItemType.ALARM_CLOCK -> R.drawable.px_item_alarm_clock
    ItemType.TOOTHBRUSH -> R.drawable.px_item_toothbrush
    ItemType.SLIPPERS -> R.drawable.px_item_slippers
    ItemType.BOMB -> R.drawable.px_item_bomb
}

@DrawableRes
fun Category.iconRes(): Int = when (this) {
    Category.LIBRARY -> R.drawable.px_cat_library
    Category.CAFETERIA -> R.drawable.px_cat_cafeteria
    Category.CLUB -> R.drawable.px_cat_club
    Category.DORM -> R.drawable.px_cat_dorm
}

/**
 * 地點按鈕的底色:圖書館藍、餐廳橘、社團藍綠、宿舍紅紫。用 Okabe-Ito 色盲友善色盤,
 * 色弱玩家也分得出四個地點;選關卡片也輪流用這四色。其他按鈕(再玩一次、下一關…)維持 Kenney 原色。
 */
internal fun Category.tone(): PixelTone = when (this) {
    Category.LIBRARY -> PixelTone.BinLibrary
    Category.CAFETERIA -> PixelTone.BinCafeteria
    Category.CLUB -> PixelTone.BinClub
    Category.DORM -> PixelTone.BinDorm
}

@DrawableRes
fun Skill.iconRes(): Int = when (this) {
    Skill.FREEZE -> R.drawable.px_skill_freeze
    Skill.CLEAR -> R.drawable.px_skill_clear
}

/* 顯示用的文字也放在 UI 層(strings.xml),game/ 只放規則,不碰語言。 */

@StringRes
fun ItemType.labelRes(): Int = when (this) {
    ItemType.BOOK -> R.string.item_book
    ItemType.NOTES -> R.string.item_notes
    ItemType.PENCIL -> R.string.item_pencil
    ItemType.TEXTBOOK -> R.string.item_textbook
    ItemType.RULER -> R.string.item_ruler
    ItemType.ERASER -> R.string.item_eraser
    ItemType.CALCULATOR -> R.string.item_calculator
    ItemType.LIBRARY_CARD -> R.string.item_library_card
    ItemType.NOODLES -> R.string.item_noodles
    ItemType.RICE_BOWL -> R.string.item_rice_bowl
    ItemType.BURGER -> R.string.item_burger
    ItemType.APPLE -> R.string.item_apple
    ItemType.BUBBLE_TEA -> R.string.item_bubble_tea
    ItemType.BENTO -> R.string.item_bento
    ItemType.PIZZA -> R.string.item_pizza
    ItemType.DONUT -> R.string.item_donut
    ItemType.SOCCER -> R.string.item_soccer
    ItemType.MUSIC -> R.string.item_music
    ItemType.BASKETBALL -> R.string.item_basketball
    ItemType.PALETTE -> R.string.item_palette
    ItemType.BADMINTON -> R.string.item_badminton
    ItemType.VOLLEYBALL -> R.string.item_volleyball
    ItemType.BASEBALL_GLOVE -> R.string.item_baseball_glove
    ItemType.CHESS -> R.string.item_chess
    ItemType.BED -> R.string.item_bed
    ItemType.SHIRT -> R.string.item_shirt
    ItemType.LAUNDRY -> R.string.item_laundry
    ItemType.TOY -> R.string.item_toy
    ItemType.PILLOW -> R.string.item_pillow
    ItemType.ALARM_CLOCK -> R.string.item_alarm_clock
    ItemType.TOOTHBRUSH -> R.string.item_toothbrush
    ItemType.SLIPPERS -> R.string.item_slippers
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
    LevelTheme.NORMAL -> R.drawable.px_ui_package
    LevelTheme.RUSH -> R.drawable.px_ui_speed
    LevelTheme.BOMBS -> R.drawable.px_item_bomb
    LevelTheme.GOLD -> R.drawable.px_ui_star
    LevelTheme.FOCUS -> R.drawable.px_ui_shipping
}

/** 主題的代表色:橫幅底色,也用來把輸送帶微微染色,讓玩家一眼看出這關不一樣。 */
fun LevelTheme.color(): Color = when (this) {
    LevelTheme.NORMAL -> Color(0xFF3D7EDD)
    LevelTheme.RUSH -> Color(0xFFF29A2E)
    LevelTheme.BOMBS -> Color(0xFFD64550)
    LevelTheme.GOLD -> Color(0xFFE0A100)
    LevelTheme.FOCUS -> Color(0xFF2E86AB)
}

/** 主題橫幅的底色(Kenney 按鈕色)。 */
internal fun LevelTheme.tone(): PixelTone = when (this) {
    LevelTheme.NORMAL -> PixelTone.Blue
    LevelTheme.RUSH -> PixelTone.Orange
    LevelTheme.BOMBS -> PixelTone.Slate
    LevelTheme.GOLD -> PixelTone.Yellow
    LevelTheme.FOCUS -> PixelTone.Green
}
