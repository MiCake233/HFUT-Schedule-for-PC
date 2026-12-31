package com.hfut.schedule.ui.screen.home.search.function.jxglstu.exam

import com.hfut.schedule.network.api.model.response.json.community.CommunityExamResponse
import com.hfut.schedule.network.api.model.response.json.community.CommunityExamArrangement
import com.hfut.schedule.network.api.model.response.json.uniapp.UniAppExamResponse
import com.hfut.schedule.logic.util.storage.file.FileStorage
import com.hfut.schedule.logic.util.storage.file.LargeStringDataManager
import com.hfut.schedule.logic.util.storage.kv.SharedPrefs.prefs
import com.hfut.schedule.network.api.model.response.html.JxglstuExam
import com.hfut.schedule.network.core.GsonInstance
import com.hfut.schedule.ui.screen.home.calendar.timetable.logic.parseJxglstuIntTime
import com.xah.common.logic.util.LogUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException

// 废弃
fun getExam() : List<CommunityExamArrangement> {
    val json = prefs.getString("Exam","")
    try {
        val result = GsonInstance.fromJson(json,CommunityExamResponse::class.java)
        val list = result.result.examArrangementList
        return list
    } catch (e:Exception) {
        LogUtil.error(e)
        return emptyList()
    }
}

//@SuppressLint("SuspiciousIndentation")
//fun getNewExam() : MutableList<examArrangementList> {
//    val json = prefs.getString("Exam","")
//    val AddExam = mutableListOf<examArrangementList>()
//    try {
//        val result = GsonInstance.fromJson(json,ExamResponse::class.java)
//        val list = result.result.examArrangementList
//        val date = DateTimeManager.Date_yyyy_MM_dd
//        val todaydate = date.substring(0, 4) + date.substring(5, 7) + date.substring(8, 10)
//
//
//        for (i in list.indices) {
//            val name = list[i].courseName
//            val place = list[i].place
//            val st = list[i].formatStartTime
//            val get = list[i].formatEndTime
//            //判断考完试不显示信息
//            val examdate = (get?.substring(0,4)+ get?.substring(5, 7) ) + get?.substring(8, 10)
//            if(examdate.toInt() >= todaydate.toInt())
//                AddExam.add(examArrangementList(name,place,st,get))
//        }
//        return AddExam
//    } catch (e : Exception) {
//        return AddExam
//    }
//}



suspend fun getExamFromCache(storage: FileStorage<String> = LargeStringDataManager): List<JxglstuExam> =
    withContext(Dispatchers.IO) {
        suspend fun readExams(key: String, parse: (String) -> List<JxglstuExam>): List<JxglstuExam> {
            return try {
                storage.read(key)?.let(parse).orEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LogUtil.error(e)
                emptyList()
            }
        }

        val jxglstu = readExams(LargeStringDataManager.EXAM, ::parseExamTable)
        val uniApp = readExams(LargeStringDataManager.UNI_APP_EXAMS, ::parseUniAppExams)
        (jxglstu + uniApp).groupBy { it.name to it.dateTime }
            .map { (_, entries) ->
                entries.first().copy(
                    place = entries.firstNotNullOfOrNull { it.place?.takeIf(String::isNotBlank) },
                    type = entries.firstNotNullOfOrNull { it.type?.takeIf(String::isNotBlank) }
                )
            }
            .sortedBy { it.dateTime }
    }

// 读取本地缓存时只解析，避免把旧快照写回刚更新的考试文件。
fun parseExamTable(html: String): List<JxglstuExam> {
    val doc = Jsoup.parse(html)
    require(doc.selectFirst("tbody") != null) { "未找到考试表格" }
    return doc.select("tbody tr").mapNotNull { row ->
        val cells = row.select("td")
        val name = cells.getOrNull(0)?.text()?.takeIf(String::isNotBlank) ?: return@mapNotNull null
        val time = cells.getOrNull(1)?.text()?.replace('～', '~') ?: return@mapNotNull null
        if (!isValidDateTime(time)) return@mapNotNull null
        JxglstuExam(name, time, cells.getOrNull(2)?.text()?.takeIf(String::isNotBlank))
    }.sortedBy { it.dateTime }
}

fun parseUniAppExams(json: String): List<JxglstuExam> {
    val exams = requireNotNull(GsonInstance.fromJson(json, UniAppExamResponse::class.java)?.data)
    return exams.filterNotNull().mapNotNull { exam ->
        val name = exam.courseNameZh.orEmpty().trim().takeIf(String::isNotEmpty) ?: return@mapNotNull null
        val start = parseJxglstuIntTime(exam.startTime)
        val end = parseJxglstuIntTime(exam.endTime)
        val time = "${exam.examDate} $start~$end"
        if (!isValidDateTime(time)) return@mapNotNull null
        JxglstuExam(
            name = name,
            dateTime = time,
            place = exam.place?.trim()?.substringAfterLast(' ')?.takeIf(String::isNotBlank),
            type = exam.examType?.nameZh
        )
    }
}

private val examTimePattern = Regex("""(\d{4}-\d{2}-\d{2}) (\d{2}:\d{2})~(\d{2}:\d{2})""")

fun isValidDateTime(str: String): Boolean {
    val (date, start, end) = examTimePattern.matchEntire(str)?.destructured ?: return false
    return try {
        LocalDate.parse(date)
        LocalTime.parse(start) < LocalTime.parse(end)
    } catch (_: DateTimeParseException) {
        false
    }
}
