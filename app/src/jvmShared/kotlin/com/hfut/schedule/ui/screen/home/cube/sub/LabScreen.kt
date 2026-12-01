package com.hfut.schedule.ui.screen.home.cube.sub

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.hfut.schedule.logic.platform.PlatformFeatures
import com.hfut.schedule.logic.util.other.AppInfo
import com.hfut.schedule.logic.util.sys.showToast
import com.xah.common.ui.res.Drawables
import com.xah.common.ui.res.painterResource
import com.hfut.schedule.logic.util.sys.JumpTransitionEffectWallpaper
import com.hfut.schedule.ui.component.container.CardListItem
import com.hfut.schedule.ui.component.container.CustomCard
import com.hfut.schedule.ui.component.container.TransplantListItem
import com.hfut.schedule.ui.component.divider.PaddingHorizontalDivider
import com.hfut.schedule.ui.component.status.CustomSwitch
import com.hfut.schedule.ui.component.text.DividerTextExpandedWith
import com.hfut.schedule.ui.util.state.GlobalUiStateHolder
import com.xah.common.ui.style.padding.InnerPaddingHeight
import com.xah.navigation.util.LocalNavController
import com.hfut.schedule.ui.nav.destination.SettingsAppearancePlatformDestination

@Composable
fun LabScreen(innerPadding : PaddingValues) {
    val navController = LocalNavController.current

    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        InnerPaddingHeight(innerPadding,true)
        CardListItem(
            color = MaterialTheme.colorScheme.surface,
            headlineContent = {
                Text("本页面功能可能存在稳定性问题，且不代表最终是否正式使用，可能会随后续版本重新调整")
            },
            leadingContent = {
                Icon(painterResource(Drawables.info),null)
            },
        )
        DividerTextExpandedWith("开关") {
            CustomCard(color = MaterialTheme.colorScheme.surface) {
                TransplantListItem(
                    headlineContent = {
                        Text("底栏新样式")
                    },
                    supportingContent = {
                        Text("已转正至外观设置，本入口将被移除")
                    },
                    leadingContent = {
                        Icon(painterResource(Drawables.label),null)
                    },
                    trailingContent = {
                        FilledTonalIconButton(
                            onClick = {
                                navController.push(SettingsAppearancePlatformDestination, effect = JumpTransitionEffectWallpaper())
                            }
                        ) {
                            Icon(painterResource(Drawables.forward),null)
                        }
                    },
                    modifier = Modifier.clickable {
                        navController.push(SettingsAppearancePlatformDestination, effect = JumpTransitionEffectWallpaper())
                    }
                )
                PaddingHorizontalDivider()
                TransplantListItem(
                    headlineContent = {
                        Text("聚合日程 (Beta)")
                    },
                    supportingContent = {
                        Text(PlatformFeatures.DESKTOP_UNSUPPORTED)
                    },
                    leadingContent = {
                        Icon(painterResource(Drawables.calendar), null)
                    },
                    modifier = Modifier.clickable {
                        showToast(PlatformFeatures.DESKTOP_UNSUPPORTED)
                    }
                )
                if(AppInfo.isDev) {
                    PaddingHorizontalDivider()
                    TransplantListItem(
                        headlineContent = {
                            Text("AB实验")
                        },
                        leadingContent = {
                            Icon(painterResource(Drawables.label),null)
                        },
                        trailingContent = {
                            CustomSwitch(
                                checked = GlobalUiStateHolder.ab,
                                onCheckedChange = {
                                    GlobalUiStateHolder.ab = !GlobalUiStateHolder.ab
                                }
                            )
                        },
                        modifier = Modifier.clickable {
                            GlobalUiStateHolder.ab = !GlobalUiStateHolder.ab
                        }
                    )
                }
            }
        }
        InnerPaddingHeight(innerPadding,false)
    }
}