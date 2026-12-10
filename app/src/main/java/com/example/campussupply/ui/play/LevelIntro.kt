package com.example.campussupply.ui.play

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.game.LevelDef
import com.example.campussupply.ui.Cream
import com.example.campussupply.ui.Danger
import com.example.campussupply.ui.GameIcon
import com.example.campussupply.ui.Gold
import com.example.campussupply.ui.Ink
import com.example.campussupply.ui.color
import com.example.campussupply.ui.ruleLines
import com.example.campussupply.ui.story
import com.example.campussupply.ui.text
import com.example.campussupply.ui.title

/** 關卡開場:顯示關卡名稱、目標與這一關特別的規則,按下開始才開始掉東西。 */
@Composable
internal fun LevelIntroOverlay(def: LevelDef, onStart: () -> Unit, onBack: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .shadow(12.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(Cream)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.hud_level, def.number), fontSize = 15.sp, color = Ink.copy(alpha = 0.6f))
            Text(def.title(), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = def.color(), textAlign = TextAlign.Center)
            Text(def.story(), fontSize = 15.sp, color = Ink.copy(alpha = 0.8f), textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GameIcon(R.drawable.ic_ui_star, Gold, 22.dp)
                Text(
                    stringResource(R.string.goal_line, def.goal.text()),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                )
            }
            val rules = def.ruleLines()
            if (rules.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.intro_rules), fontSize = 13.sp, color = Ink.copy(alpha = 0.6f))
                    rules.forEach {
                        Text(it, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Danger, textAlign = TextAlign.Center)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = def.color()),
            ) {
                GameIcon(R.drawable.ic_ui_play, Color.White, 28.dp)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.intro_start), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(22.dp),
            ) { Text(stringResource(R.string.result_to_select), color = Ink) }
        }
    }
}
