package com.hfut.schedule.ui.screen.home.search.function.jxglstu.exam

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.xah.common.ui.res.Drawables
import com.xah.common.ui.res.painterResource
import com.hfut.schedule.logic.network.repo.NewsRepository
import com.hfut.schedule.logic.util.helper.getCampusRegion
import com.hfut.schedule.logic.util.sys.Starter
import com.hfut.schedule.network.api.model.Constant
import com.hfut.schedule.network.api.model.response.html.news.AcademicNewsList
import com.hfut.schedule.network.api.model.response.html.news.AcademicNewsType
import com.hfut.schedule.network.api.model.response.html.news.AcademicNewsXuanChengType
import com.hfut.schedule.ui.component.button.TopBarNavigationIcon
import com.hfut.schedule.ui.component.container.CardListItem
import com.hfut.schedule.ui.component.network.CommonNetworkScreen
import com.hfut.schedule.ui.component.screen.pager.CustomTabRow
import com.hfut.schedule.ui.component.screen.pager.PaddingForPageControllerButton
import com.hfut.schedule.ui.component.screen.pager.PageController
import com.hfut.schedule.ui.nav.destination.AllExamDestination
import com.hfut.schedule.logic.util.sys.isValidWebUrl
import com.hfut.schedule.ui.style.color.topBarTitleStyle
import com.hfut.schedule.ui.style.special.backDropSource
import com.hfut.schedule.ui.style.special.rememberHazeBlur
import com.hfut.schedule.ui.style.special.topBarBlur
import com.hfut.schedule.viewmodel.network.NetWorkViewModel
import com.hfut.schedule.ui.component.button.rememberLayerBackdrop
import com.xah.common.logic.model.CampusRegion
import com.xah.common.logic.model.CampusRegion.HEFEI
import com.xah.common.logic.model.CampusRegion.XUANCHENG
import com.xah.common.logic.state.NetworkUiState
import com.xah.common.logic.state.UiStateHolder
import com.xah.common.ui.style.color.topBarTransplantColor
import com.xah.common.ui.style.padding.InnerPaddingHeight
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamNotificationsScreen(
//    navController : NavHostController,
    vm : NetWorkViewModel,
) {
    val hazeState = rememberHazeBlur()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val backdrop = rememberLayerBackdrop()
    val campusList = remember { CampusRegion.entries }
    val titles = remember { campusList.map { it.description } }
    val pagerState = rememberPagerState(
        initialPage = when(getCampusRegion()) {
            HEFEI -> 0
            XUANCHENG -> 1
        }
    ) { campusList.size }
    val scope = rememberCoroutineScope()

    Scaffold (
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Column(
                modifier = Modifier.topBarBlur(hazeState),
            ) {
                MediumTopAppBar(
                    scrollBehavior = scrollBehavior,
                    colors = topBarTransplantColor(),
                    title = { Text(AllExamDestination.title.asString(), style = topBarTitleStyle()) },
                    navigationIcon = {
                        TopBarNavigationIcon()
                    },
                    actions = {
                        if (campusList[pagerState.currentPage] == HEFEI) {
                            TextButton(onClick = {
                                Starter.startWebUrlOuter(Constant.ACADEMIC_URL + AcademicNewsType.TEACHING.type + ".htm")
                            }) {
                                Text("教务处网站")
                            }
                        }
                    }
                )
                CustomTabRow(pagerState,titles)
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .backDropSource(backdrop)
                .hazeSource(hazeState)
                .fillMaxSize()
        ) {
            // 待精简
            HorizontalPager(pagerState) { page ->
                val campus = campusList[page]
                when(campus) {
                    HEFEI -> {
                        HefeiExamNotices(innerPadding)
                    }
                    XUANCHENG -> {
                        var page by remember { mutableIntStateOf(1) }
                        val uiState by vm.academicXCResp.state.collectAsState()
                        val refreshNetwork: suspend () -> Unit = {
                            vm.academicXCResp.clear()
                            vm.getAcademicXCNews(AcademicNewsXuanChengType.EXAM,page)
                        }

                        LaunchedEffect(page) {
                            refreshNetwork()
                        }

                        CommonNetworkScreen(uiState, onReload = refreshNetwork) {
                            val list = (uiState as NetworkUiState.Success).data
                            val listState = rememberLazyListState()
                            Box(modifier = Modifier.fillMaxSize()) {
                                LazyColumn(state = listState) {
                                    item { InnerPaddingHeight(innerPadding,true) }
                                    item {
                                        CardListItem(
                                            headlineContent = {
                                                Text("目前宣城校区教务处每周三发布下一周的考试安排，请及时关注")
                                            },
                                            leadingContent = {
                                                Icon(painterResource(Drawables.info),null)
                                            }
                                        )
                                    }
                                    items(list.size, key = { it }) { index ->
                                        val item = list[index]
                                        CardListItem(
                                            headlineContent = { Text(item.title) },
                                            overlineContent = { Text(item.date) },
                                            leadingContent = { Text((index+1).toString()) },
                                            modifier = Modifier.clickable {
                                                scope.launch {
                                                    val link = if (isValidWebUrl(item.link)) {
                                                        item.link
                                                    } else {
                                                        Constant.XC_ACADEMIC_URL + item.link
                                                    }
                                                    Starter.startWebUrlInner(link, item.title)
                                                }
                                            },
                                        )
                                    }
                                    item { InnerPaddingHeight(innerPadding,false) }
                                    item { PaddingForPageControllerButton() }
                                }
                                PageController(
                                    listState,
                                    page,
                                    onNextPage = { page = it },
                                    onPreviousPage = { page = it },
                                    paddingSafely = true,
                                    modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val examNoticePattern = Regex("""(?:考试|补考|缓考)(?:安排|时间|地点|调整|延期|改期|取消|的?(?:补充)?通知)""")

fun isHefeiExamNotice(title: String): Boolean =
    examNoticePattern.containsMatchIn(title.filterNot { it.isWhitespace() || it == '\u200B' })

@Composable
private fun HefeiExamNotices(innerPadding: PaddingValues) {
    val holder = remember { UiStateHolder<AcademicNewsList>() }
    val state by holder.state.collectAsState()
    var page by remember { mutableIntStateOf(1) }
    var totalPages by remember { mutableIntStateOf(1) }
    val refresh: suspend () -> Unit = {
        NewsRepository.getAcademic(AcademicNewsType.TEACHING, totalPages, page, holder)
        (holder.state.value as? NetworkUiState.Success)?.data?.let { totalPages = it.totalPage }
    }
    LaunchedEffect(page) { refresh() }

    CommonNetworkScreen(state, onReload = refresh) {
        val notices = (state as NetworkUiState.Success).data.news.filter { isHefeiExamNotice(it.title) }
        LazyColumn(state = rememberLazyListState()) {
            item { InnerPaddingHeight(innerPadding, true) }
            if (notices.isEmpty()) {
                item { CardListItem(headlineContent = { Text("本页没有考试通知") }) }
            }
            items(notices.size) { index ->
                val notice = notices[index]
                CardListItem(
                    headlineContent = { Text(notice.title) },
                    overlineContent = { Text(notice.date) },
                    modifier = Modifier.clickable { Starter.startWebUrlOuter(notice.link) },
                )
            }
            item {
                Row {
                    TextButton(onClick = { page-- }, enabled = page > 1) { Text("上一页") }
                    TextButton(onClick = { page++ }, enabled = page < totalPages) { Text("下一页") }
                }
            }
            item { InnerPaddingHeight(innerPadding, false) }
        }
    }
}
