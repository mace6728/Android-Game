package com.example.campussupply.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.campussupply.game.Category

val Cream = Color(0xFFFFF8E7)
val Ink = Color(0xFF2B2B3A)
val BeltGray = Color(0xFF4A4E5A)
val BeltStripe = Color(0xFF5E6370)
val Danger = Color(0xFFE5484D)
val Success = Color(0xFF30A46C)
val Ice = Color(0xFF7CC8F2)
val Gold = Color(0xFFF5B301)

fun Category.color(): Color = when (this) {
    Category.LIBRARY -> Color(0xFF3F7CE0)
    Category.CAFETERIA -> Color(0xFFF29A2E)
    Category.CLUB -> Color(0xFF3DB36B)
    Category.DORM -> Color(0xFF8E5BD6)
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
