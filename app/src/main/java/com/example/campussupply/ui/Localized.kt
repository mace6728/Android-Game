package com.example.campussupply.ui

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.example.campussupply.data.Language

/**
 * 讓裡面所有的 stringResource / painterResource 都改用 [language] 的資源。
 *
 * 做法是用指定語系建一份新的 Context 提供給 Compose,不需要重新啟動 Activity,
 * 所以在設定頁按下語言時,畫面會立刻換成另一種語言。
 */
@Composable
fun Localized(language: Language, content: @Composable () -> Unit) {
    val base = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val localized = remember(language, base, baseConfig) {
        val config = Configuration(baseConfig).apply { setLocale(language.locale) }
        config to base.createConfigurationContext(config)
    }
    CompositionLocalProvider(
        LocalConfiguration provides localized.first,
        LocalContext provides localized.second,
    ) { content() }
}
