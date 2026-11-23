package com.hfut.schedule.ui.nav.destination

import com.xah.common.ui.res.Strings

import com.xah.common.ui.res.Drawables

import androidx.compose.runtime.Composable
import com.hfut.schedule.ui.nav.destination.base.NavDestination
import com.hfut.schedule.ui.nav.DEEPLINK_SCHEME
import com.xah.common.logic.util.EMPTY_STRING
import com.xah.common.ui.util.res

data class CourseDetailApiDestination(
    val courseName : String,
    val endKey : String,
    // 如果有code则优先匹配code DetailInfosUI没适配，因为现在社区不会返回课表了
    val courseCode : String? = null,
    // 重新规定Key的拼接，避免出现碰撞：origin_startTime_endTime
    val classroom : String? = null,
) : NavDestination() {
    override val key = "${KEY}_${endKey}_${courseName}_$courseCode"
    override val description = courseName
    override val title = TITLE
    override val icon = ICON
    override val deepLink =
        "${DEEPLINK_SCHEME}${KEY}?name=$courseName" +
        (courseCode?.let { "&code=$it" } ?: EMPTY_STRING) +
        (classroom?.let { "&classroom=$it" } ?: EMPTY_STRING)

    companion object {
        const val KEY = "course_detail_api"
        val TITLE = res(Strings.navigation_label_course_detail)
        val ICON = Drawables.category
    }

    @Composable
    override fun Content() {
        if (!com.hfut.schedule.ui.nav.RenderPlatformDestination(this)) {
            com.hfut.schedule.ui.nav.UnavailableFeature(title)
        }
    }
}
