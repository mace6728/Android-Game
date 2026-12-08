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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.game.Category

@Composable
fun StartScreen(
    topScores: List<Int>,
    soundOn: Boolean,
    onStart: () -> Unit,
    onToggleSound: () -> Unit,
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
            "校園分類大作戰",
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
            textAlign = TextAlign.Center,
        )
        Text(
            "Campus Supply Line",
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
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            shape = RoundedCornerShape(30.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Category.LIBRARY.color()),
        ) {
            GameIcon(R.drawable.ic_ui_play, Color.White, 30.dp)
            Spacer(Modifier.width(6.dp))
            Text("開始遊戲", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = onToggleSound) {
            GameIcon(if (soundOn) R.drawable.ic_ui_volume_on else R.drawable.ic_ui_volume_off, Ink, 20.dp)
            Spacer(Modifier.width(6.dp))
            Text(if (soundOn) "音效:開" else "音效:關", color = Ink)
        }

        Spacer(Modifier.height(8.dp))
        InfoCard(
            title = "玩法",
            lines = listOf(
                R.drawable.ic_ui_package to "物品從輸送帶落下,點下方的地點,把最靠近底線的那一件送到正確的地方。",
                R.drawable.ic_ui_heart to "分錯或讓物品掉過底線,都會扣 1 條命(共 3 條)。",
                R.drawable.ic_ui_fire to "連續分對會累積連擊,分數倍率最高 ×5。",
                R.drawable.ic_skill_freeze to "每分對 6 件可獲得技能:凍結時間、清場。",
                R.drawable.ic_ui_campaign to "第 2 關起,教室會突然異動——地點順序會洗牌,要看清楚再點!",
            ),
        )
        Spacer(Modifier.height(12.dp))
        InfoCard(
            title = "本機排行榜",
            titleIcon = R.drawable.ic_ui_trophy,
            lines = if (topScores.isEmpty()) listOf(null to "還沒有紀錄,來當第一名吧!")
            else topScores.mapIndexed { i, s -> null to "${i + 1}.  $s 分" },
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
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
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
