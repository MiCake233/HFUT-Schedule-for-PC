package com.hfut.schedule.ui.nav.destination

import com.xah.common.ui.res.Strings

import com.xah.common.ui.res.Drawables

import androidx.compose.runtime.Composable
import com.hfut.schedule.ui.nav.DEEPLINK_SCHEME
import com.hfut.schedule.ui.nav.destination.base.NavDestination
import com.xah.common.logic.util.EMPTY_STRING
import com.xah.common.ui.util.res

/**
 * @param immediatelyRequest 立刻请求对话
 */
data class AiDestination(
    val keyword: String? = null,
    val immediatelyRequest: Boolean = false
) : NavDestination() {
    override val title = TITLE
    override val icon = ICON
    override val deepLink = "$DEEPLINK_SCHEME$KEY?immediately=$immediatelyRequest" + (keyword?.let { "&keyword=$it" } ?: EMPTY_STRING)
    override val key = deepLink

    companion object {
        const val KEY = "ai"
        val TITLE = res(Strings.navigation_label_ai)
        val ICON = Drawables.wand_stars
    }

    @Composable
    override fun Content() {
        if (!com.hfut.schedule.ui.nav.RenderPlatformDestination(this)) {
            com.hfut.schedule.ui.nav.UnavailableFeature(title)
        }
    }
}
