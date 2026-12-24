package com.example.campussupply.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    val tap = LocalTapSound.current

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
            PixelButton(PixelTone.Grey, onBack, Modifier.size(56.dp)) {
                GameIcon(R.drawable.px_ui_back, 32.dp, contentDescription = stringResource(R.string.settings_back))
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
                icon = if (settings.musicOn) R.drawable.px_ui_volume_on else R.drawable.px_ui_volume_off,
                title = stringResource(R.string.settings_music),
                desc = stringResource(R.string.settings_music_desc),
                checked = settings.musicOn,
                onCheckedChange = { v -> onChange { it.copy(musicOn = v) } },
            )
            SwitchRow(
                icon = if (settings.soundOn) R.drawable.px_ui_volume_on else R.drawable.px_ui_volume_off,
                title = stringResource(R.string.settings_sound),
                desc = stringResource(R.string.settings_sound_desc),
                checked = settings.soundOn,
                onCheckedChange = { v -> onChange { it.copy(soundOn = v) } },
            )
            SwitchRow(
                icon = R.drawable.px_ui_vibration,
                title = stringResource(R.string.settings_vibration),
                desc = stringResource(R.string.settings_vibration_desc),
                checked = settings.vibrationOn,
                onCheckedChange = { v -> onChange { it.copy(vibrationOn = v) } },
            )
            SwitchRow(
                icon = R.drawable.px_ui_shake,
                title = stringResource(R.string.settings_shake),
                desc = stringResource(R.string.settings_shake_desc),
                checked = settings.screenShakeOn,
                onCheckedChange = { v -> onChange { it.copy(screenShakeOn = v) } },
            )
            SwitchRow(
                icon = R.drawable.px_ui_hint,
                title = stringResource(R.string.settings_hint),
                desc = stringResource(R.string.settings_hint_desc),
                checked = settings.wrongHintOn,
                onCheckedChange = { v -> onChange { it.copy(wrongHintOn = v) } },
            )
        }

        SettingsCard(stringResource(R.string.settings_section_game)) {
            RowHeader(
                icon = R.drawable.px_ui_speed,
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
                    .clickable(role = Role.Button) {
                        tap()
                        confirmClear = true
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RowHeader(
                    icon = R.drawable.px_ui_delete,
                    title = stringResource(R.string.settings_clear_scores),
                    desc = stringResource(R.string.settings_clear_scores_desc),
                    titleColor = Danger,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (confirmClear) {
        // AlertDialog 開在自己的視窗,裡面的 stringResource 會用系統語言;先在這裡用遊戲語言取好字串。
        val clearTitle = stringResource(R.string.settings_clear_scores)
        val clearText = stringResource(R.string.settings_clear_confirm)
        val clearYes = stringResource(R.string.settings_clear_yes)
        val cancel = stringResource(R.string.settings_cancel)
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(clearTitle, fontWeight = FontWeight.Bold) },
            text = { Text(clearText) },
            confirmButton = {
                TextButton(onClick = {
                    onClearScores()
                    confirmClear = false
                }) { Text(clearYes, color = Danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(cancel, color = Ink)
                }
            },
            containerColor = Color.White,
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    PixelCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, modifier = Modifier.semantics { heading() }, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Accent)
            content()
        }
    }
}

/** 像素圖示 + 標題 + 說明文字。 */
@Composable
private fun RowHeader(
    icon: Int,
    title: String,
    desc: String,
    modifier: Modifier = Modifier,
    titleColor: Color = Ink,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GameIcon(icon, 32.dp)
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = titleColor)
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
    val tap = LocalTapSound.current
    Row(
        Modifier
            .fillMaxWidth()
            // 整列是一個開關:TalkBack 只會聚焦一次,念出標題、說明與開 / 關狀態。
            .toggleable(value = checked, role = Role.Switch) {
                tap()
                onCheckedChange(it)
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RowHeader(icon, title, desc, Modifier.weight(1f))
        PixelToggle(checked, onCheckedChange = null)
    }
}

/** 單選的一排按鈕(難度、語言):選中是藍色,其餘是灰白色。 */
@Composable
private fun <T> ChoiceRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            PixelButton(
                tone = if (isSelected) PixelTone.Blue else PixelTone.Grey,
                onClick = { onSelect(value) },
                modifier = Modifier.weight(1f).heightIn(min = Dimens.TouchTarget).height(52.dp),
                role = Role.RadioButton,
                selected = isSelected,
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
