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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import com.example.campussupply.game.LevelDef
import com.example.campussupply.ui.Danger
import com.example.campussupply.ui.GameIcon
import com.example.campussupply.ui.Ink
import com.example.campussupply.ui.PixelButton
import com.example.campussupply.ui.PixelCard
import com.example.campussupply.ui.PixelTone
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
        PixelCard(Modifier.padding(24.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.hud_level, def.number), fontSize = 15.sp, color = Ink.copy(alpha = 0.6f))
                Text(
                    def.title(),
                    modifier = Modifier.semantics { heading() },
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    textAlign = TextAlign.Center,
                )
                Text(def.story(), fontSize = 15.sp, color = Ink.copy(alpha = 0.8f), textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GameIcon(R.drawable.px_ui_star, 32.dp)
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
                PixelButton(PixelTone.Green, onStart, Modifier.fillMaxWidth().heightIn(min = 68.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GameIcon(R.drawable.px_ui_play, 32.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.intro_start), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }
                }
                PixelButton(PixelTone.Grey, onBack, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.result_to_select), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                }
            }
        }
    }
}
