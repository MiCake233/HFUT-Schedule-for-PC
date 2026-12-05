package com.hfut.schedule.ui.screen.fix

import com.hfut.schedule.logic.util.sys.currentPlatformActivity

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.xah.common.ui.res.Drawables
import com.xah.common.ui.res.painterResource
import com.hfut.schedule.logic.util.storage.kv.DataStoreManager
import com.hfut.schedule.ui.style.color.topBarTitleStyle
import com.hfut.schedule.ui.style.special.rememberHazeBlur
import com.hfut.schedule.ui.style.special.topBarBlur
import com.hfut.schedule.viewmodel.network.NetWorkViewModel
import com.xah.common.logic.util.EMPTY_STRING
import com.xah.common.ui.style.color.topBarTransplantColor
import dev.chrisbanes.haze.hazeSource


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Fix(vm : NetWorkViewModel) {
    val hazeState = rememberHazeBlur()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val context = currentPlatformActivity()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Column {
                MediumTopAppBar(
                    scrollBehavior = scrollBehavior,
                    modifier = Modifier.topBarBlur(hazeState,MaterialTheme.colorScheme.surfaceContainer),
                    colors = topBarTransplantColor(),
                    title = { Text("修复", style = topBarTitleStyle(MaterialTheme.colorScheme.surfaceContainer)) },
                    navigationIcon = {
                        IconButton(onClick = {
                            com.hfut.schedule.logic.platform.AppCapabilities.finishCurrentScreen()
                        }) {
                            Icon(painterResource(Drawables.arrow_back), contentDescription = EMPTY_STRING, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                )
            }
        },
    ) {innerPadding ->
        Surface (
            modifier = Modifier.hazeSource(state = hazeState),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            com.hfut.schedule.ui.nav.UiSlots.Render("fix")
        }
    }
}