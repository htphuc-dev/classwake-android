package com.example.domain

object AlarmSessionSummary {
    fun format(group: SessionGroup): String {
        val lines = group.occurrences.sortedWith(compareBy({ it.startMinutes }, { it.sourceId })).map { lesson ->
            val location = listOf(lesson.room, lesson.campusName)
                .filter { it.isNotBlank() }.distinct().joinToString(" – ")
            listOf("${lesson.startTime}–${lesson.endTime}", lesson.subject, location)
                .filter { it.isNotBlank() }.joinToString(" • ")
        }
        val first = lines.firstOrNull().orEmpty()
        return if (lines.size <= 1) first else first + "\n" + lines.joinToString("\n")
    }
}