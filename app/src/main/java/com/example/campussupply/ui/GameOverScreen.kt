package com.example.campussupply.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.game.Category
import com.example.campussupply.game.Difficulty
import com.example.campussupply.game.GameState
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun GameOverScreen(
    state: GameState,
    reduceMotion: Boolean = false,
    topScores: List<Int>,
    difficulty: Difficulty,
    onRetry: () -> Unit,
    onMenu: () -> Unit,
) {
    // 逐項出現:分數從 0 跑上去 → 破紀錄的話「新紀錄!」蹦出來 → 數據與排行榜 → 按鈕。
    val shownScore = remember { Animatable(if (reduceMotion) state.score.toFloat() else 0f) }
    var step by remember { mutableIntStateOf(if (reduceMotion) STEP_ALL else 0) }
    LaunchedEffect(Unit) {
        if (reduceMotion) return@LaunchedEffect
        delay(FIRST_DELAY_MS)
        // 分數越高跑越久,但最多一秒,不讓玩家等。
        val countMs = (300 + state.score).coerceAtMost(COUNT_MAX_MS)
        shownScore.animateTo(state.score.toFloat(), tween(countMs, easing = FastOutSlowInEasing))
        step = STEP_RECORD
        delay(if (state.newRecord) RECORD_GAP_MS else 0L)
        step = STEP_STATS
        delay(STATS_GAP_MS)
        step = STEP_ALL
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(16.dp))
        GameIcon(R.drawable.px_ui_heart_broken, 80.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.over_title),
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))

        if (state.newRecord) {
            val pop by animateFloatAsState(
                targetValue = if (step >= STEP_RECORD) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium),
                label = "record",
            )
            Row(
                modifier = Modifier.graphicsLayer {
                    scaleX = pop
                    scaleY = pop
                    alpha = pop.coerceIn(0f, 1f)
                },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GameIcon(R.drawable.px_ui_star, 32.dp)
                Text(stringResource(R.string.over_new_record), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Gold)
                GameIcon(R.drawable.px_ui_star, 32.dp)
            }
        }
        Text(
            "${shownScore.value.roundToInt()}",
            // TalkBack 直接唸最終分數,不唸跑動中的數字。
            modifier = Modifier.clearAndSetSemantics { contentDescription = "${state.score}" },
            fontSize = 64.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Category.LIBRARY.color(),
        )
        Text(stringResource(R.string.over_points_unit), fontSize = 16.sp, color = Ink.copy(alpha = 0.6f))
        Spacer(Modifier.height(16.dp))

        Reveal(step >= STEP_STATS, Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
        PixelCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatRow(stringResource(R.string.over_stat_level), stringResource(R.string.hud_level, state.level))
                StatRow(stringResource(R.string.over_stat_sorted), stringResource(R.string.over_sorted_value, state.sorted))
                StatRow(stringResource(R.string.over_stat_combo), "${state.maxCombo}")
                StatRow(stringResource(R.string.over_stat_errors), "${state.wrong} / ${state.missed}")
                StatRow(stringResource(R.string.over_stat_accuracy), "${state.accuracy}%")
            }
        }
        Spacer(Modifier.height(12.dp))

        PixelCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameIcon(R.drawable.px_ui_trophy, 32.dp)
                    Text(stringResource(R.string.leaderboard_title, stringResource(difficulty.labelRes())), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                }
                topScores.forEachIndexed { i, s ->
                    val mine = s == state.score
                    Text(
                        stringResource(R.string.leaderboard_row, i + 1, s) + if (mine) "  " + stringResource(R.string.over_this_run) else "",
                        fontSize = 15.sp,
                        fontWeight = if (mine) FontWeight.Bold else FontWeight.Normal,
                        color = Ink,
                    )
                }
            }
        }
        }
        }
        Spacer(Modifier.height(24.dp))

        Reveal(step >= STEP_ALL, Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
        PixelButton(PixelTone.Green, onRetry, Modifier.fillMaxWidth().height(72.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GameIcon(R.drawable.px_ui_replay, 32.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.over_retry), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
        }
        Spacer(Modifier.height(10.dp))
        PixelButton(PixelTone.Grey, onMenu, Modifier.fillMaxWidth().height(60.dp)) {
            Text(stringResource(R.string.to_menu), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
        }
        }
        }
    }
}

private const val STEP_RECORD = 1
private const val STEP_STATS = 2
private const val STEP_ALL = 3
private const val FIRST_DELAY_MS = 300L
private const val COUNT_MAX_MS = 1_000
private const val RECORD_GAP_MS = 350L
private const val STATS_GAP_MS = 240L

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 16.sp, color = Ink.copy(alpha = 0.7f))
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}
