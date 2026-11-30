package com.jinatra.wend.planner

import com.jinatra.wend.data.ActivityTemplate
import com.jinatra.wend.data.Recurrence
import com.jinatra.wend.data.RoutineDraft
import com.jinatra.wend.engine.Block
import com.jinatra.wend.engine.Kind
import com.jinatra.wend.engine.Minute
import com.jinatra.wend.engine.Priority
import com.jinatra.wend.engine.Window
import com.jinatra.wend.engine.WindowBound
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.UUID

data class StarterWords(val workday: String, val weekend: String, val morning: String, val focus: String, val personal: String, val meal: String, val movement: String, val wind: String, val careCategory: String, val focusCategory: String, val restCategory: String)

fun parseTime(text: String): Int? = runCatching {
    if (!text.matches(Regex("[0-9]{1,2}:[0-9]{2}"))) return null
    LocalTime.parse(text.padStart(5, '0')).let { it.hour * 60 + it.minute }
}.getOrNull()

internal fun starterRoutines(wake: Int, bedtime: Int, words: StarterWords): List<RoutineDraft> {
    val morningStart = (wake + 4) / 5 * 5
    fun routine(workday: Boolean): RoutineDraft {
        fun activity(title: String, kind: Kind, at: Int, duration: Int, minimum: Int, priority: Priority, category: String, icon: String, window: Window? = null) = ActivityTemplate(
            Block(UUID.randomUUID().toString(), title, kind, Minute(at.coerceIn(0, 2880 - duration)), Minute(at.coerceIn(0, 2880 - duration) + duration), duration, minimum, priority, window),
            category,
            icon,
        )
        return RoutineDraft(
            UUID.randomUUID().toString(),
            if (workday) words.workday else words.weekend,
            if (workday) "workday" else "weekend",
            Recurrence.Weekdays(if (workday) DayOfWeek.entries.take(5).toSet() else setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)),
            listOf(
                activity(words.morning, Kind.FLEXIBLE, morningStart, 30, 15, Priority.NORMAL, words.careCategory, "home"),
                activity(if (workday) words.focus else words.personal, Kind.FLEXIBLE, morningStart + 90, if (workday) 90 else 45, 30, Priority.HIGH, words.focusCategory, "work"),
                activity(words.meal, Kind.FLEXIBLE, morningStart + 300, 30, 15, Priority.HIGH, words.careCategory, "meal"),
                activity(words.movement, Kind.OPTIONAL, morningStart + 600, 30, 10, Priority.LOW, words.careCategory, "movement"),
                activity(words.wind, Kind.FLEXIBLE, bedtime - 20, 20, 10, Priority.NORMAL, words.restCategory, "rest", Window(WindowBound.BeforeBedtime(60), WindowBound.BeforeBedtime(0))),
            ),
        )
    }
    return listOf(routine(true), routine(false))
}
