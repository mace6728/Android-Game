package com.example.campussupply.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.data.GameSettings
import com.example.campussupply.game.BeltItem
import com.example.campussupply.game.Category
import com.example.campussupply.game.GameEngine
import com.example.campussupply.game.GameEvent
import com.example.campussupply.game.GameState
import com.example.campussupply.game.LevelDef
import com.example.campussupply.game.Phase
import com.example.campussupply.game.Skill
import com.example.campussupply.game.SortEffect
import com.example.campussupply.game.SortResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

internal val ItemSize = 60.dp

/** 物品卡片左上角在輸送帶(寬 [widthPx]、高 [heightPx])裡的位置。輸送帶本身與飛行動畫共用,才不會對不上。 */
internal fun itemTopLeft(item: BeltItem, widthPx: Float, heightPx: Float, itemPx: Float): Offset {
    val beltW = widthPx * 0.62f
    val beltLeft = (widthPx - beltW) / 2f
    val left = beltLeft + (beltW - itemPx) * ((item.x - 0.35f) / 0.3f)
    return Offset(left, item.y * (heightPx - itemPx))
}

@Composable
fun PlayScreen(
    state: GameState,
    events: SharedFlow<GameEvent>,
    settings: GameSettings,
    bestScore: Int,
    onSort: (Int) -> Unit,
    onSkill: (Skill) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onMenu: () -> Unit,
    onBegin: () -> Unit = {},
    /** 關卡開場畫面的「返回」,回到選關。 */
    onLeaveLevel: () -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(events, settings.vibrationOn) {
        events.collect { e ->
            if (settings.vibrationOn && (e == GameEvent.Wrong || e == GameEvent.Missed)) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    val density = LocalDensity.current
    val itemPx = with(density) { ItemSize.toPx() }
    val shakePx = with(density) { 10.dp.toPx() }

    // 分類動畫需要知道輸送帶與各箱子在畫面上的位置(視窗座標),在版面配置時記下來。
    var beltBounds by remember { mutableStateOf(Rect.Zero) }
    var fxOrigin by remember { mutableStateOf(Offset.Zero) }
    val binBounds = remember { mutableMapOf<Int, Rect>() }
    val flying = remember { mutableStateListOf<FlyingSortEntry>() }
    val shake = remember { Animatable(1f) } // 1 = 靜止

    OnNewSort(state.lastSort) { e ->
        val bin = binBounds[e.slot]
        if (beltBounds.width > 0f && bin != null) {
            val start = beltBounds.topLeft + itemTopLeft(e.item, beltBounds.width, beltBounds.height, itemPx) - fxOrigin
            flying += FlyingSortEntry(e, start, bin.center - fxOrigin)
        }
        if (!e.correct && settings.screenShakeOn) {
            shake.snapTo(0f)
            shake.animateTo(1f, tween(380, easing = LinearEasing))
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Cream)
                // 背景不動、內容左右抖,避免抖動時露出邊緣。
                .graphicsLayer { translationX = shakeOffset(shake.value, shakePx) }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Hud(state, bestScore, onPause)
            Belt(state, Modifier.weight(1f).onGloballyPositioned { beltBounds = it.boundsInWindow() })
            SkillBar(state, onSkill)
            BinRow(state, settings.wrongHintOn, onSort) { index, bounds -> binBounds[index] = bounds }
        }
        // 特效層:蓋在整個畫面上,但不攔截觸控。
        Box(Modifier.fillMaxSize().onGloballyPositioned { fxOrigin = it.positionInWindow() }) {
            flying.forEach { entry ->
                key(entry.fx.seq) { FlyingSort(entry) { flying.remove(entry) } }
            }
        }
        if (state.phase == Phase.Paused) PauseOverlay(onResume, onMenu)
        val def = state.levelDef
        if (state.phase == Phase.Ready && def != null) LevelIntroOverlay(def, onBegin, onLeaveLevel)
    }
}

/** 關卡開場:顯示關卡名稱、目標與這一關特別的規則,按下開始才開始掉東西。 */
@Composable
private fun LevelIntroOverlay(def: LevelDef, onStart: () -> Unit, onBack: () -> Unit) {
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
                    stringResource(R.string.goal_label) + ":" + def.goal.text(),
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
                // 無盡模式顯示最高分;關卡模式的目標顯示在下方的進度條。
                if (state.levelDef == null) {
                    Text(stringResource(R.string.hud_best, maxOf(bestScore, state.score)), fontSize = 12.sp, color = Ink.copy(alpha = 0.6f))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.hud_level, state.level), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(state.maxLives) { i ->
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
        state.levelDef?.let { GoalBar(it, state) }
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
                    stringResource(R.string.hud_combo, state.combo, state.multiplier),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = comboColor,
                )
            }
        }
    }
}

/** 關卡模式 HUD:目標文字、進度條,以及改道規則的提醒(玩的過程中要一直看得到)。 */
@Composable
private fun GoalBar(def: LevelDef, state: GameState) {
    val target = def.goal.target
    val progress = minOf(def.goal.progress(state), target)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                stringResource(R.string.hud_goal_progress, def.goal.text(), progress, target),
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
                                .background(Danger, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(Ink.copy(alpha = 0.12f)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(if (target == 0) 0f else progress.toFloat() / target)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(def.color()),
            )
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
            val pos = itemTopLeft(item, widthPx, heightPx, itemPx)
            val left = pos.x
            val top = pos.y
            ItemCard(
                item = item,
                isFront = isFront,
                // 大霧:離開頂端一小段之前,只看得到一個問號。
                fogged = state.levelDef?.fog == true && item.y < FOG_CLEAR_Y,
                // 容器是 TopCenter 對齊(給提示橫幅用),物品要明確靠左上再用 offset 定位,否則會多偏移半個寬度。
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(left.roundToInt(), top.roundToInt()) },
            )
        }

        // 提示橫幅
        val banner = when {
            state.isFrozen -> Banner(R.drawable.ic_skill_freeze, stringResource(R.string.banner_frozen, state.freezeLeft), Ice)
            state.noticeLeft > 0f -> Banner(R.drawable.ic_ui_shake, stringResource(R.string.banner_shuffled), Danger)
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
internal fun ItemCard(
    item: BeltItem,
    isFront: Boolean,
    modifier: Modifier,
    animatePulse: Boolean = true,
    frontBorder: Color = Gold,
    /** 大霧關卡:遠處的物品只顯示問號。 */
    fogged: Boolean = false,
) {
    val shape = RoundedCornerShape(16.dp)
    val tilt = ((item.id * 37) % 13 - 6).toFloat() // -6°..+6°,每件固定,看起來像隨手放上去的
    val scale = if (isFront && animatePulse) rememberPulse() else 1f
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
            .then(if (isFront) Modifier.border(3.dp, frontBorder, shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (fogged) {
            Text("?", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Ink.copy(alpha = 0.35f))
        } else {
            GameIcon(
                item.type.iconRes(),
                tint = item.type.accent().copy(alpha = if (isFront) 1f else 0.85f),
                size = 38.dp,
            )
        }
    }
}

/** 大霧關卡中,物品要掉到這個位置(0 = 頂端,1 = 底線)以下才看得清楚。 */
private const val FOG_CLEAR_Y = 0.32f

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
        Text(stringResource(R.string.skill_button, stringResource(skill.labelRes()), charges), fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BinRow(state: GameState, showHint: Boolean, onSort: (Int) -> Unit, onBounds: (Int, Rect) -> Unit) {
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

            // 分類回饋:點對的箱子「接住」物品時彈一下;點錯的箱子抖動並閃紅光;
            // 答錯時再讓正確的箱子輕輕亮一下,告訴玩家本來該送去哪。
            val fxProgress = remember { Animatable(1f) } // 0→1,1 = 靜止
            var fxKind by remember { mutableStateOf(BinFx.None) }
            val shakePx = with(LocalDensity.current) { 8.dp.toPx() }
            OnNewSort(state.lastSort) { e ->
                val kind = when {
                    index == e.slot && e.correct -> BinFx.Hit
                    index == e.slot -> BinFx.Wrong
                    index == e.correctSlot && !e.correct && showHint -> BinFx.Hint
                    else -> return@OnNewSort
                }
                fxKind = kind
                if (kind == BinFx.Hit) delay(CORRECT_FLIGHT_MS * 3L / 4L) // 等物品飛到才彈
                fxProgress.snapTo(0f)
                fxProgress.animateTo(1f, tween(if (kind == BinFx.Wrong) 380 else 320, easing = LinearEasing))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    // 位置要在套用縮放/抖動之前記錄,飛行動畫才會飛到箱子「本來」的位置。
                    .onGloballyPositioned { onBounds(index, it.boundsInWindow()) }
                    .graphicsLayer {
                        val p = fxProgress.value
                        val bump = when (fxKind) {
                            BinFx.Hit -> 0.09f * sin(p * PI.toFloat())
                            BinFx.Hint -> 0.06f * sin(p * PI.toFloat())
                            else -> 0f
                        }
                        scaleX = scale * (1f + bump)
                        scaleY = scale * (1f + bump)
                        if (fxKind == BinFx.Wrong) translationX = shakeOffset(p, shakePx, cycles = 4)
                    }
                    .shadow(6.dp, shape)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(listOf(lerp(category.color(), Color.White, 0.2f), category.color())),
                    )
                    .drawWithContent {
                        drawContent()
                        val fade = 1f - fxProgress.value
                        when (fxKind) {
                            BinFx.Hit -> drawRect(Color.White.copy(alpha = 0.45f * fade))
                            BinFx.Hint -> drawRect(Color.White.copy(alpha = 0.35f * sin(fxProgress.value * PI.toFloat())))
                            BinFx.Wrong -> drawRect(Danger.copy(alpha = 0.55f * fade))
                            BinFx.None -> Unit
                        }
                    }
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
                Text(stringResource(category.labelRes()), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

/** 箱子上正在播放的回饋種類。 */
private enum class BinFx { None, Hit, Wrong, Hint }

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
                Text(stringResource(R.string.pause_title), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onResume,
                modifier = Modifier
                    .width(220.dp)
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Category.CLUB.color()),
            ) { Text(stringResource(R.string.pause_resume), fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onMenu,
                modifier = Modifier
                    .width(220.dp)
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
            ) { Text(stringResource(R.string.to_menu), color = Color.White) }
        }
    }
}
