package com.example.campussupply.ui.play

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.game.GameState
import com.example.campussupply.game.LevelDef
import com.example.campussupply.ui.Danger
import com.example.campussupply.ui.Ink
import com.example.campussupply.ui.color
import com.example.campussupply.ui.labelRes
import com.example.campussupply.ui.rememberReduceMotion
import com.example.campussupply.ui.text

/** 關卡模式 HUD:目標文字、進度條,以及改道規則的提醒(玩的過程中要一直看得到)。 */
@Composable
internal fun GoalBar(def: LevelDef, state: GameState) {
    val target = def.goal.target
    val progress = minOf(def.goal.progress(state), target)
    val description = stringResource(R.string.hud_goal_progress, def.goal.text(), progress, target)
    // 進度條滑到新的位置,不要一格一格跳。用彈簧而不是固定時長:「撐過 N 秒」的關卡每一幀都在更新目標值,
    // 彈簧換目標時不會重新起步,看起來仍然連續。系統關掉動畫時直接跳到位。
    val reduceMotion = rememberReduceMotion()
    val fraction by animateFloatAsState(
        targetValue = if (target == 0) 0f else progress.toFloat() / target,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "goalProgress",
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                description,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Ink,
            )
            if (def.redirects.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    def.redirects.forEach { (from, to) ->
                        Text(
                            stringResource(R.string.rule_redirect_short, stringResource(from.labelRes()), stringResource(to.labelRes())),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier
                                .background(Danger)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
        // 進度條只是把上面那行字畫成圖,對 TalkBack 隱藏避免重複朗讀。
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(Ink.copy(alpha = 0.12f))
                .clearAndSetSemantics { },
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(def.color()),
            )
        }
    }
}
