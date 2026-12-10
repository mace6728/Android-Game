package com.example.campussupply.ui.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.game.GameState
import com.example.campussupply.game.Skill
import com.example.campussupply.ui.Dimens
import com.example.campussupply.ui.GameIcon
import com.example.campussupply.ui.Ink
import com.example.campussupply.ui.iconRes
import com.example.campussupply.ui.labelRes

/** 兩顆技能按鈕(凍結、清場)。 */
@Composable
internal fun SkillBar(state: GameState, onSkill: (Skill) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SkillButton(
            skill = Skill.FREEZE,
            charges = state.freezeCharges,
            enabled = state.freezeCharges > 0 && !state.isFrozen,
            onClick = { onSkill(Skill.FREEZE) },
            modifier = Modifier.weight(1f),
        )
        SkillButton(
            skill = Skill.CLEAR,
            charges = state.clearCharges,
            enabled = state.clearCharges > 0 && state.items.isNotEmpty(),
            onClick = { onSkill(Skill.CLEAR) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SkillButton(
    skill: Skill,
    charges: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        // 用 heightIn 而不是固定高度:系統字體放大時按鈕會跟著變高,文字才不會被截掉。
        modifier = modifier.heightIn(min = Dimens.TouchTarget),
        shape = RoundedCornerShape(22.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Ink,
            disabledContainerColor = Ink.copy(alpha = 0.25f),
            disabledContentColor = Color.White.copy(alpha = 0.7f),
        ),
    ) {
        GameIcon(skill.iconRes(), LocalContentColor.current, 20.dp)
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.skill_button, stringResource(skill.labelRes()), charges), fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}
