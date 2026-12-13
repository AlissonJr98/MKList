package io.github.alissonjr98.mklist.data.local.db

import androidx.room.withTransaction
import javax.inject.Inject
import javax.inject.Singleton

interface TransactionRunner {
    suspend fun <T> runInTransaction(block: suspend () -> T): T
}

@Singleton
class RoomTransactionRunner @Inject constructor(
    private val database: MKListDatabase
) : TransactionRunner {
    override suspend fun <T> runInTransaction(block: suspend () -> T): T {
        return database.withTransaction { block() }
    }
}
