package com.example.campussupply.ui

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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        Text("🏫", fontSize = 64.sp)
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
                Text(
                    c.emoji,
                    fontSize = 28.sp,
                    modifier = Modifier
                        .background(c.color(), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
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
            Text("開始遊戲", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = onToggleSound) {
            Text(if (soundOn) "🔊 音效:開" else "🔇 音效:關", color = Ink)
        }

        Spacer(Modifier.height(8.dp))
        InfoCard(
            title = "玩法",
            lines = listOf(
                "📦 物品從輸送帶落下,點下方的地點,把最靠近底線的那一件送到正確的地方。",
                "❌ 分錯或讓物品掉過底線,都會扣 1 條命(共 3 條)。",
                "🔥 連續分對會累積連擊,分數倍率最高 ×5。",
                "❄️🧹 每分對 6 件可獲得技能:凍結時間、清場。",
                "📢 第 2 關起,教室會突然異動——地點順序會洗牌,要看清楚再點!",
            ),
        )
        Spacer(Modifier.height(12.dp))
        InfoCard(
            title = "🏆 本機排行榜",
            lines = if (topScores.isEmpty()) listOf("還沒有紀錄,來當第一名吧!")
            else topScores.mapIndexed { i, s -> "${i + 1}.  $s 分" },
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun InfoCard(title: String, lines: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
            lines.forEach { Text(it, fontSize = 14.sp, color = Ink.copy(alpha = 0.85f)) }
        }
    }
}
