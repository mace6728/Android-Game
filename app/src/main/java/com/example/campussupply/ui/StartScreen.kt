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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.data.GlobalBoard
import com.example.campussupply.game.CampaignProgress
import com.example.campussupply.game.Category
import com.example.campussupply.game.Difficulty
import com.example.campussupply.game.Levels

@Composable
fun StartScreen(
    topScores: List<Int>,
    difficulty: Difficulty,
    progress: CampaignProgress,
    globalBoard: GlobalBoard,
    onCampaign: () -> Unit,
    onEndless: () -> Unit,
    onSettings: () -> Unit,
    onRefreshGlobal: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))
        // 標題牌:校舍 + 遊戲名稱
        PixelCard(Modifier.fillMaxWidth(), res = R.drawable.ui_panel_tan) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                GameIcon(R.drawable.px_ui_school, 80.dp)
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.app_name),
                    modifier = Modifier.semantics { heading() },
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(R.string.start_subtitle),
                    fontSize = 14.sp,
                    color = Ink.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        // 四個地點
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Category.entries.forEach { c ->
                Box(
                    Modifier
                        .size(72.dp)
                        .ninePatch(c.tone().normal)
                        .padding(bottom = 6.dp),
                    contentAlignment = Alignment.Center,
                ) { GameIcon(c.iconRes(), 48.dp) }
            }
        }
        Spacer(Modifier.height(20.dp))

        PixelButton(PixelTone.Green, onCampaign, Modifier.fillMaxWidth().height(72.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GameIcon(R.drawable.px_ui_play, 32.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.start_campaign), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GameIcon(R.drawable.px_ui_star, 16.dp)
            Text(
                stringResource(R.string.start_stars_total, progress.totalStars, progress.maxStars),
                fontSize = 13.sp,
                color = Ink.copy(alpha = 0.7f),
            )
        }
        Spacer(Modifier.height(8.dp))
        PixelButton(PixelTone.Orange, onEndless, Modifier.fillMaxWidth().height(60.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GameIcon(R.drawable.px_ui_fire, 32.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.start_endless), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
        }
        Spacer(Modifier.height(10.dp))
        PixelButton(PixelTone.Grey, onSettings, Modifier.width(200.dp).height(56.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GameIcon(R.drawable.px_ui_settings, 32.dp)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.start_settings), color = Ink, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(16.dp))
        InfoCard(
            title = stringResource(R.string.howto_title),
            lines = listOf(
                R.drawable.px_ui_package to stringResource(R.string.howto_sort),
                R.drawable.px_ui_star to stringResource(R.string.howto_campaign, Levels.count),
                R.drawable.px_ui_heart to stringResource(R.string.howto_lives),
                R.drawable.px_ui_fire to stringResource(R.string.howto_combo),
                R.drawable.px_skill_freeze to stringResource(R.string.howto_skills),
                R.drawable.px_item_bomb to stringResource(R.string.howto_special),
            ),
        )
        Spacer(Modifier.height(12.dp))
        InfoCard(
            title = stringResource(R.string.leaderboard_title, stringResource(difficulty.labelRes())),
            titleIcon = R.drawable.px_ui_trophy,
            lines = if (topScores.isEmpty()) listOf(null to stringResource(R.string.leaderboard_empty))
            else topScores.mapIndexed { i, s -> null to stringResource(R.string.leaderboard_row, i + 1, s) },
        )
        if (globalBoard != GlobalBoard.Unavailable) {
            Spacer(Modifier.height(12.dp))
            GlobalBoardCard(globalBoard, difficulty, onRefreshGlobal)
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** [lines] 的每一項是「(圖示或 null) to 文字」。 */
@Composable
private fun InfoCard(title: String, lines: List<Pair<Int?, String>>, titleIcon: Int? = null) {
    PixelCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (titleIcon != null) GameIcon(titleIcon, 32.dp)
                Text(title, modifier = Modifier.semantics { heading() }, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
            }
            lines.forEach { (icon, text) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (icon != null) GameIcon(icon, 32.dp)
                    Text(text, fontSize = 14.sp, color = Ink.copy(alpha = 0.85f))
                }
            }
        }
    }
}

/** 無盡模式的全球排行榜(Firebase)。沒有設定 Firebase 時整張卡片不顯示。 */
@Composable
private fun GlobalBoardCard(board: GlobalBoard, difficulty: Difficulty, onRetry: () -> Unit) {
    PixelCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GameIcon(R.drawable.px_ui_trophy, 32.dp)
                Text(
                    stringResource(R.string.global_leaderboard_title, stringResource(difficulty.labelRes())),
                    modifier = Modifier.semantics { heading() },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                )
            }
            when (board) {
                GlobalBoard.Unavailable -> Unit
                GlobalBoard.Loading -> BoardLine(stringResource(R.string.global_leaderboard_loading))
                GlobalBoard.Error -> {
                    BoardLine(stringResource(R.string.global_leaderboard_error))
                    PixelButton(PixelTone.Grey, onRetry, Modifier.width(140.dp).height(48.dp)) {
                        Text(stringResource(R.string.global_leaderboard_retry), color = Ink, fontWeight = FontWeight.Bold)
                    }
                }
                is GlobalBoard.Ready ->
                    if (board.entries.isEmpty()) BoardLine(stringResource(R.string.leaderboard_empty))
                    else board.entries.forEachIndexed { i, e ->
                        val row = stringResource(R.string.global_leaderboard_row, i + 1, e.name, e.score)
                        BoardLine(
                            if (e.isMe) row + "  " + stringResource(R.string.global_leaderboard_me) else row,
                            highlight = e.isMe,
                        )
                    }
            }
        }
    }
}

@Composable
private fun BoardLine(text: String, highlight: Boolean = false) {
    Text(
        text,
        fontSize = 14.sp,
        fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
        color = if (highlight) Category.LIBRARY.color() else Ink.copy(alpha = 0.85f),
    )
}
