package com.hfut.schedule.ui.theme

import androidx.compose.runtime.Composable

@Composable
actual fun CalendarBackgroundTheme(
    forceDark: Boolean?,
    content: @Composable () -> Unit,
) {
    if (forceDark == null) {
        content()
    } else {
        Theme(isInDark = forceDark, content = content)
    }
}
