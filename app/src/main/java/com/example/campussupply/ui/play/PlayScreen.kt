package com.example.campussupply.ui.play

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.example.campussupply.data.GameSettings
import com.example.campussupply.game.GameEvent
import com.example.campussupply.game.GameState
import com.example.campussupply.game.Phase
import com.example.campussupply.game.Skill
import com.example.campussupply.ui.Cream
import com.example.campussupply.ui.Dimens
import kotlinx.coroutines.flow.SharedFlow

/**
 * 遊玩畫面:把 HUD、輸送帶、技能列、分類箱和暫停層排在一起,
 * 並負責「分類回饋」需要的跨元件協調(記下輸送帶與箱子的位置、播放飛行與畫面震動)。
 * 各區塊本身在同一個套件的 Hud.kt、Belt.kt、SkillBar.kt、BinRow.kt、PauseOverlay.kt。
 */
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
    val itemPx = with(density) { Dimens.ItemSize.toPx() }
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
        // 特效層:蓋在整個畫面上,不攔截觸控;純裝飾,對 TalkBack 隱藏。
        Box(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { fxOrigin = it.positionInWindow() }
                .clearAndSetSemantics { },
        ) {
            flying.forEach { entry ->
                key(entry.fx.seq) { FlyingSort(entry) { flying.remove(entry) } }
            }
        }
        if (state.phase == Phase.Paused) PauseOverlay(onResume, onMenu)
        val def = state.levelDef
        if (state.phase == Phase.Ready && def != null) LevelIntroOverlay(def, onBegin, onLeaveLevel)
    }
}
