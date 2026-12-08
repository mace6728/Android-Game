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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.game.Category
import com.example.campussupply.game.GameState

@Composable
fun GameOverScreen(
    state: GameState,
    topScores: List<Int>,
    onRetry: () -> Unit,
    onMenu: () -> Unit,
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
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier
                .size(88.dp)
                .shadow(8.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(lerp(Danger, Color.White, 0.2f), Danger))),
            contentAlignment = Alignment.Center,
        ) { GameIcon(R.drawable.ic_ui_package, Color.White, 52.dp) }
        Spacer(Modifier.height(12.dp))
        Text("今天的包裹沒送完…", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        Spacer(Modifier.height(8.dp))

        if (state.newRecord) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GameIcon(R.drawable.ic_ui_star, Gold, 26.dp)
                Text("新紀錄!", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Gold)
                GameIcon(R.drawable.ic_ui_star, Gold, 26.dp)
            }
        }
        Text("${state.score}", fontSize = 64.sp, fontWeight = FontWeight.ExtraBold, color = Category.LIBRARY.color())
        Text("分", fontSize = 16.sp, color = Ink.copy(alpha = 0.6f))
        Spacer(Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatRow("到達關卡", "第 ${state.level} 關")
                StatRow("成功分類", "${state.sorted} 件")
                StatRow("最高連擊", "${state.maxCombo}")
                StatRow("分錯 / 漏接", "${state.wrong} / ${state.missed}")
                StatRow("正確率", "${state.accuracy}%")
            }
        }
        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameIcon(R.drawable.ic_ui_trophy, Gold, 24.dp)
                    Text("本機排行榜", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                }
                topScores.forEachIndexed { i, s ->
                    val mine = s == state.score
                    Text(
                        "${i + 1}.  $s 分" + if (mine) "  ← 這局" else "",
                        fontSize = 15.sp,
                        fontWeight = if (mine) FontWeight.Bold else FontWeight.Normal,
                        color = Ink,
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onRetry,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            shape = RoundedCornerShape(30.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Category.CLUB.color()),
        ) {
            GameIcon(R.drawable.ic_ui_replay, Color.White, 28.dp)
            Spacer(Modifier.width(8.dp))
            Text("再玩一次", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onMenu,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(26.dp),
        ) {
            Text("回主選單", fontSize = 16.sp, color = Ink)
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 16.sp, color = Ink.copy(alpha = 0.7f))
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}
