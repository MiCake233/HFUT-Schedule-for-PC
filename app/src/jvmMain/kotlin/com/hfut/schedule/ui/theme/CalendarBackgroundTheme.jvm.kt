package com.hfut.schedule.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import com.hfut.schedule.logic.util.storage.kv.DataStoreManager
import com.hfut.schedule.ui.model.ColorStyle
import com.hfut.schedule.ui.model.choice.ColorMode
import com.materialkolor.rememberDynamicColorScheme

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
actual fun CalendarBackgroundTheme(
    forceDark: Boolean?,
    content: @Composable () -> Unit,
) {
    if (forceDark == null) {
        content()
        return
    }
    val customColor by DataStoreManager.customColor.collectAsState(initial = -1L)
    val usePureBlack by DataStoreManager.enablePureDark.collectAsState(initial = false)
    val styleCode by DataStoreManager.customColorStyle.collectAsState(initial = ColorStyle.DEFAULT.code)
    val colorMode by DataStoreManager.colorMode.collectAsState(initial = ColorMode.AUTO.code)
    val isDark = forceDark
    val seed = if (customColor == -1L) Color(0xFFB3121F) else Color(customColor)
    val scheme = rememberDynamicColorScheme(
        seedColor = seed,
        isDark = isDark,
        isAmoled = usePureBlack && (colorMode == ColorMode.DARK.code || forceDark),
        style = ColorStyle.entries.find { it.code == styleCode }?.style ?: ColorStyle.DEFAULT.style
    )
    MaterialExpressiveTheme(
        colorScheme = scheme,
        typography = Typography,
        content = content
    )
}
