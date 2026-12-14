package io.github.alissonjr98.mklist.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.alissonjr98.mklist.data.barcode.OpenFoodFactsBarcodeRepository
import io.github.alissonjr98.mklist.data.firebase.FirebaseAuthRepository
import io.github.alissonjr98.mklist.data.firebase.FirestoreCloudSyncManager
import io.github.alissonjr98.mklist.data.local.datastore.DataStoreUserPreferencesRepository
import io.github.alissonjr98.mklist.data.local.db.RoomTransactionRunner
import io.github.alissonjr98.mklist.data.local.db.TransactionRunner
import io.github.alissonjr98.mklist.data.reminder.WorkManagerReminderScheduler
import io.github.alissonjr98.mklist.data.repository.RoomHistoryRepository
import io.github.alissonjr98.mklist.data.repository.RoomShoppingListRepository
import io.github.alissonjr98.mklist.data.repository.RoomSupermarketRepository
import io.github.alissonjr98.mklist.data.repository.SystemTimeProvider
import io.github.alissonjr98.mklist.domain.repository.AuthRepository
import io.github.alissonjr98.mklist.domain.repository.BarcodeProductRepository
import io.github.alissonjr98.mklist.domain.repository.CloudSyncRepository
import io.github.alissonjr98.mklist.domain.repository.HistoryRepository
import io.github.alissonjr98.mklist.domain.repository.ReminderScheduler
import io.github.alissonjr98.mklist.domain.repository.ShoppingListRepository
import io.github.alissonjr98.mklist.domain.repository.SupermarketRepository
import io.github.alissonjr98.mklist.domain.repository.TimeProvider
import io.github.alissonjr98.mklist.domain.repository.UserPreferencesRepository
import io.github.alissonjr98.mklist.domain.repository.WidgetRefresher
import io.github.alissonjr98.mklist.widget.AndroidWidgetRefresher
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindShoppingListRepository(
        impl: RoomShoppingListRepository
    ): ShoppingListRepository

    @Binds
    @Singleton
    abstract fun bindHistoryRepository(
        impl: RoomHistoryRepository
    ): HistoryRepository

    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(
        impl: DataStoreUserPreferencesRepository
    ): UserPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindTransactionRunner(
        impl: RoomTransactionRunner
    ): TransactionRunner

    @Binds
    @Singleton
    abstract fun bindTimeProvider(
        impl: SystemTimeProvider
    ): TimeProvider

    @Binds
    @Singleton
    abstract fun bindReminderScheduler(
        impl: WorkManagerReminderScheduler
    ): ReminderScheduler

    @Binds
    @Singleton
    abstract fun bindSupermarketRepository(
        impl: RoomSupermarketRepository
    ): SupermarketRepository

    @Binds
    @Singleton
    abstract fun bindBarcodeProductRepository(
        impl: OpenFoodFactsBarcodeRepository
    ): BarcodeProductRepository

    @Binds
    @Singleton
    abstract fun bindWidgetRefresher(
        impl: AndroidWidgetRefresher
    ): WidgetRefresher

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: FirebaseAuthRepository
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindCloudSyncRepository(
        impl: FirestoreCloudSyncManager
    ): CloudSyncRepository
}
