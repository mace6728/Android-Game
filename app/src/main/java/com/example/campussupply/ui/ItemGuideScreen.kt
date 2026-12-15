package com.example.campussupply.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.game.CampaignProgress
import com.example.campussupply.game.Category
import com.example.campussupply.game.ItemType
import com.example.campussupply.game.ItemUnlocks

/**
 * 物品圖鑑:每個地點收哪些物品、哪些已經解鎖。
 * 還沒解鎖的物品只顯示鎖頭和「第幾關開放」,讓玩家知道往後打還會出現新東西。
 */
@Composable
fun ItemGuideScreen(progress: CampaignProgress, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PixelButton(PixelTone.Grey, onBack, Modifier.size(56.dp)) {
                GameIcon(R.drawable.px_ui_back, 32.dp, contentDescription = stringResource(R.string.settings_back))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.guide_title),
                    modifier = Modifier.semantics { heading() },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
                Text(
                    stringResource(R.string.guide_count, progress.unlockedItemCount, ItemUnlocks.sortable.size),
                    fontSize = 13.sp,
                    color = Ink.copy(alpha = 0.6f),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Category.entries.forEach { category -> CategorySection(category, progress) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun CategorySection(category: Category, progress: CampaignProgress) {
    val items = ItemType.entries.filter { it.category == category }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 地點標題:和遊玩時的箱子同色,一眼對得上。
        Row(
            Modifier
                .fillMaxWidth()
                .ninePatch(category.tone().normal)
                .padding(start = 12.dp, top = 6.dp, end = 12.dp, bottom = 12.dp)
                .semantics { heading() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GameIcon(category.iconRes(), 32.dp)
            Text(stringResource(category.labelRes()), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            Text(
                "${items.count { progress.isItemUnlocked(it) }} / ${items.size}",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
        }
        items.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item -> ItemTile(item, progress.isItemUnlocked(item), Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ItemTile(item: ItemType, unlocked: Boolean, modifier: Modifier) {
    val name = stringResource(item.labelRes())
    val level = ItemUnlocks.unlockLevel(item)
    val lockedText = stringResource(R.string.guide_unlock_at, level)
    val description = if (unlocked) name else stringResource(R.string.guide_locked_a11y, level)
    Column(
        modifier
            .height(112.dp)
            .ninePatch(PixelTone.Grey.normal)
            .padding(start = 4.dp, top = 6.dp, end = 4.dp, bottom = 12.dp)
            .clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            if (unlocked) GameIcon(item.iconRes(), 48.dp) else GameIcon(R.drawable.px_ui_lock, 32.dp, grayed = true)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            if (unlocked) name else lockedText,
            fontSize = 12.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (unlocked) Ink else Ink.copy(alpha = 0.5f),
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}
