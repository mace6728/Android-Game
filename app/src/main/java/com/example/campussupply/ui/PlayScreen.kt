package com.example.campussupply.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.game.BeltItem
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
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(GameEngine.START_LIVES) { i ->
                        GameIcon(
                            R.drawable.ic_ui_heart,
                            tint = if (i < state.lives) Danger else Ink.copy(alpha = 0.18f),
                            size = 22.dp,
                        )
                    }
                }
            }
            Box(
                Modifier
                    .size(44.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(BorderStroke(2.dp, Ink.copy(alpha = 0.2f)), CircleShape)
                    .clickable(onClick = onPause),
                contentAlignment = Alignment.Center,
            ) { GameIcon(R.drawable.ic_ui_pause, Ink, 24.dp) }
        }
        // 連擊與倍率
        val comboColor = if (state.multiplier >= 3) Danger else Category.CAFETERIA.color()
        Row(
            Modifier.height(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (state.combo >= 2) {
                GameIcon(R.drawable.ic_ui_fire, comboColor, 18.dp)
                Text(
                    "連擊 ${state.combo}  ×${state.multiplier}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = comboColor,
                )
            }
        }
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
            ItemCard(
                item = item,
                isFront = isFront,
                // 容器是 TopCenter 對齊(給提示橫幅用),物品要明確靠左上再用 offset 定位,否則會多偏移半個寬度。
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(left.roundToInt(), top.roundToInt()) },
            )
        }

        // 提示橫幅
        val banner = when {
            state.shuffleWarning -> Banner(R.drawable.ic_ui_warning, "教室即將異動!", Gold)
            state.shuffledBanner > 0f -> Banner(R.drawable.ic_ui_campaign, "教室已異動,看清楚再點!", Danger)
            state.isFrozen -> Banner(R.drawable.ic_skill_freeze, "時間凍結 %.1f 秒".format(state.freezeLeft), Ice)
            else -> null
        }
        if (banner != null) {
            Row(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .shadow(4.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(banner.color)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GameIcon(banner.icon, Color.White, 20.dp)
                Text(banner.text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

private data class Banner(val icon: Int, val text: String, val color: Color)

/** 輸送帶上的一件物品:白色圓角卡片 + 陰影 + 各自的點綴色圖示,微微傾斜;最前面那件會輕輕跳動並有金框。 */
@Composable
private fun ItemCard(item: BeltItem, isFront: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(16.dp)
    val tilt = ((item.id * 37) % 13 - 6).toFloat() // -6°..+6°,每件固定,看起來像隨手放上去的
    val scale = if (isFront) rememberPulse() else 1f
    Box(
        modifier = modifier
            .size(ItemSize)
            .graphicsLayer {
                rotationZ = tilt
                scaleX = scale
                scaleY = scale
            }
            .shadow(if (isFront) 10.dp else 4.dp, shape)
            .clip(shape)
            .background(Color.White)
            .then(if (isFront) Modifier.border(3.dp, Gold, shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        GameIcon(
            item.type.iconRes(),
            tint = item.type.accent().copy(alpha = if (isFront) 1f else 0.85f),
            size = 38.dp,
        )
    }
}

@Composable
private fun rememberPulse(): Float {
    val transition = rememberInfiniteTransition(label = "frontPulse")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "frontPulseScale",
    )
    return scale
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
        GameIcon(skill.iconRes(), LocalContentColor.current, 20.dp)
        Spacer(Modifier.width(6.dp))
        Text("${skill.label} ×$charges", fontSize = 15.sp, fontWeight = FontWeight.Bold)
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
            val shape = RoundedCornerShape(18.dp)
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (pressed) 0.93f else 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
                label = "binScale",
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .shadow(6.dp, shape)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(listOf(lerp(category.color(), Color.White, 0.2f), category.color())),
                    )
                    .clickable(interactionSource = interaction, indication = null) { onSort(index) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) { GameIcon(category.iconRes(), Color.White, 28.dp) }
                Spacer(Modifier.height(4.dp))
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GameIcon(R.drawable.ic_ui_pause, Color.White, 36.dp)
                Text("暫停中", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, textAlign = TextAlign.Center)
            }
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
