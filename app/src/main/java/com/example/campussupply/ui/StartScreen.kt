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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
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
    onItemGuide: () -> Unit,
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
        // 無盡模式要等所有物品都解鎖(打到最後一關)才開放。
        val endlessOpen = progress.endlessUnlocked
        PixelButton(
            if (endlessOpen) PixelTone.Orange else PixelTone.Grey,
            onEndless,
            Modifier.fillMaxWidth().height(60.dp),
            enabled = endlessOpen,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GameIcon(if (endlessOpen) R.drawable.px_ui_fire else R.drawable.px_ui_lock, 32.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.start_endless),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (endlessOpen) Color.White else Ink.copy(alpha = 0.6f),
                )
            }
        }
        if (!endlessOpen) {
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.start_endless_locked, Levels.count),
                fontSize = 13.sp,
                color = Ink.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(12.dp))

        // 次要功能收進按鈕:玩法、排行榜用對話框,物品圖鑑與設定是獨立畫面。
        var dialog by rememberSaveable { mutableStateOf(StartDialog.None) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallMenuButton(R.drawable.px_ui_hint, stringResource(R.string.howto_title), Modifier.weight(1f)) {
                    dialog = StartDialog.HowTo
                }
                SmallMenuButton(R.drawable.px_ui_trophy, stringResource(R.string.start_leaderboard), Modifier.weight(1f)) {
                    dialog = StartDialog.Leaderboard
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallMenuButton(R.drawable.px_ui_package, stringResource(R.string.guide_title), Modifier.weight(1f), onItemGuide)
                SmallMenuButton(R.drawable.px_ui_settings, stringResource(R.string.start_settings), Modifier.weight(1f), onSettings)
            }
        }
        Spacer(Modifier.height(24.dp))

        when (dialog) {
            StartDialog.None -> Unit
            StartDialog.HowTo -> PixelDialog(onDismiss = { dialog = StartDialog.None }) {
                InfoCard(
                    title = stringResource(R.string.howto_title),
                    lines = listOf(
                        R.drawable.px_ui_package to stringResource(R.string.howto_sort),
                        R.drawable.px_ui_star to stringResource(R.string.howto_campaign, Levels.count),
                        R.drawable.px_ui_lock to stringResource(R.string.howto_unlock),
                        R.drawable.px_ui_heart to stringResource(R.string.howto_lives),
                        R.drawable.px_ui_fire to stringResource(R.string.howto_combo),
                        R.drawable.px_skill_freeze to stringResource(R.string.howto_skills),
                        R.drawable.px_item_bomb to stringResource(R.string.howto_special),
                    ),
                )
            }
            StartDialog.Leaderboard -> PixelDialog(onDismiss = { dialog = StartDialog.None }) {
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
            }
        }
    }
}

private enum class StartDialog { None, HowTo, Leaderboard }

@Composable
private fun SmallMenuButton(icon: Int, label: String, modifier: Modifier, onClick: () -> Unit) {
    PixelButton(PixelTone.Grey, onClick, modifier.heightIn(min = 56.dp)) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            GameIcon(icon, 32.dp)
            Text(label, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

/**
 * 蓋在畫面上的對話框:內容可以捲動,下方一顆「關閉」;按返回鍵或點外面也會關。
 *
 * Dialog 開在自己的視窗裡,會把 LocalContext / LocalConfiguration 換回 Activity 的(也就是系統語言),
 * 所以要把外面 [Localized] 給的語言再帶進去,不然遊戲設成中文、手機是英文時,對話框會變英文。
 */
@Composable
private fun PixelDialog(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides configuration) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .ninePatch(R.drawable.ui_panel_tan)
                    .padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { content() }
                Spacer(Modifier.height(12.dp))
                PixelButton(PixelTone.Grey, onDismiss, Modifier.width(160.dp).height(56.dp)) {
                    Text(stringResource(R.string.dialog_close), color = Ink, fontWeight = FontWeight.Bold)
                }
            }
        }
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
