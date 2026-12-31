package com.hfut.schedule.desktop

import com.hfut.schedule.logic.network.repo.UniAppScheduleSession
import com.hfut.schedule.logic.util.storage.file.FileStorage
import com.hfut.schedule.logic.util.storage.file.LargeStringDataManager
import com.hfut.schedule.logic.util.storage.file.LargeStringDataStore
import com.hfut.schedule.logic.util.sys.getJxglstuCourseSchedule
import com.hfut.schedule.ui.screen.home.search.function.jxglstu.exam.getExamFromCache
import com.hfut.schedule.ui.screen.home.search.function.jxglstu.exam.isHefeiExamNotice
import com.hfut.schedule.ui.screen.home.search.function.jxglstu.exam.isValidDateTime
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.time.LocalDateTime

class DesktopScheduleTest {
    @Test
    fun hefeiNoticesIncludeMakeupsAndLanguageExams() {
        assertTrue(isHefeiExamNotice("关于2026-2027学年第一学期第19周考试安排的通知"))
        assertTrue(isHefeiExamNotice("关于2025-2026学年第一学期补考安排的通知"))
        assertTrue(isHefeiExamNotice("关于2026年下半年全国大学英语四、六级考试的通知"))
        assertTrue(isHefeiExamNotice("关于缓考 时间调整的通知"))
        assertFalse(isHefeiExamNotice("关于全国大学英语四、六级考试封闭教学楼的通知"))
        assertFalse(isHefeiExamNotice("关于第二学期本科生选课的通知"))
    }

    @Test
    fun oneInvalidCourseDoesNotTruncateTheSchedule() = runBlocking {
        val data = """
            {"result":{"lessonList":[{"id":"7","courseName":"高数"}],"scheduleList":[
                {"lessonId":7,"date":"2026-12-29","startTime":800,"endTime":945,"personName":" 李 "},
                {"lessonId":7,"date":"2026-12-29","startTime":800,"endTime":945,"personName":"王"},
                {"lessonId":7,"date":"","startTime":800,"endTime":945},
                {"lessonId":7,"date":"2026-02-30","startTime":800,"endTime":945},
                {"lessonId":7,"date":"2026-12-30","startTime":860,"endTime":945},
                {"lessonId":7,"date":"2026-12-30","startTime":930,"endTime":800},
                {"lessonId":8,"date":"2026-12-31","startTime":1000,"endTime":1145}
            ]}}
        """.trimIndent()
        val courses = getJxglstuCourseSchedule(data)
        assertEquals(listOf("高数", "8"), courses.map { it.courseName })
        assertEquals("李, 王", courses.first().teacher)
        assertEquals(31, courses.last().time.start.day)
        assertEquals(10, courses.last().time.start.hour)
    }

    @Test
    fun examCacheIsReadOnlyAndMergesBothSourcesAroundBadRows() = runBlocking {
        val storage = object : FileStorage<String> {
            override suspend fun save(key: String, content: String): Unit = error("Unexpected write")
            override suspend fun delete(key: String): Boolean = error("Unexpected delete")
            override suspend fun read(key: String): String? = when (key) {
                LargeStringDataManager.EXAM -> """
                    <table><tbody>
                        <tr><td>高数</td><td>2027-01-12 08:00~10:00</td><td>翠一 101</td></tr>
                        <tr><td colspan="3">考试说明</td></tr>
                        <tr><td>无效日期</td><td>2027-02-29 08:00~10:00</td><td>123</td></tr>
                        <tr><td>英语</td><td>2027-01-11 14:00～16:00</td></tr>
                    </tbody></table>
                """.trimIndent()
                LargeStringDataManager.UNI_APP_EXAMS -> """
                    {"data":[
                        {"courseNameZh":"高数","examDate":"2027-01-12","startTime":800,"endTime":1000,"examType":{"nameZh":"期末"}},
                        {"courseNameZh":"错时","examDate":"2027-01-12","startTime":890,"endTime":1000},
                        {"courseNameZh":"物理","examDate":"2027-01-13","startTime":930,"endTime":1130}
                    ]}
                """.trimIndent()
                else -> null
            }
        }
        val exams = getExamFromCache(storage)
        assertEquals(listOf("英语", "高数", "物理"), exams.map { it.name })
        assertEquals("翠一 101", exams[1].place)
        assertEquals("期末", exams[1].type)
        assertFalse(isValidDateTime("2027-01-13 10:00~09:00"))
        assertTrue(isValidDateTime("2028-02-29 09:00~10:00"))
    }

    @Test
    fun simultaneousRefreshesReuseTheNewSession() = runBlocking {
        var current = "expired"
        var logins = 0
        val session = UniAppScheduleSession({ current }) {
            logins++
            yield()
            current = "fresh"
            true
        }
        val refreshed = List(2) { async { session.refresh("expired") } }.awaitAll()
        assertEquals(listOf("fresh", "fresh"), refreshed)
        assertEquals(1, logins)
        assertNull(UniAppScheduleSession({ "expired" }) { false }.refresh("expired"))
        assertNull(UniAppScheduleSession({ "expired" }) { true }.refresh("expired"))
    }

    @Test
    fun lateSyncUsesActualMinutesAndDoesNotRepeatAcrossMidnight() {
        val sent = mutableListOf<String>()
        val queue = ReminderQueue { _, body -> sent.add(body) }
        val start = LocalDateTime.of(2027, 1, 1, 0, 3)
        val exams = listOf(ReminderItem("高数", "翠一", start, "考试"))
        queue.notifyDue(exams, start.minusMinutes(21), 20)
        queue.notifyDue(emptyList(), start.minusMinutes(20), 20)
        queue.notifyDue(exams, start.minusMinutes(5).plusSeconds(20), 20)
        queue.notifyDue(exams, start.minusMinutes(4), 20)
        queue.notifyDue(exams, start.minusMinutes(1), 20)
        assertEquals(listOf("00:03，翠一，5 分钟后开始"), sent)
    }

    @Test
    fun failedNotificationIsRetriedOnlyBeforeStart() {
        val messages = mutableListOf<String>()
        val queue = ReminderQueue { _, body ->
            messages.add(body)
            messages.size > 1
        }
        val start = LocalDateTime.of(2027, 1, 12, 8, 0)
        val course = listOf(ReminderItem("高数", null, start, "上课"))
        queue.notifyDue(course, start.minusMinutes(20), 20)
        queue.notifyDue(course, start.minusSeconds(10), 20)
        queue.notifyDue(course, start, 20)
        assertEquals(listOf("08:00，20 分钟后开始", "08:00，1 分钟后开始"), messages)
    }

    @Test
    fun timetableCacheKeysAreSeparateAndMovesInvalidateOldData() = runBlocking {
        val courses = LargeStringDataManager.getUniAppCoursesKey(12)
        val layout = LargeStringDataManager.getRestTableKey(12)
        assertNotEquals(courses, layout)
        val root = Files.createTempDirectory("hfut-schedules").toFile()
        try {
            val writer = LargeStringDataStore("data", root)
            writer.save(courses, "courses")
            writer.save(layout, "layout")
            writer.save("replacement", "new layout")
            val store = LargeStringDataStore("data", root)
            assertEquals("layout", store.read(layout))
            assertTrue(store.move("replacement", layout))
            assertEquals("new layout", store.read(layout))
            assertEquals("courses", store.read(courses))
            assertNull(store.read("replacement"))
        } finally {
            root.deleteRecursively()
        }
    }
}
