package io.github.alissonjr98.mklist.domain.repository

import kotlinx.coroutines.flow.StateFlow

sealed interface CoupleInviteResult {
    data class Success(val inviteCode: String, val cloudId: String) : CoupleInviteResult
    data object NotSignedIn : CoupleInviteResult
    data class Error(val message: String?) : CoupleInviteResult
}

sealed interface JoinCoupleResult {
    data class Success(val localListId: Long, val listName: String) : JoinCoupleResult
    data object NotSignedIn : JoinCoupleResult
    data object InvalidOrExpiredCode : JoinCoupleResult
    data class Error(val message: String?) : JoinCoupleResult
}

interface CloudSyncRepository {
    val isSyncing: StateFlow<Boolean>
    fun startObservingUserLists()
    fun stopObserving()
    fun startObservingListItems(localListId: Long)
    fun stopObservingListItems()

    suspend fun enableCoupleMode(localListId: Long): CoupleInviteResult
    suspend fun joinByInviteCode(rawCode: String): JoinCoupleResult
    suspend fun syncAllLocalListsToCloud(): Int

    fun pushListChangesAsync(localListId: Long)
    fun pushItemUpsertAsync(localListId: Long, localItemId: Long)
    fun pushItemDeleteAsync(cloudListId: String?, cloudItemId: String?)
}
