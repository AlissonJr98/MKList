package io.github.alissonjr98.mklist.domain.repository

interface ReminderScheduler {
    fun scheduleReminder(listId: Long, triggerAtEpochMs: Long)
    fun cancelReminder(listId: Long)
}
