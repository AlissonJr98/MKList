package io.github.alissonjr98.mklist.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.alissonjr98.mklist.data.local.db.DatabaseMigrations
import io.github.alissonjr98.mklist.data.local.db.MKListDatabase
import io.github.alissonjr98.mklist.data.local.db.dao.BarcodeProductDao
import io.github.alissonjr98.mklist.data.local.db.dao.ItemHistoryDao
import io.github.alissonjr98.mklist.data.local.db.dao.PriceHistoryDao
import io.github.alissonjr98.mklist.data.local.db.dao.PurchaseHistoryDao
import io.github.alissonjr98.mklist.data.local.db.dao.ShoppingItemDao
import io.github.alissonjr98.mklist.data.local.db.dao.ShoppingListDao
import io.github.alissonjr98.mklist.data.local.db.dao.SupermarketDao
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences"
)

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideMKListDatabase(
        @ApplicationContext context: Context
    ): MKListDatabase = Room.databaseBuilder(
        context,
        MKListDatabase::class.java,
        MKListDatabase.DATABASE_NAME
    )
        .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
        .build()

    @Provides
    fun provideShoppingListDao(database: MKListDatabase): ShoppingListDao =
        database.shoppingListDao()

    @Provides
    fun provideShoppingItemDao(database: MKListDatabase): ShoppingItemDao =
        database.shoppingItemDao()

    @Provides
    fun provideItemHistoryDao(database: MKListDatabase): ItemHistoryDao =
        database.itemHistoryDao()

    @Provides
    fun providePurchaseHistoryDao(database: MKListDatabase): PurchaseHistoryDao =
        database.purchaseHistoryDao()

    @Provides
    fun providePriceHistoryDao(database: MKListDatabase): PriceHistoryDao =
        database.priceHistoryDao()

    @Provides
    fun provideSupermarketDao(database: MKListDatabase): SupermarketDao =
        database.supermarketDao()

    @Provides
    fun provideBarcodeProductDao(database: MKListDatabase): BarcodeProductDao =
        database.barcodeProductDao()

    @Provides
    @Singleton
    fun provideHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Provides
    @Singleton
    fun provideUserPreferencesDataStore(
        @ApplicationContext context: Context
    ): DataStore<Preferences> = context.userPreferencesDataStore
}
