package io.github.alissonjr98.mklist.data.firebase

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import io.github.alissonjr98.mklist.data.local.db.dao.ShoppingItemDao
import io.github.alissonjr98.mklist.data.local.db.dao.ShoppingListDao
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingItemEntity
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingListEntity
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.repository.AuthRepository
import io.github.alissonjr98.mklist.domain.repository.CloudSyncRepository
import io.github.alissonjr98.mklist.domain.repository.CoupleInviteResult
import io.github.alissonjr98.mklist.domain.repository.JoinCoupleResult
import io.github.alissonjr98.mklist.domain.repository.WidgetRefresher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Motor de sincronizacao em tempo real (Cloud Firestore <-> Room) para backup na nuvem
 * e Modo Casal ao vivo com codigo de convite de 6 caracteres.
 */
@Singleton
class FirestoreCloudSyncManager @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val authRepository: AuthRepository,
    private val listDao: ShoppingListDao,
    private val itemDao: ShoppingItemDao,
    private val widgetRefresher: WidgetRefresher
) : CloudSyncRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _isSyncing = MutableStateFlow(false)
    override val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private var listsListener: ListenerRegistration? = null
    private var activeItemsListener: ListenerRegistration? = null
    private var activeObservedListId: Long? = null

    init {
        // Inicia ou encerra a sincronizacao automaticamente conforme o estado de login
        scope.launch {
            authRepository.currentUser.collect { user ->
                if (user != null) {
                    startObservingUserLists()
                } else {
                    stopObserving()
                }
            }
        }
    }

    override fun startObservingUserLists() {
        val user = authRepository.currentUser.value ?: return
        listsListener?.remove()
        listsListener = firestore.collection(COLLECTION_LISTS)
            .whereArrayContains("memberUids", user.uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                scope.launch {
                    for (doc in snapshot.documents) {
                        mergeRemoteListIntoRoom(doc)
                    }
                    widgetRefresher.refreshWidgets()
                }
            }
    }

    override fun stopObserving() {
        listsListener?.remove()
        listsListener = null
        stopObservingListItems()
    }

    override fun startObservingListItems(localListId: Long) {
        val user = authRepository.currentUser.value ?: return
        if (activeObservedListId == localListId && activeItemsListener != null) return

        stopObservingListItems()
        activeObservedListId = localListId

        scope.launch {
            val localList = listDao.getById(localListId) ?: return@launch
            val cloudId = localList.cloudId ?: return@launch
            if (authRepository.currentUser.value?.uid != user.uid) return@launch

            activeItemsListener = firestore.collection(COLLECTION_LISTS)
                .document(cloudId)
                .collection(SUBCOLLECTION_ITEMS)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    scope.launch {
                        mergeRemoteItemsIntoRoom(localListId, snapshot.documents)
                        widgetRefresher.refreshWidgets()
                    }
                }
        }
    }

    override fun stopObservingListItems() {
        activeItemsListener?.remove()
        activeItemsListener = null
        activeObservedListId = null
    }

    override suspend fun enableCoupleMode(localListId: Long): CoupleInviteResult {
        val user = authRepository.currentUser.value ?: return CoupleInviteResult.NotSignedIn
        val localList = listDao.getById(localListId)
            ?: return CoupleInviteResult.Error("Lista não encontrada.")

        _isSyncing.value = true
        return try {
            val now = System.currentTimeMillis()
            val cloudId = localList.cloudId ?: UUID.randomUUID().toString()
            val inviteCode = localList.inviteCode?.takeIf { it.length == 6 } ?: generateInviteCode()

            val listRef = firestore.collection(COLLECTION_LISTS).document(cloudId)
            val existingSnap = runCatching { listRef.get().await() }.getOrNull()

            if (existingSnap == null || !existingSnap.exists()) {
                val payload = mapOf(
                    "ownerUid" to user.uid,
                    "memberUids" to listOf(user.uid),
                    "memberNames" to mapOf(user.uid to user.shortName),
                    "name" to localList.name.take(80),
                    "supermarketName" to localList.supermarketName,
                    "shoppingDateEpochMs" to localList.shoppingDateEpochMs,
                    "budgetCents" to localList.budgetCents,
                    "discountCents" to localList.discountCents,
                    "isArchived" to localList.isArchived,
                    "inviteCode" to inviteCode,
                    "updatedAtEpochMs" to now,
                    "updatedByUid" to user.uid,
                    "updatedByName" to user.shortName
                )
                listRef.set(payload).await()
            } else {
                listRef.update(
                    mapOf(
                        "inviteCode" to inviteCode,
                        "updatedAtEpochMs" to now,
                        "updatedByUid" to user.uid,
                        "updatedByName" to user.shortName
                    )
                ).await()
            }

            // Registra o codigo de convite em list_invites/{inviteCode} (valido por 30 dias)
            val invitePayload = mapOf(
                "listId" to cloudId,
                "ownerUid" to user.uid,
                "listName" to localList.name.take(80),
                "createdAtEpochMs" to now,
                "expiresAtEpochMs" to (now + INVITE_TTL_MS)
            )
            firestore.collection(COLLECTION_INVITES).document(inviteCode).set(invitePayload).await()

            // Envia todos os itens locais da lista para a nuvem
            val localItems = itemDao.getByListId(localListId)
            for (item in localItems) {
                uploadSingleItem(cloudId, item, user.uid, user.shortName)
            }

            listDao.updateCloudMetadata(
                listId = localListId,
                cloudId = cloudId,
                inviteCode = inviteCode,
                isShared = true,
                membersSummary = localList.membersSummary.ifBlank { user.shortName },
                updatedAt = now
            )

            startObservingListItems(localListId)
            CoupleInviteResult.Success(inviteCode = inviteCode, cloudId = cloudId)
        } catch (t: Throwable) {
            CoupleInviteResult.Error(t.localizedMessage)
        } finally {
            _isSyncing.value = false
        }
    }

    override suspend fun joinByInviteCode(rawCode: String): JoinCoupleResult {
        val user = authRepository.currentUser.value ?: return JoinCoupleResult.NotSignedIn
        val code = rawCode.uppercase().filter { it.isLetterOrDigit() }
        if (code.length != 6) return JoinCoupleResult.InvalidOrExpiredCode

        _isSyncing.value = true
        return try {
            val inviteSnap = firestore.collection(COLLECTION_INVITES).document(code).get().await()
            if (!inviteSnap.exists()) return JoinCoupleResult.InvalidOrExpiredCode

            val expiresAt = inviteSnap.getLong("expiresAtEpochMs") ?: 0L
            if (expiresAt > 0L && System.currentTimeMillis() > expiresAt) {
                return JoinCoupleResult.InvalidOrExpiredCode
            }

            val cloudId = inviteSnap.getString("listId") ?: return JoinCoupleResult.InvalidOrExpiredCode
            val listRef = firestore.collection(COLLECTION_LISTS).document(cloudId)
            val now = System.currentTimeMillis()

            // Adiciona somente o proprio UID + nome (validado pelas firestore.rules!)
            listRef.update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(user.uid),
                    "memberNames.${user.uid}" to user.shortName,
                    "updatedAtEpochMs" to now,
                    "updatedByUid" to user.uid,
                    "updatedByName" to user.shortName
                )
            ).await()

            val listSnap = listRef.get().await()
            val localListId = mergeRemoteListIntoRoom(listSnap)
                ?: return JoinCoupleResult.Error("Não foi possível carregar a lista compartilhada.")

            val remoteItems = listRef.collection(SUBCOLLECTION_ITEMS).get().await().documents
            mergeRemoteItemsIntoRoom(localListId, remoteItems)
            widgetRefresher.refreshWidgets()

            JoinCoupleResult.Success(
                localListId = localListId,
                listName = listSnap.getString("name") ?: "Lista compartilhada"
            )
        } catch (t: Throwable) {
            JoinCoupleResult.Error(t.localizedMessage)
        } finally {
            _isSyncing.value = false
        }
    }

    override suspend fun syncAllLocalListsToCloud(): Int {
        val user = authRepository.currentUser.value ?: return 0
        _isSyncing.value = true
        return try {
            val allLists = listDao.getAllListsWithItems()
            var synced = 0
            val now = System.currentTimeMillis()
            for (entry in allLists) {
                val list = entry.list
                val cloudId = list.cloudId ?: UUID.randomUUID().toString()
                val listRef = firestore.collection(COLLECTION_LISTS).document(cloudId)
                val existing = runCatching { listRef.get().await() }.getOrNull()
                if (existing == null || !existing.exists()) {
                    listRef.set(
                        mapOf(
                            "ownerUid" to user.uid,
                            "memberUids" to listOf(user.uid),
                            "memberNames" to mapOf(user.uid to user.shortName),
                            "name" to list.name.take(80),
                            "supermarketName" to list.supermarketName,
                            "shoppingDateEpochMs" to list.shoppingDateEpochMs,
                            "budgetCents" to list.budgetCents,
                            "discountCents" to list.discountCents,
                            "isArchived" to list.isArchived,
                            "inviteCode" to list.inviteCode,
                            "updatedAtEpochMs" to now,
                            "updatedByUid" to user.uid,
                            "updatedByName" to user.shortName
                        )
                    ).await()
                    listDao.updateCloudMetadata(
                        listId = list.id,
                        cloudId = cloudId,
                        inviteCode = list.inviteCode,
                        isShared = list.isShared,
                        membersSummary = list.membersSummary.ifBlank { user.shortName },
                        updatedAt = now
                    )
                }
                for (item in entry.items) {
                    uploadSingleItem(cloudId, item, user.uid, user.shortName)
                }
                synced++
            }
            synced
        } catch (_: Throwable) {
            0
        } finally {
            _isSyncing.value = false
        }
    }

    override fun pushListChangesAsync(localListId: Long) {
        val user = authRepository.currentUser.value ?: return
        scope.launch {
            runCatching {
                val list = listDao.getById(localListId) ?: return@runCatching
                val cloudId = list.cloudId ?: return@runCatching
                val now = System.currentTimeMillis()
                firestore.collection(COLLECTION_LISTS)
                    .document(cloudId)
                    .update(
                        mapOf(
                            "name" to list.name.take(80),
                            "supermarketName" to list.supermarketName,
                            "shoppingDateEpochMs" to list.shoppingDateEpochMs,
                            "budgetCents" to list.budgetCents,
                            "discountCents" to list.discountCents,
                            "isArchived" to list.isArchived,
                            "updatedAtEpochMs" to now,
                            "updatedByUid" to user.uid,
                            "updatedByName" to user.shortName
                        )
                    )
                    .await()
            }
        }
    }

    override fun pushItemUpsertAsync(localListId: Long, localItemId: Long) {
        val user = authRepository.currentUser.value ?: return
        scope.launch {
            runCatching {
                val list = listDao.getById(localListId) ?: return@runCatching
                val cloudId = list.cloudId ?: return@runCatching
                val item = itemDao.getById(localItemId) ?: return@runCatching
                uploadSingleItem(cloudId, item, user.uid, user.shortName)
            }
        }
    }

    override fun pushItemDeleteAsync(cloudListId: String?, cloudItemId: String?) {
        if (cloudListId.isNullOrBlank() || cloudItemId.isNullOrBlank()) return
        if (authRepository.currentUser.value == null) return
        scope.launch {
            runCatching {
                firestore.collection(COLLECTION_LISTS)
                    .document(cloudListId)
                    .collection(SUBCOLLECTION_ITEMS)
                    .document(cloudItemId)
                    .delete()
                    .await()
            }
        }
    }

    private suspend fun uploadSingleItem(
        cloudListId: String,
        item: ShoppingItemEntity,
        uid: String,
        authorName: String
    ) {
        val cloudItemId = item.cloudItemId ?: UUID.randomUUID().toString()
        if (item.cloudItemId == null) {
            itemDao.updateCloudItemId(item.id, cloudItemId)
        }
        val now = System.currentTimeMillis()
        val payload = mapOf(
            "name" to item.name.take(120),
            "quantity" to item.quantity.coerceAtLeast(0.01),
            "unit" to item.unit.storageKey,
            "category" to item.category.storageKey,
            "estimatedPriceCents" to item.estimatedPriceCents,
            "note" to item.note.take(300),
            "isChecked" to item.isChecked,
            "sortOrder" to item.sortOrder,
            "addedByUid" to uid,
            "addedByName" to (item.addedByName ?: authorName).take(60),
            "updatedByUid" to uid,
            "updatedByName" to authorName.take(60),
            "checkedByName" to if (item.isChecked) (item.checkedByName ?: authorName).take(60) else null,
            "createdAtEpochMs" to item.createdAtEpochMs.coerceAtLeast(1L),
            "updatedAtEpochMs" to now
        )
        firestore.collection(COLLECTION_LISTS)
            .document(cloudListId)
            .collection(SUBCOLLECTION_ITEMS)
            .document(cloudItemId)
            .set(payload)
            .await()
    }

    private suspend fun mergeRemoteListIntoRoom(doc: DocumentSnapshot): Long? {
        val cloudId = doc.id
        val name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: return null
        val budgetCents = doc.getLong("budgetCents")
        val discountCents = doc.getLong("discountCents") ?: 0L
        val supermarketName = doc.getString("supermarketName")
        val shoppingDateEpochMs = doc.getLong("shoppingDateEpochMs")
        val isArchived = doc.getBoolean("isArchived") ?: false
        val inviteCode = doc.getString("inviteCode")
        val updatedAt = doc.getLong("updatedAtEpochMs") ?: System.currentTimeMillis()

        @Suppress("UNCHECKED_CAST")
        val memberUids = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
        @Suppress("UNCHECKED_CAST")
        val memberNamesMap = (doc.get("memberNames") as? Map<*, *>)
            ?.values
            ?.filterIsInstance<String>()
            ?.distinct()
            .orEmpty()
        val isShared = memberUids.size > 1 || !inviteCode.isNullOrBlank()
        val membersSummary = memberNamesMap.joinToString(" & ")

        val existing = listDao.getByCloudId(cloudId)
        return if (existing == null) {
            val nextSort = listDao.getMaxSortOrder() + 1
            listDao.insert(
                ShoppingListEntity(
                    name = name,
                    isArchived = isArchived,
                    sortOrder = nextSort,
                    budgetCents = budgetCents,
                    discountCents = discountCents,
                    supermarketName = supermarketName,
                    shoppingDateEpochMs = shoppingDateEpochMs,
                    cloudId = cloudId,
                    inviteCode = inviteCode,
                    isShared = isShared,
                    membersSummary = membersSummary,
                    createdAtEpochMs = updatedAt,
                    updatedAtEpochMs = updatedAt
                )
            )
        } else {
            listDao.applyCloudListUpdate(
                listId = existing.id,
                name = name,
                budgetCents = budgetCents,
                discountCents = discountCents,
                supermarketName = supermarketName,
                shoppingDateEpochMs = shoppingDateEpochMs,
                isArchived = isArchived,
                inviteCode = inviteCode,
                isShared = isShared,
                membersSummary = membersSummary,
                updatedAt = updatedAt
            )
            existing.id
        }
    }

    private suspend fun mergeRemoteItemsIntoRoom(
        localListId: Long,
        remoteDocs: List<DocumentSnapshot>
    ) {
        val localItems = itemDao.getByListId(localListId)
        val remoteIds = HashSet<String>()

        for (doc in remoteDocs) {
            val cloudItemId = doc.id
            remoteIds.add(cloudItemId)
            val name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: continue
            val quantity = doc.getDouble("quantity")?.takeIf { it > 0.0 } ?: 1.0
            val unit = ItemUnit.fromStorageKey(doc.getString("unit"))
            val category = ItemCategory.fromStorageKey(doc.getString("category"))
            val priceCents = doc.getLong("estimatedPriceCents")
            val note = doc.getString("note") ?: ""
            val isChecked = doc.getBoolean("isChecked") ?: false
            val sortOrder = (doc.getLong("sortOrder") ?: 0L).toInt()
            val addedByName = doc.getString("addedByName")
            val checkedByName = doc.getString("checkedByName")
            val createdAt = doc.getLong("createdAtEpochMs") ?: System.currentTimeMillis()
            val updatedAt = doc.getLong("updatedAtEpochMs") ?: System.currentTimeMillis()

            val existing = itemDao.getByCloudItemId(localListId, cloudItemId)
            if (existing == null) {
                itemDao.insert(
                    ShoppingItemEntity(
                        listId = localListId,
                        name = name,
                        quantity = quantity,
                        unit = unit,
                        category = category,
                        estimatedPriceCents = priceCents,
                        note = note,
                        isChecked = isChecked,
                        sortOrder = sortOrder,
                        cloudItemId = cloudItemId,
                        addedByName = addedByName,
                        checkedByName = checkedByName,
                        createdAtEpochMs = createdAt,
                        updatedAtEpochMs = updatedAt
                    )
                )
            } else if (updatedAt >= existing.updatedAtEpochMs) {
                itemDao.update(
                    existing.copy(
                        name = name,
                        quantity = quantity,
                        unit = unit,
                        category = category,
                        estimatedPriceCents = priceCents,
                        note = note,
                        isChecked = isChecked,
                        sortOrder = sortOrder,
                        addedByName = addedByName ?: existing.addedByName,
                        checkedByName = if (isChecked) checkedByName else null,
                        updatedAtEpochMs = updatedAt
                    )
                )
            }
        }

        // Remove itens locais que ja tinham cloudItemId mas foram excluidos pelo parceiro na nuvem
        for (local in localItems) {
            val cid = local.cloudItemId ?: continue
            if (!remoteIds.contains(cid)) {
                itemDao.deleteById(local.id)
            }
        }
    }

    companion object {
        private const val COLLECTION_LISTS = "shopping_lists"
        private const val SUBCOLLECTION_ITEMS = "items"
        private const val COLLECTION_INVITES = "list_invites"
        private const val INVITE_TTL_MS = 30L * 24L * 60L * 60L * 1000L // 30 dias
        private const val INVITE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val random = SecureRandom()

        fun generateInviteCode(): String = buildString(6) {
            repeat(6) {
                append(INVITE_ALPHABET[random.nextInt(INVITE_ALPHABET.length)])
            }
        }
    }
}
