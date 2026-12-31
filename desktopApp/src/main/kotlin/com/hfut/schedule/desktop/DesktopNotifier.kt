package com.hfut.schedule.desktop

import com.hfut.schedule.logic.util.storage.kv.DataStoreManager
import com.hfut.schedule.logic.util.sys.DateTimeBean
import com.hfut.schedule.logic.util.sys.getJxglstuCourseSchedule
import com.hfut.schedule.ui.screen.home.calendar.common.examToCalendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** 桌面通知出口：由窗口层接到系统通知。 */
object DesktopNotifier {
    @Volatile
    var sink: ((title: String, message: String) -> Boolean)? = null

    fun send(title: String, message: String): Boolean =
        runCatching { sink?.invoke(title, message) == true }.getOrDefault(false)
}

internal data class ReminderItem(
    val title: String,
    val place: String?,
    val start: LocalDateTime,
    val type: String,
)

internal class ReminderQueue(private val send: (String, String) -> Boolean) {
    private data class Key(val type: String, val title: String, val start: LocalDateTime)

    private val notified = mutableSetOf<Key>()

    fun notifyDue(items: List<ReminderItem>, now: LocalDateTime, minutes: Int) {
        notified.removeAll { !it.start.isAfter(now) }
        val limit = now.plusMinutes(minutes.toLong())
        val currentMinute = now.truncatedTo(ChronoUnit.MINUTES)
        for (item in items) {
            if (!item.start.isAfter(now) || item.start.isAfter(limit)) continue
            val key = Key(item.type, item.title, item.start)
            if (key in notified) continue

            // 课程和考试精确到分钟，剩余不足一分钟也显示 1 分钟。
            val remaining = ChronoUnit.MINUTES.between(currentMinute, item.start)
            val body = buildString {
                append(item.start.toLocalTime().toString().take(5))
                item.place?.takeIf { it.isNotBlank() }?.let { append("，").append(it) }
                append("，").append(remaining).append(" 分钟后开始")
            }
            if (send("${item.type}提醒：${item.title}", body)) notified.add(key)
        }
    }
}

/** 每分钟重读本地课表与考试，主窗口隐藏后继续通过托盘提醒。 */
object DesktopReminders {
    private val queue = ReminderQueue(DesktopNotifier::send)
    private var courses: List<ReminderItem> = emptyList()

    fun start(scope: CoroutineScope) {
        scope.launch(Dispatchers.IO) {
            while (isActive) {
                runCatching { tick() }
                delay(60_000)
            }
        }
    }

    private suspend fun tick() {
        if (!DataStoreManager.enableLiveCourseReminder.first()) return
        val minutes = DataStoreManager.liveCourseReminderMinutes.first().coerceIn(1, 120)
        courses = runCatching {
            getJxglstuCourseSchedule()
                .filter { it.time.start.year > 2000 }
                .map { course ->
                    ReminderItem(course.courseName, course.place, toLocalDateTime(course.time.start), "上课")
                }
        }.getOrDefault(emptyList())

        val exams = runCatching {
            examToCalendar().mapNotNull { exam ->
                val day = exam.day ?: return@mapNotNull null
                val startTime = exam.startTime ?: return@mapNotNull null
                val title = exam.course ?: return@mapNotNull null
                val start = parseDateTime(day, startTime) ?: return@mapNotNull null
                ReminderItem(title, exam.place, start, "考试")
            }
        }.getOrDefault(emptyList())
        queue.notifyDue(courses + exams, LocalDateTime.now(), minutes)
    }

    private fun toLocalDateTime(bean: DateTimeBean): LocalDateTime =
        LocalDateTime.of(bean.year, bean.month, bean.day, bean.hour, bean.minute)

    private fun parseDateTime(date: String, time: String): LocalDateTime? = runCatching {
        val d = date.split("-").map { it.toInt() }
        val t = time.split(":").map { it.toInt() }
        if (d.size != 3 || t.size != 2) null else LocalDateTime.of(d[0], d[1], d[2], t[0], t[1])
    }.getOrNull()

    /** 今日课程，供设置页展示提醒状态 */
    fun todayCourses(): List<String> {
        val today = LocalDate.now()
        return courses.filter { it.start.toLocalDate() == today }
            .sortedBy { it.start }
            .map { "${it.start.toLocalTime().toString().take(5)} ${it.title}" }
    }
}
