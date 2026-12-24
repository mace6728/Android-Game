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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import com.example.campussupply.game.ItemUnlocks
import com.example.campussupply.game.Levels
import com.example.campussupply.game.Phase
import kotlinx.coroutines.delay

/** 關卡模式的結果畫面:過關(星星、下一關)或失敗(再試一次)。 */
@Composable
fun LevelResultScreen(
    state: GameState,
    reduceMotion: Boolean = false,
    /** 每一顆拿到的星星出現時呼叫(參數是第幾顆,從 0 起算),用來播音效。 */
    onStar: (Int) -> Unit = {},
    onNext: () -> Unit,
    onRetry: () -> Unit,
    onSelect: () -> Unit,
) {
    val def = state.levelDef ?: return
    val won = state.phase == Phase.Won
    val isLast = def.number >= Levels.count
    val accent = if (won) Success else Danger

    // 逐項出現:標題 → 星星一顆顆蹦出來 → 數據 → 按鈕。關閉動畫時一開始就全部顯示。
    var step by remember { mutableIntStateOf(if (reduceMotion) STEP_ALL else 0) }
    val playStar by rememberUpdatedState(onStar)
    LaunchedEffect(Unit) {
        if (reduceMotion) return@LaunchedEffect
        delay(FIRST_DELAY_MS)
        if (won) {
            for (i in 1..3) {
                step = i
                if (i <= state.stars) playStar(i - 1)
                delay(STAR_GAP_MS)
            }
        }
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
        Spacer(Modifier.height(24.dp))
        GameIcon(if (won) R.drawable.px_ui_trophy else R.drawable.px_ui_heart_broken, 80.dp)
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
            RevealStars(earned = state.stars, shownCount = step.coerceAtMost(3), size = 44.dp)
            if (isLast) {
                Spacer(Modifier.height(8.dp))
                Reveal(step >= STEP_STATS) {
                Text(
                    stringResource(R.string.result_all_clear),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Gold,
                    textAlign = TextAlign.Center,
                )
                }
            }
        } else {
            // 失敗時再提醒一次這一關的目標,方便下一次調整打法。
            Text(
                stringResource(R.string.goal_line, def.goal.text()),
                fontSize = 16.sp,
                color = Ink.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(16.dp))

        Reveal(step >= STEP_STATS, Modifier.fillMaxWidth()) {
        PixelCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ResultRow(stringResource(R.string.result_stat_score), "${state.score}")
                ResultRow(stringResource(R.string.over_stat_sorted), stringResource(R.string.over_sorted_value, state.sorted))
                ResultRow(stringResource(R.string.over_stat_combo), "${state.maxCombo}")
                ResultRow(stringResource(R.string.over_stat_errors), "${state.wrong} / ${state.missed}")
                ResultRow(stringResource(R.string.over_stat_accuracy), "${state.accuracy}%")
            }
        }
        }

        // 過關時預告下一關會出現的新物品;打到最後一關代表物品全解鎖,同時告訴玩家無盡模式開放了。
        val newItems = if (won && !isLast) ItemUnlocks.newAt(def.number + 1) else emptyList()
        if (newItems.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Reveal(step >= STEP_STATS, Modifier.fillMaxWidth()) {
                PixelCard(Modifier.fillMaxWidth(), res = R.drawable.ui_panel_tan) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(stringResource(R.string.result_new_items), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            newItems.forEach { item ->
                                GameIcon(item.iconRes(), 48.dp, contentDescription = stringResource(item.labelRes()))
                            }
                        }
                        if (def.number + 1 == Levels.count) {
                            Text(
                                stringResource(R.string.result_endless_unlocked),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Gold,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))

        Reveal(step >= STEP_ALL, Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
        if (won && !isLast) {
            PixelButton(PixelTone.Green, onNext, Modifier.fillMaxWidth().height(72.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GameIcon(R.drawable.px_ui_play, 32.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.result_next), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
            }
            Spacer(Modifier.height(10.dp))
            PixelButton(PixelTone.Orange, onRetry, Modifier.fillMaxWidth().height(60.dp)) {
                Text(stringResource(R.string.result_retry), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        } else {
            PixelButton(if (won) PixelTone.Green else PixelTone.Orange, onRetry, Modifier.fillMaxWidth().height(72.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GameIcon(R.drawable.px_ui_replay, 32.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.result_retry), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        PixelButton(PixelTone.Grey, onSelect, Modifier.fillMaxWidth().height(60.dp)) {
            Text(stringResource(R.string.result_to_select), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
        }
        }
        }
        Spacer(Modifier.height(16.dp))
    }
}

private const val STEP_STATS = 4
private const val STEP_ALL = 5
private const val FIRST_DELAY_MS = 350L
private const val STAR_GAP_MS = 280L
private const val STATS_GAP_MS = 260L

@Composable
private fun ResultRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 16.sp, color = Ink.copy(alpha = 0.7f))
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}
