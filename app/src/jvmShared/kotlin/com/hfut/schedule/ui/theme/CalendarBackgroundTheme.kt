package com.hfut.schedule.ui.theme

import androidx.compose.runtime.Composable

/**
 * 课程表使用自定义背景时，按用户选择的深浅色包一层主题。
 * forceDark 为 null 时沿用外层主题。
 */
@Composable
expect fun CalendarBackgroundTheme(
    forceDark: Boolean?,
    content: @Composable () -> Unit,
)
