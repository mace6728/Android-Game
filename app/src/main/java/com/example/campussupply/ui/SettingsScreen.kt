package com.example.campussupply.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.data.GameSettings
import com.example.campussupply.data.Language
import com.example.campussupply.game.Category
import com.example.campussupply.game.Difficulty

private val Accent = Category.LIBRARY.color()

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onChange: ((GameSettings) -> GameSettings) -> Unit,
    onClearScores: () -> Unit,
    onBack: () -> Unit,
) {
    var confirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 標題列:返回鍵 + 標題
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .size(Dimens.TouchTarget)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(role = Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                GameIcon(R.drawable.ic_ui_back, Ink, 24.dp, contentDescription = stringResource(R.string.settings_back))
            }
            Text(
                stringResource(R.string.settings_title),
                modifier = Modifier.semantics { heading() },
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
            )
        }

        SettingsCard(stringResource(R.string.settings_section_feedback)) {
            SwitchRow(
                icon = if (settings.soundOn) R.drawable.ic_ui_volume_on else R.drawable.ic_ui_volume_off,
                title = stringResource(R.string.settings_sound),
                desc = stringResource(R.string.settings_sound_desc),
                checked = settings.soundOn,
                onCheckedChange = { v -> onChange { it.copy(soundOn = v) } },
            )
            SwitchRow(
                icon = R.drawable.ic_ui_vibration,
                title = stringResource(R.string.settings_vibration),
                desc = stringResource(R.string.settings_vibration_desc),
                checked = settings.vibrationOn,
                onCheckedChange = { v -> onChange { it.copy(vibrationOn = v) } },
            )
            SwitchRow(
                icon = R.drawable.ic_ui_shake,
                title = stringResource(R.string.settings_shake),
                desc = stringResource(R.string.settings_shake_desc),
                checked = settings.screenShakeOn,
                onCheckedChange = { v -> onChange { it.copy(screenShakeOn = v) } },
            )
            SwitchRow(
                icon = R.drawable.ic_ui_hint,
                title = stringResource(R.string.settings_hint),
                desc = stringResource(R.string.settings_hint_desc),
                checked = settings.wrongHintOn,
                onCheckedChange = { v -> onChange { it.copy(wrongHintOn = v) } },
            )
        }

        SettingsCard(stringResource(R.string.settings_section_game)) {
            RowHeader(
                icon = R.drawable.ic_ui_speed,
                title = stringResource(R.string.settings_difficulty),
                desc = stringResource(R.string.settings_difficulty_desc),
            )
            ChoiceRow(
                options = Difficulty.entries.map { it to stringResource(it.labelRes()) },
                selected = settings.difficulty,
                onSelect = { d -> onChange { it.copy(difficulty = d) } },
            )
        }

        SettingsCard(stringResource(R.string.settings_section_language)) {
            Text(
                stringResource(R.string.settings_language_desc),
                fontSize = 13.sp,
                color = Ink.copy(alpha = 0.65f),
            )
            ChoiceRow(
                options = Language.entries.map { it to it.label },
                selected = settings.language,
                onSelect = { l -> onChange { it.copy(language = l) } },
            )
        }

        SettingsCard(stringResource(R.string.settings_section_data)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { confirmClear = true }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RowHeader(
                    icon = R.drawable.ic_ui_delete,
                    title = stringResource(R.string.settings_clear_scores),
                    desc = stringResource(R.string.settings_clear_scores_desc),
                    tint = Danger,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.settings_clear_scores), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.settings_clear_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    onClearScores()
                    confirmClear = false
                }) { Text(stringResource(R.string.settings_clear_yes), color = Danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.settings_cancel), color = Ink)
                }
            },
            containerColor = Color.White,
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, modifier = Modifier.semantics { heading() }, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Accent)
            content()
        }
    }
}

/** 圓形底的圖示 + 標題 + 說明文字。 */
@Composable
private fun RowHeader(
    icon: Int,
    title: String,
    desc: String,
    modifier: Modifier = Modifier,
    tint: Color = Accent,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) { GameIcon(icon, tint, 22.dp) }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(desc, fontSize = 13.sp, color = Ink.copy(alpha = 0.65f))
        }
    }
}

@Composable
private fun SwitchRow(
    icon: Int,
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            // 整列是一個開關:TalkBack 只會聚焦一次,念出標題、說明與開 / 關狀態。
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RowHeader(icon, title, desc, Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = Accent),
        )
    }
}

/** 單選的一排按鈕(難度、語言)。 */
@Composable
private fun <T> ChoiceRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val shape = RoundedCornerShape(14.dp)
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = Dimens.TouchTarget)
                    .clip(shape)
                    .background(if (isSelected) Accent else Color.Transparent)
                    .border(2.dp, if (isSelected) Accent else Ink.copy(alpha = 0.18f), shape)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(value) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.White else Ink,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
