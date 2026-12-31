package com.hfut.schedule.desktop

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.xah.common.ui.res.Drawables
import com.xah.common.ui.res.painterResource
import org.junit.Test

class DesktopDrawableTest {
    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun sharedIconsRenderWithoutAndroidColorResources() {
        val icons = listOf(
            Drawables.directions_bus_filled,
            Drawables.schedule_filled,
            Drawables.swap_horiz,
            Drawables.table_restaurant_filled,
            Drawables.waving_hand,
            Drawables.where_to_vote,
        )
        val scene = ImageComposeScene(width = 144, height = 24, density = Density(1f)) {
            Row {
                for (icon in icons) {
                    Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp))
                }
            }
        }
        try {
            scene.render().close()
        } finally {
            scene.close()
        }
    }
}
