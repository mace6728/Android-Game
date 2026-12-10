package com.example.campussupply.ui.play

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campussupply.R
import com.example.campussupply.ui.GameIcon
import com.example.campussupply.ui.Ink
import com.example.campussupply.ui.PixelButton
import com.example.campussupply.ui.PixelTone

/** 暫停時蓋在畫面上的半透明層,附「繼續」與「回主選單」。 */
@Composable
internal fun PauseOverlay(onResume: () -> Unit, onMenu: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            // 真的把觸控吃掉(clickable(enabled = false) 不會),底下的箱子與技能鈕在暫停時點不到。
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GameIcon(R.drawable.px_ui_pause, 48.dp)
                Text(
                    stringResource(R.string.pause_title),
                    modifier = Modifier.semantics { heading() },
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(24.dp))
            PixelButton(PixelTone.Green, onResume, Modifier.width(240.dp).heightIn(min = 68.dp)) {
                Text(stringResource(R.string.pause_resume), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(Modifier.height(12.dp))
            PixelButton(PixelTone.Grey, onMenu, Modifier.width(240.dp).heightIn(min = 60.dp)) {
                Text(stringResource(R.string.to_menu), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
            }
        }
    }
}
