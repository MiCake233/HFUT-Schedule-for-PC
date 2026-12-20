package com.hfut.schedule.ui.screen.home

import com.xah.common.logic.model.CampusRegion
import com.hfut.schedule.logic.util.helper.getCampusRegion
import com.hfut.schedule.network.api.model.response.json.holiday.Holiday
import com.hfut.schedule.network.api.model.response.json.holiday.HolidayResponse
import com.hfut.schedule.logic.network.repo.UniAppRepository
import com.xah.common.logic.state.NetworkUiState
import com.hfut.schedule.logic.util.parse.SemesterParser
import com.hfut.schedule.logic.util.storage.file.LargeStringDataManager
import com.hfut.schedule.logic.util.storage.kv.DataStoreManager
import com.hfut.schedule.logic.util.storage.kv.SharedPrefs.prefs
import com.hfut.schedule.logic.util.sys.datetime.DateTimeManager
import com.hfut.schedule.logic.util.sys.showToast
import com.hfut.schedule.network.api.model.Constant
import com.hfut.schedule.network.core.GsonInstance
import com.hfut.schedule.ui.model.choice.GradeAutoCheckMode
import com.hfut.schedule.ui.screen.home.cube.sub.getElectricFromHuiXin
import com.hfut.schedule.ui.screen.home.cube.sub.getWebInfoFromHuiXin
import com.hfut.schedule.ui.screen.home.focus.funiction.initCardNetwork
import com.hfut.schedule.ui.util.state.GlobalEventHolder
import com.hfut.schedule.ui.util.state.GlobalUiStateHolder
import com.hfut.schedule.viewmodel.network.NetWorkViewModel
import com.xah.common.logic.util.EMPTY_STRING

import com.xah.common.logic.util.LogUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

suspend fun getJxglstuCookie(): String? = getStorageJxglstuCookie(GlobalUiStateHolder.webVpn)

suspend fun getWxAuth() : String? {
    val wx = DataStoreManager.wxAuth.first()
    if(!wx.contains("Bearer")) {
        return null
    }
    return wx
}

suspend fun getStorageJxglstuCookie(isWebVpn: Boolean): String? =
    if (isWebVpn) {
        DataStoreManager.webVpnCookies.first()
            .takeIf { it.isNotBlank() }
            ?.let { Constant.WEBVPN_COOKIE_HEADER + it }
    } else {
        prefs.getString("redirect", EMPTY_STRING)?.takeIf { it.isNotBlank() }
    }

// 应用冷启动主界面时的网络请求
suspend fun initNetworkRefresh(vm : NetWorkViewModel, ifSaved : Boolean) = withContext(Dispatchers.IO) {
    try {
        val communityToken = prefs.getString("TOKEN",EMPTY_STRING)
        val jxglstuCookie = getStorageJxglstuCookie(isWebVpn = false)
        val showToday = DataStoreManager.enableShowFocusToday.first()
        val showEle = DataStoreManager.enableShowFocusElectric.first()
        val showWeb = DataStoreManager.enableShowFocusSchoolNet.first()
        val showCard = DataStoreManager.enableShowFocusSchoolCard.first()

        val webVpnCookie = getStorageJxglstuCookie(isWebVpn = true)
        val uniAppJwt = DataStoreManager.uniAppJwt.first()
        // 刷新个人接口
        launch { vm.getMyApi() }
        // 按当前模式优先尝试，仅使用已有的会话。
        launch checkLogin@ {
            val preferredWebVpn = GlobalUiStateHolder.webVpn
            for (useWebVpn in listOf(preferredWebVpn, !preferredWebVpn)) {
                val cookie = (if (useWebVpn) webVpnCookie else jxglstuCookie) ?: continue
                if (GlobalUiStateHolder.webVpn != useWebVpn) {
                    if (useWebVpn) GlobalUiStateHolder.turnOnWebVpn() else GlobalUiStateHolder.turnOffWebVpn()
                }
                val source = if (useWebVpn) "WebVPN 教务系统" else "教务系统"
                GlobalUiStateHolder.focusRefreshProgressFlow.tryEmit(
                    Pair("正在检查${source}登录状态", "请稍候")
                )
                vm.getStudentId(cookie)
                val studentId = (vm.studentId.state.value as? NetworkUiState.Success)?.data ?: continue
                try {
                    launch { vm.getExamJXGLSTU(cookie) }
                    launch { vm.getAccount(cookie) }
                    vm.getBizTypeId(cookie, studentId)
                    if (!ifSaved) updateCourses(vm)
                } finally {
                    GlobalUiStateHolder.focusRefreshProgressFlow.tryEmit(null)
                }
                return@checkLogin
            }
            if (GlobalUiStateHolder.webVpn != preferredWebVpn) {
                if (preferredWebVpn) GlobalUiStateHolder.turnOnWebVpn() else GlobalUiStateHolder.turnOffWebVpn()
            }
            GlobalUiStateHolder.focusRefreshProgressFlow.tryEmit(null)
        }
        // 更新社区
        communityToken?.let {
            launch { vm.getCoursesFromCommunity(it) }
            launch { vm.getFriends(it) }
            if(showToday) {
                launch {
                    vm.todayFormCommunityResponse.clear()
                    vm.getToday(communityToken)
                }
            }
        }
        // 更新合工大教务课表与考试，并检查登录状态并刷新
        launch {
            UniAppRepository.updateCourses(uniAppJwt)
        }
        launch {
            UniAppRepository.updateExams(uniAppJwt)
        }
        launch {
            val enableShowFocusGrade = when(DataStoreManager.enableShowFocusGrade.first()) {
                GradeAutoCheckMode.ONLY_VACATION.code -> DateTimeManager.isInVacation()
                GradeAutoCheckMode.ALWAYS.code -> true
                else -> false
            }
            if(!enableShowFocusGrade) {
                return@launch
            }
            var nowCount = (vm.uniAppGradesResp.state.first() as? NetworkUiState.Success)?.data?.flatMap { it.value }?.size
            if(nowCount == null) {
                // 未加载成绩
                vm.getUniAppGrades(uniAppJwt)
                nowCount = (vm.uniAppGradesResp.state.first() as? NetworkUiState.Success)?.data?.flatMap { it.value }?.size
            }
            if(nowCount == null) {
                return@launch
            }
            val originalCount = DataStoreManager.uniAppGradeCount.first()
            if(originalCount < 0) {
                // 未初始化
                DataStoreManager.saveUniAppGradeCount(nowCount)
            } else {
                // 比对数量是否一致
                if(originalCount == nowCount) {
                    GlobalEventHolder.gradeCountCheckCallback.emit(0)
                } else {
                    GlobalEventHolder.gradeCountCheckCallback.emit(nowCount - originalCount)
                    DataStoreManager.saveUniAppGradeCount(nowCount)
                }
            }
        }
        // 检查更新
        launch {
            vm.giteeUpdatesResp.clear()
            vm.getUpdate()
        }
        // 更新聚焦卡片
        if(showWeb && getCampusRegion() == CampusRegion.XUANCHENG)
            launch { getWebInfoFromHuiXin(vm) }
        if(showEle)
            launch { getElectricFromHuiXin(vm) }
        if(showCard)
            launch { initCardNetwork(vm) }
        launch {
            val showWeather = DataStoreManager.enableShowFocusWeatherWarn.first()
            val state = vm.weatherWarningData.state.first() // 只发送一次请求 API有次数限制
            if(showWeather && state  !is NetworkUiState.Success) {
                vm.getWeatherWarn(getCampusRegion())
            }
        }
        // 更新节假日信息
        if(DateTimeManager.Date_yyyy != getHolidayYear()) {
            launch { vm.downloadHoliday() }
        }
        launch {
            if(vm.wxPersonInfoResponse.state.first() is NetworkUiState.Success) {
                return@launch
            }
            // 检查指尖工大是否失效
            val auth = DataStoreManager.wxAuth.first()
            if(auth.contains("Bearer")) {
                vm.wxGetPersonInfo(auth)
                val bean = (vm.wxPersonInfoResponse.state.value as? NetworkUiState.Success)?.data
                if(bean == null) {
                    // 重新登陆
                    val newAuth = refreshWxAuth(vm) ?: return@launch
                    showToast("已登录指尖工大平台")
                    vm.wxGetPersonInfo(newAuth)
                }
                // 仍有效
            } else {
                // 第一次登陆
                val newAuth = refreshWxAuth(vm) ?: return@launch
                showToast("首次登录指尖工大平台成功")
                vm.wxGetPersonInfo(newAuth)
            }
        }
    }  catch (e : Exception) {
        LogUtil.error(e)
        GlobalUiStateHolder.focusRefreshProgressFlow.tryEmit(null)
    }
}


private suspend fun refreshWxAuth(vm: NetWorkViewModel) : String? = withContext(Dispatchers.IO) {
    vm.wxLoginResponse.clear()
    vm.wxLogin()
    when(vm.wxLoginResponse.state.first()) {
        is NetworkUiState.Success<*> ->  return@withContext DataStoreManager.wxAuth.first()
        else -> return@withContext null
    }
}

//更新教务课表与课程汇总
suspend fun updateCourses(vm: NetWorkViewModel) = withContext(Dispatchers.IO) {
    val cookie = getJxglstuCookie() ?: return@withContext

    if(vm.studentId.state.first() !is NetworkUiState.Success) {
        vm.getStudentId(cookie)
    }
    val studentId = (vm.studentId.state.value as? NetworkUiState.Success)?.data ?: return@withContext
    if(vm.bizTypeIdResponse.state.first() !is NetworkUiState.Success) {
        vm.getBizTypeId(cookie,studentId)
    }
    val bizTypeId = (vm.bizTypeIdResponse.state.value as? NetworkUiState.Success)?.data ?: return@withContext
    vm.getLessonIds(cookie, studentId = studentId, bizTypeId = bizTypeId)
    val lessonResponse = (vm.lessonIds.state.value as? NetworkUiState.Success)?.data ?: return@withContext
    vm.getLessonTimes(cookie,lessonResponse.timeTableLayoutId)
    vm.getDatum(cookie,lessonResponse.lessonIds)
    val datum = (vm.datumData.state.value as? NetworkUiState.Success)?.data ?: return@withContext
    LargeStringDataManager.save(LargeStringDataManager.getJxglstuDatumKey(SemesterParser.getSemester()),datum)
}

private fun getHoliday() : HolidayResponse? {
    val json = prefs.getString("HOLIDAY",null)
    return try {
        GsonInstance.fromJson(json, HolidayResponse::class.java)
    } catch (e : Exception) {
        LogUtil.error(e)
        null
    }
}

fun getHolidayYear() : String? = getHoliday()?.year

fun getHolidays() : List<Holiday> = getHoliday()?.days ?: emptyList()


