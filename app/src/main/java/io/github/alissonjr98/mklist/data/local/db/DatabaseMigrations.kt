package io.github.alissonjr98.mklist.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Registro central de migracoes do banco Room.
 *
 * REGRA DE PRODUCAO:
 * - Nunca usar `fallbackToDestructiveMigration()` no app publicado, para jamais apagar
 *   as listas de compras dos usuarios em uma atualizacao.
 */
object DatabaseMigrations {

    /**
     * Migracao v1 -> v2 (v1.1.0):
     * - Adiciona orcamento opcional (`budget_cents`) em `shopping_lists`.
     * - Adiciona foto opcional (`photo_path`) em `shopping_items` e `item_history`.
     * - Cria a tabela `price_history` para comparacao de precos entre compras.
     */
    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE shopping_lists ADD COLUMN budget_cents INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE shopping_items ADD COLUMN photo_path TEXT DEFAULT NULL")
            db.execSQL("ALTER TABLE item_history ADD COLUMN photo_path TEXT DEFAULT NULL")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `price_history` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `normalized_name` TEXT NOT NULL,
                    `display_name` TEXT NOT NULL,
                    `price_cents` INTEGER NOT NULL,
                    `list_name` TEXT NOT NULL,
                    `recorded_at_epoch_ms` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE INDEX IF NOT EXISTS `index_price_history_normalized_name_recorded_at_epoch_ms`
                ON `price_history` (`normalized_name`, `recorded_at_epoch_ms`)
                """.trimIndent()
            )
        }
    }

    /**
     * Migracao v2 -> v3 (v1.2.0):
     * - Adiciona supermercado e data da compra em `shopping_lists`.
     * - Adiciona `supermarket_name` em `price_history` para comparador por mercado.
     * - Cria tabelas `supermarkets` (historico + GPS offline) e `barcode_products` (cache de codigos de barras).
     */
    val MIGRATION_2_3: Migration = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE shopping_lists ADD COLUMN supermarket_name TEXT DEFAULT NULL")
            db.execSQL("ALTER TABLE shopping_lists ADD COLUMN shopping_date_epoch_ms INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE price_history ADD COLUMN supermarket_name TEXT DEFAULT NULL")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `supermarkets` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `normalized_name` TEXT NOT NULL,
                    `display_name` TEXT NOT NULL,
                    `latitude` REAL,
                    `longitude` REAL,
                    `address` TEXT NOT NULL,
                    `usage_count` INTEGER NOT NULL,
                    `last_used_epoch_ms` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE UNIQUE INDEX IF NOT EXISTS `index_supermarkets_normalized_name`
                ON `supermarkets` (`normalized_name`)
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE INDEX IF NOT EXISTS `index_supermarkets_usage_count`
                ON `supermarkets` (`usage_count`)
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `barcode_products` (
                    `barcode` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `brand` TEXT NOT NULL,
                    `category` TEXT NOT NULL,
                    `unit` TEXT NOT NULL,
                    `default_quantity` REAL NOT NULL,
                    `photo_path` TEXT,
                    `updated_at_epoch_ms` INTEGER NOT NULL,
                    PRIMARY KEY(`barcode`)
                )
                """.trimIndent()
            )
        }
    }

    /**
     * Migracao v3 -> v4 (v1.3.0):
     * - Adiciona campo opcional de desconto/clube de vantagens (`discount_cents`) em `shopping_lists`.
     */
    val MIGRATION_3_4: Migration = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE shopping_lists ADD COLUMN discount_cents INTEGER NOT NULL DEFAULT 0")
        }
    }

    /**
     * Migracao v4 -> v5 (v1.4.0):
     * - Adiciona metadados de sincronizacao em nuvem e Modo Casal em `shopping_lists` e `shopping_items`.
     */
    val MIGRATION_4_5: Migration = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE shopping_lists ADD COLUMN cloud_id TEXT DEFAULT NULL")
            db.execSQL("ALTER TABLE shopping_lists ADD COLUMN invite_code TEXT DEFAULT NULL")
            db.execSQL("ALTER TABLE shopping_lists ADD COLUMN is_shared INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE shopping_lists ADD COLUMN members_summary TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE shopping_items ADD COLUMN cloud_item_id TEXT DEFAULT NULL")
            db.execSQL("ALTER TABLE shopping_items ADD COLUMN added_by_name TEXT DEFAULT NULL")
            db.execSQL("ALTER TABLE shopping_items ADD COLUMN checked_by_name TEXT DEFAULT NULL")
        }
    }

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(
        MIGRATION_1_2,
        MIGRATION_2_3,
        MIGRATION_3_4,
        MIGRATION_4_5
    )
}
