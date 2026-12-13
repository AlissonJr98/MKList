package io.github.alissonjr98.mklist.data.reminder

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.alissonjr98.mklist.domain.repository.ReminderScheduler
import io.github.alissonjr98.mklist.domain.repository.TimeProvider
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkManagerReminderScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val timeProvider: TimeProvider
) : ReminderScheduler {

    override fun scheduleReminder(listId: Long, triggerAtEpochMs: Long) {
        val delayMs = (triggerAtEpochMs - timeProvider.nowEpochMs()).coerceAtLeast(0L)
        val inputData = Data.Builder()
            .putLong(ListReminderWorker.KEY_LIST_ID, listId)
            .build()

        val request = OneTimeWorkRequestBuilder<ListReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(inputData)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueWorkName(listId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    override fun cancelReminder(listId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName(listId))
    }

    private fun uniqueWorkName(listId: Long): String = "mklist_reminder_$listId"
}
