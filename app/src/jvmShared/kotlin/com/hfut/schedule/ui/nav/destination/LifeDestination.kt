package com.hfut.schedule.ui.nav.destination

import com.xah.common.ui.res.Drawables
import com.xah.common.ui.res.Strings

import androidx.compose.runtime.Composable
import com.hfut.schedule.ui.nav.destination.base.NavDestination
import com.hfut.schedule.ui.screen.home.search.function.other.life.LifeBarItems
import com.xah.common.ui.util.res

data class LifeDestination(
    val subStartDestination: LifeBarItems = LifeBarItems.WEATHER
) : NavDestination() {
    override val key = "${KEY}_${subStartDestination}"
    override val title = TITLE
    override val icon = ICON

    companion object {
        const val KEY = "life"
        val TITLE = res(Strings.navigation_label_life)
        val ICON = Drawables.near_me
    }

    @Composable
    override fun Content() {
        if (!com.hfut.schedule.ui.nav.RenderPlatformDestination(this)) {
            com.hfut.schedule.ui.nav.UnavailableFeature(title)
        }
    }
}
