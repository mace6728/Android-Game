package com.example.campussupply.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.game.CampaignProgress
import com.example.campussupply.game.Category
import com.example.campussupply.game.Goal
import com.example.campussupply.game.LevelDef
import com.example.campussupply.game.Levels

/* ---- 關卡文字:標題與說明放在 strings.xml 的陣列,規則文字依關卡設定組出來 ---- */

@Composable
internal fun LevelDef.title(): String = stringArrayResource(R.array.level_titles)[number - 1]

@Composable
internal fun LevelDef.story(): String = stringArrayResource(R.array.level_stories)[number - 1]

@Composable
internal fun Goal.text(): String = when (this) {
    is Goal.Sort -> stringResource(R.string.goal_sort, count)
    is Goal.Survive -> stringResource(R.string.goal_survive, seconds)
    is Goal.Combo -> stringResource(R.string.goal_combo, streak)
    is Goal.Score -> stringResource(R.string.goal_score, points)
}

/** 這一關和一般玩法不同的地方,一條一條列出來。 */
@Composable
internal fun LevelDef.ruleLines(): List<String> = buildList {
    if (lives == 1) add(stringResource(R.string.rule_lives_one))
    redirects.forEach { (from, to) ->
        add(stringResource(R.string.rule_redirect, stringResource(from.labelRes()), stringResource(to.labelRes())))
    }
    if (shuffleEvery > 0) add(stringResource(R.string.rule_shuffle, shuffleEvery))
    if (fog) add(stringResource(R.string.rule_fog))
}

/** 關卡的代表色,輪流用四個地點的顏色,選關畫面才不會一整片同色。 */
internal fun LevelDef.color(): Color = Category.entries[(number - 1) % Category.entries.size].color()

/** 三顆星,拿到的是金色,沒拿到的是淡灰。 */
@Composable
internal fun StarRow(earned: Int, size: androidx.compose.ui.unit.Dp = 20.dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(3) { i ->
            GameIcon(R.drawable.ic_ui_star, if (i < earned) Gold else Ink.copy(alpha = 0.16f), size)
        }
    }
}

@Composable
fun LevelSelectScreen(
    progress: CampaignProgress,
    onPick: (Int) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .size(44.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { GameIcon(R.drawable.ic_ui_back, Ink, 24.dp) }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.select_title), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text(
                    stringResource(R.string.start_stars_total, progress.totalStars, progress.maxStars),
                    fontSize = 13.sp,
                    color = Ink.copy(alpha = 0.6f),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(Levels.all, key = { it.number }) { def ->
                LevelCard(def, progress.starsOf(def.number), progress.isUnlocked(def.number)) { onPick(def.number) }
            }
        }
    }
}

@Composable
private fun LevelCard(def: LevelDef, stars: Int, unlocked: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val color = def.color()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .shadow(if (unlocked) 6.dp else 1.dp, shape)
            .clip(shape)
            .background(
                if (unlocked) Brush.verticalGradient(listOf(lerp(color, Color.White, 0.2f), color))
                else Brush.verticalGradient(listOf(Color(0xFFD9D9E0), Color(0xFFC9C9D2))),
            )
            .then(if (stars == 3) Modifier.border(BorderStroke(3.dp, Gold), shape) else Modifier)
            .clickable(enabled = unlocked, onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${def.number}", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            if (!unlocked) GameIcon(R.drawable.ic_ui_lock, Color.White.copy(alpha = 0.9f), 26.dp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                if (unlocked) def.title() else stringResource(R.string.select_locked),
                fontSize = if (unlocked) 16.sp else 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                textAlign = TextAlign.Start,
            )
            if (unlocked) StarRowOnColor(stars)
        }
    }
}

/** 彩色卡片上的星星:放在白色底的小膠囊裡,橘色、綠色等任何卡片顏色上金星都看得清楚。 */
@Composable
private fun StarRowOnColor(earned: Int) {
    Row(
        modifier = Modifier
            .background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        repeat(3) { i ->
            GameIcon(R.drawable.ic_ui_star, if (i < earned) Gold else Ink.copy(alpha = 0.16f), 20.dp)
        }
    }
}
