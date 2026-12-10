package com.example.campussupply.ui.play

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.game.Category
import com.example.campussupply.game.GameState
import com.example.campussupply.game.LevelTheme
import com.example.campussupply.ui.Danger
import com.example.campussupply.ui.Dimens
import com.example.campussupply.ui.GameIcon
import com.example.campussupply.ui.Ink
import com.example.campussupply.ui.color
import com.example.campussupply.ui.labelRes

/** 上方的資訊列:分數與最高分、關卡與剩餘命數、暫停鈕,下面一行是連擊。 */
@Composable
internal fun Hud(state: GameState, bestScore: Int, onPause: () -> Unit) {
    val best = maxOf(bestScore, state.score)
    // 無盡模式顯示最高分;關卡模式的目標顯示在下方的進度條。
    val showBest = state.levelDef == null
    val scoreDescription = stringResource(R.string.a11y_score, state.score) +
        if (showBest) ", " + stringResource(R.string.hud_best, best) else ""
    val livesDescription = stringResource(R.string.a11y_lives, state.lives)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // 分數與最高分合成一句話朗讀。
            Column(Modifier.clearAndSetSemantics { contentDescription = scoreDescription }) {
                Text("${state.score}", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                if (showBest) {
                    Text(stringResource(R.string.hud_best, best), fontSize = 12.sp, color = Ink.copy(alpha = 0.6f))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val levelText = if (state.theme == LevelTheme.NORMAL) {
                    stringResource(R.string.hud_level, state.level)
                } else {
                    stringResource(R.string.hud_level_theme, state.level, stringResource(state.theme.labelRes()))
                }
                Text(
                    levelText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.theme == LevelTheme.NORMAL) Ink else state.theme.color(),
                )
                // 愛心只是圖,對 TalkBack 改成一句「剩下 N 條命」。
                Row(
                    Modifier.clearAndSetSemantics { contentDescription = livesDescription },
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    repeat(state.maxLives) { i ->
                        GameIcon(
                            R.drawable.ic_ui_heart,
                            tint = if (i < state.lives) Danger else Ink.copy(alpha = 0.18f),
                            size = 22.dp,
                        )
                    }
                }
            }
            Box(
                Modifier
                    .size(Dimens.TouchTarget)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(BorderStroke(2.dp, Ink.copy(alpha = 0.2f)), CircleShape)
                    .clickable(role = Role.Button, onClick = onPause),
                contentAlignment = Alignment.Center,
            ) { GameIcon(R.drawable.ic_ui_pause, Ink, 24.dp, contentDescription = stringResource(R.string.a11y_pause)) }
        }
        state.levelDef?.let { GoalBar(it, state) }
        // 連擊與倍率
        val comboColor = if (state.multiplier >= 3) Danger else Category.CAFETERIA.color()
        Row(
            Modifier.heightIn(min = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (state.combo >= 2) {
                GameIcon(R.drawable.ic_ui_fire, comboColor, 18.dp)
                Text(
                    stringResource(R.string.hud_combo, state.combo, state.multiplier),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = comboColor,
                )
            }
        }
    }
}
