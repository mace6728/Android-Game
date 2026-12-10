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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.game.CampaignProgress
import com.example.campussupply.game.Category
import com.example.campussupply.game.Difficulty
import com.example.campussupply.game.Levels

@Composable
fun StartScreen(
    topScores: List<Int>,
    difficulty: Difficulty,
    progress: CampaignProgress,
    onCampaign: () -> Unit,
    onEndless: () -> Unit,
    onSettings: () -> Unit,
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
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier
                .size(96.dp)
                .shadow(8.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(lerp(Category.LIBRARY.color(), Color.White, 0.2f), Category.LIBRARY.color()))),
            contentAlignment = Alignment.Center,
        ) { GameIcon(R.drawable.ic_ui_school, Color.White, 56.dp) }
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.app_name),
            modifier = Modifier.semantics { heading() },
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.start_subtitle),
            fontSize = 14.sp,
            color = Ink.copy(alpha = 0.6f),
        )
        Spacer(Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Category.entries.forEach { c ->
                Box(
                    Modifier
                        .shadow(4.dp, RoundedCornerShape(14.dp))
                        .background(c.color(), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) { GameIcon(c.iconRes(), Color.White, 28.dp) }
            }
        }
        Spacer(Modifier.height(20.dp))

        Button(
            onClick = onCampaign,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            shape = RoundedCornerShape(30.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Category.LIBRARY.color()),
        ) {
            GameIcon(R.drawable.ic_ui_play, Color.White, 30.dp)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.start_campaign), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GameIcon(R.drawable.ic_ui_star, Gold, 18.dp)
            Text(
                stringResource(R.string.start_stars_total, progress.totalStars, progress.maxStars),
                fontSize = 13.sp,
                color = Ink.copy(alpha = 0.7f),
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onEndless,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(26.dp),
        ) {
            GameIcon(R.drawable.ic_ui_fire, Ink, 22.dp)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.start_endless), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
        }
        TextButton(onClick = onSettings) {
            GameIcon(R.drawable.ic_ui_settings, Ink, 20.dp)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.start_settings), color = Ink)
        }

        Spacer(Modifier.height(8.dp))
        InfoCard(
            title = stringResource(R.string.howto_title),
            lines = listOf(
                R.drawable.ic_ui_package to stringResource(R.string.howto_sort),
                R.drawable.ic_ui_star to stringResource(R.string.howto_campaign, Levels.count),
                R.drawable.ic_ui_heart to stringResource(R.string.howto_lives),
                R.drawable.ic_ui_fire to stringResource(R.string.howto_combo),
                R.drawable.ic_skill_freeze to stringResource(R.string.howto_skills),
                R.drawable.ic_item_bomb to stringResource(R.string.howto_special),
            ),
        )
        Spacer(Modifier.height(12.dp))
        InfoCard(
            title = stringResource(R.string.leaderboard_title, stringResource(difficulty.labelRes())),
            titleIcon = R.drawable.ic_ui_trophy,
            lines = if (topScores.isEmpty()) listOf(null to stringResource(R.string.leaderboard_empty))
            else topScores.mapIndexed { i, s -> null to stringResource(R.string.leaderboard_row, i + 1, s) },
        )
        Spacer(Modifier.height(24.dp))
    }
}

/** [lines] 的每一項是「(圖示或 null) to 文字」。 */
@Composable
private fun InfoCard(title: String, lines: List<Pair<Int?, String>>, titleIcon: Int? = null) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (titleIcon != null) GameIcon(titleIcon, Gold, 24.dp)
                Text(title, modifier = Modifier.semantics { heading() }, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
            }
            lines.forEach { (icon, text) ->
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (icon != null) GameIcon(icon, Category.LIBRARY.color(), 20.dp, Modifier.padding(top = 1.dp))
                    Text(text, fontSize = 14.sp, color = Ink.copy(alpha = 0.85f))
                }
            }
        }
    }
}
