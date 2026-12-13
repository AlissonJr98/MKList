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

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)
}
