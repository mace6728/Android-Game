package com.example.campussupply.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.campussupply.R
import com.example.campussupply.game.Category
import com.example.campussupply.game.Difficulty
import com.example.campussupply.game.ItemType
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
    ItemType.NOODLES -> R.drawable.px_item_noodles
    ItemType.RICE_BOWL -> R.drawable.px_item_rice_bowl
    ItemType.BURGER -> R.drawable.px_item_burger
    ItemType.APPLE -> R.drawable.px_item_apple
    ItemType.SOCCER -> R.drawable.px_item_soccer
    ItemType.MUSIC -> R.drawable.px_item_music
    ItemType.BASKETBALL -> R.drawable.px_item_basketball
    ItemType.PALETTE -> R.drawable.px_item_palette
    ItemType.BED -> R.drawable.px_item_bed
    ItemType.SHIRT -> R.drawable.px_item_shirt
    ItemType.LAUNDRY -> R.drawable.px_item_laundry
    ItemType.TOY -> R.drawable.px_item_toy
}

@DrawableRes
fun Category.iconRes(): Int = when (this) {
    Category.LIBRARY -> R.drawable.px_cat_library
    Category.CAFETERIA -> R.drawable.px_cat_cafeteria
    Category.CLUB -> R.drawable.px_cat_club
    Category.DORM -> R.drawable.px_cat_dorm
}

/** 地點按鈕的底色:圖書館藍、餐廳橘、社團綠、宿舍石板灰(Kenney 沒有紫色,用偏紫的灰)。 */
internal fun Category.tone(): PixelTone = when (this) {
    Category.LIBRARY -> PixelTone.Blue
    Category.CAFETERIA -> PixelTone.Orange
    Category.CLUB -> PixelTone.Green
    Category.DORM -> PixelTone.Slate
}

@DrawableRes
fun Skill.iconRes(): Int = when (this) {
    Skill.FREEZE -> R.drawable.px_skill_freeze
    Skill.CLEAR -> R.drawable.px_skill_clear
}

/* 顯示用的文字也放在 UI 層(strings.xml),game/ 只放規則,不碰語言。 */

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
