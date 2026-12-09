package com.example.campussupply.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.game.GameState
import com.example.campussupply.game.Levels
import com.example.campussupply.game.Phase

/** 關卡模式的結果畫面:過關(星星、下一關)或失敗(再試一次)。 */
@Composable
fun LevelResultScreen(
    state: GameState,
    onNext: () -> Unit,
    onRetry: () -> Unit,
    onSelect: () -> Unit,
) {
    val def = state.levelDef ?: return
    val won = state.phase == Phase.Won
    val isLast = def.number >= Levels.count
    val accent = if (won) Success else Danger

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier
                .size(88.dp)
                .shadow(8.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(lerp(accent, Color.White, 0.2f), accent))),
            contentAlignment = Alignment.Center,
        ) { GameIcon(if (won) R.drawable.ic_ui_trophy else R.drawable.ic_ui_package, Color.White, 52.dp) }
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.hud_level, def.number) + " · " + def.title(),
            fontSize = 16.sp,
            color = Ink.copy(alpha = 0.7f),
        )
        Text(
            stringResource(if (won) R.string.result_clear_title else R.string.result_fail_title),
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
        )
        Spacer(Modifier.height(8.dp))
        if (won) {
            StarRow(state.stars, size = 44.dp)
            if (isLast) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.result_all_clear),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Gold,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            // 失敗時再提醒一次這一關的目標,方便下一次調整打法。
            Text(
                stringResource(R.string.goal_label) + ":" + def.goal.text(),
                fontSize = 16.sp,
                color = Ink.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ResultRow(stringResource(R.string.result_stat_score), "${state.score}")
                ResultRow(stringResource(R.string.over_stat_sorted), stringResource(R.string.over_sorted_value, state.sorted))
                ResultRow(stringResource(R.string.over_stat_combo), "${state.maxCombo}")
                ResultRow(stringResource(R.string.over_stat_errors), "${state.wrong} / ${state.missed}")
                ResultRow(stringResource(R.string.over_stat_accuracy), "${state.accuracy}%")
            }
        }
        Spacer(Modifier.height(24.dp))

        if (won && !isLast) {
            Button(
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Success),
            ) {
                GameIcon(R.drawable.ic_ui_play, Color.White, 28.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.result_next), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
            ) { Text(stringResource(R.string.result_retry), fontSize = 16.sp, color = Ink) }
        } else {
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (won) Success else def.color()),
            ) {
                GameIcon(R.drawable.ic_ui_replay, Color.White, 28.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.result_retry), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onSelect,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(26.dp),
        ) { Text(stringResource(R.string.result_to_select), fontSize = 16.sp, color = Ink) }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ResultRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 16.sp, color = Ink.copy(alpha = 0.7f))
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}
