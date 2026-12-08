package com.example.campussupply.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.game.Category
import com.example.campussupply.game.GameEngine
import com.example.campussupply.game.GameEvent
import com.example.campussupply.game.GameState
import com.example.campussupply.game.Phase
import com.example.campussupply.game.Skill
import com.example.campussupply.game.SortResult
import kotlinx.coroutines.flow.SharedFlow
import kotlin.math.roundToInt

private val ItemSize = 60.dp

@Composable
fun PlayScreen(
    state: GameState,
    events: SharedFlow<GameEvent>,
    bestScore: Int,
    onSort: (Int) -> Unit,
    onSkill: (Skill) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onMenu: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(events) {
        events.collect { e ->
            if (e == GameEvent.Wrong || e == GameEvent.Missed) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Cream)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Hud(state, bestScore, onPause)
            Belt(state, Modifier.weight(1f))
            SkillBar(state, onSkill)
            BinRow(state, onSort)
        }
        if (state.phase == Phase.Paused) PauseOverlay(onResume, onMenu)
    }
}

@Composable
private fun Hud(state: GameState, bestScore: Int, onPause: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("${state.score}", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text("最高 ${maxOf(bestScore, state.score)}", fontSize = 12.sp, color = Ink.copy(alpha = 0.6f))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("第 ${state.level} 關", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    "❤️".repeat(state.lives) + "🖤".repeat((GameEngine.START_LIVES - state.lives).coerceAtLeast(0)),
                    fontSize = 20.sp,
                )
            }
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(BorderStroke(2.dp, Ink.copy(alpha = 0.2f)), CircleShape)
                    .clickable(onClick = onPause),
                contentAlignment = Alignment.Center,
            ) { Text("⏸", fontSize = 20.sp) }
        }
        // 連擊與倍率
        val comboText = if (state.combo >= 2) "🔥 連擊 ${state.combo}  ×${state.multiplier}" else " "
        Text(
            comboText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (state.multiplier >= 3) Danger else Category.CAFETERIA.color(),
            modifier = Modifier.height(20.dp),
        )
    }
}

@Composable
private fun Belt(state: GameState, modifier: Modifier) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFFDDE3EC)),
        contentAlignment = Alignment.TopCenter,
    ) {
        val density = LocalDensity.current
        val heightPx = with(density) { maxHeight.toPx() }
        val widthPx = with(density) { maxWidth.toPx() }
        val itemPx = with(density) { ItemSize.toPx() }
        val beltW = widthPx * 0.62f
        val beltLeft = (widthPx - beltW) / 2f
        val front = state.items.maxByOrNull { it.y }

        Canvas(Modifier.fillMaxSize()) {
            // 輸送帶
            drawRoundRect(
                color = BeltGray,
                topLeft = Offset(beltLeft, 0f),
                size = Size(beltW, size.height),
                cornerRadius = CornerRadius(12f, 12f),
            )
            // 會移動的條紋,讓畫面有輸送帶往下動的感覺。
            val spacing = 56f
            val shift = (state.beltOffset * size.height) % spacing
            var y = -spacing + shift
            while (y < size.height) {
                drawRect(BeltStripe, Offset(beltLeft, y), Size(beltW, 10f))
                y += spacing
            }
            // 分類線
            drawLine(
                color = Danger,
                start = Offset(beltLeft - 12f, size.height - 4f),
                end = Offset(beltLeft + beltW + 12f, size.height - 4f),
                strokeWidth = 8f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 14f)),
            )
            // 結果閃光
            val flashAlpha = (state.resultFlash / GameEngine.RESULT_FLASH_SECONDS).coerceIn(0f, 1f) * 0.35f
            when (state.lastResult) {
                SortResult.Correct -> drawRect(Success.copy(alpha = flashAlpha))
                SortResult.Wrong, SortResult.Missed -> drawRect(Danger.copy(alpha = flashAlpha))
                SortResult.None -> Unit
            }
            if (state.isFrozen) drawRect(Ice.copy(alpha = 0.35f))
        }

        state.items.forEach { item ->
            val isFront = item.id == front?.id
            val left = beltLeft + (beltW - itemPx) * item.x.let { (it - 0.35f) / 0.3f }
            val top = item.y * (heightPx - itemPx)
            Box(
                modifier = Modifier
                    .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                    .size(ItemSize)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (isFront) 1f else 0.85f))
                    .then(if (isFront) Modifier.border(3.dp, Gold, CircleShape) else Modifier),
                contentAlignment = Alignment.Center,
            ) { Text(item.type.emoji, fontSize = 32.sp) }
        }

        // 提示橫幅
        val banner = when {
            state.shuffleWarning -> "⚠️ 教室即將異動!" to Gold
            state.shuffledBanner > 0f -> "📢 教室已異動,看清楚再點!" to Danger
            state.isFrozen -> "❄️ 時間凍結 %.1f 秒".format(state.freezeLeft) to Ice
            else -> null
        }
        if (banner != null) {
            Text(
                banner.first,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(banner.second)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
            )
        }
    }
}

@Composable
private fun SkillBar(state: GameState, onSkill: (Skill) -> Unit) {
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
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(22.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Ink,
            disabledContainerColor = Ink.copy(alpha = 0.25f),
            disabledContentColor = Color.White.copy(alpha = 0.7f),
        ),
    ) {
        Text("${skill.emoji} ${skill.label} ×$charges", fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BinRow(state: GameState, onSort: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(96.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.bins.forEachIndexed { index, category ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(category.color())
                    .clickable { onSort(index) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(category.emoji, fontSize = 34.sp)
                Text(category.label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun PauseOverlay(onResume: () -> Unit, onMenu: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("⏸ 暫停中", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onResume,
                modifier = Modifier
                    .width(220.dp)
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Category.CLUB.color()),
            ) { Text("繼續", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onMenu,
                modifier = Modifier
                    .width(220.dp)
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
            ) { Text("回主選單", color = Color.White) }
        }
    }
}
