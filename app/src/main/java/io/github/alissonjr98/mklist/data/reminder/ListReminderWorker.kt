package io.github.alissonjr98.mklist.data.reminder

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.github.alissonjr98.mklist.domain.repository.ShoppingListRepository
import kotlinx.coroutines.flow.first

@HiltWorker
class ListReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: ShoppingListRepository,
    private val notificationHelper: ReminderNotificationHelper
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val listId = inputData.getLong(KEY_LIST_ID, -1L)
        if (listId <= 0L) return Result.failure()

        val list = repository.getListById(listId) ?: return Result.success()
        if (list.isArchived) {
            repository.updateReminder(listId, null)
            return Result.success()
        }

        val items = repository.observeItemsForList(listId).first()
        val remaining = items.count { !it.isChecked }

        notificationHelper.showReminderNotification(
            listId = list.id,
            listName = list.name,
            remainingItemsCount = remaining
        )
        repository.updateReminder(listId, null)
        return Result.success()
    }

    companion object {
        const val KEY_LIST_ID = "key_list_id"
    }
}
