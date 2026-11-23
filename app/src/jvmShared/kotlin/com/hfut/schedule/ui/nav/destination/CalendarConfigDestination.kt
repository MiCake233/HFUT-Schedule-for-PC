package com.hfut.schedule.ui.nav.destination

import com.xah.common.ui.res.Drawables

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import com.hfut.schedule.ui.nav.destination.base.NavDestination
import com.xah.common.ui.util.text

/**
 * 临时的，懒得写在学期切换时驱动刷新课程表，直接利用导航吧
 */
object CalendarConfigDestination : NavDestination() {
    override val key = "calendar_config"
    override val title = text("课程表配置")
    override val icon = Drawables.calendar

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        if (!com.hfut.schedule.ui.nav.RenderPlatformDestination(this)) {
            com.hfut.schedule.ui.nav.UnavailableFeature(title)
        }
    }
}
