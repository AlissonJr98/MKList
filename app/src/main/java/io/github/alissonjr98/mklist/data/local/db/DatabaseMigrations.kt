package io.github.alissonjr98.mklist.data.local.db

import androidx.room.migration.Migration

/**
 * Registro central de migracoes do banco Room.
 *
 * REGRA DE PRODUCAO:
 * - Nunca usar `fallbackToDestructiveMigration()` no app publicado, para jamais apagar
 *   as listas de compras dos usuarios em uma atualizacao.
 * - Sempre que a versao do banco subir (ex.: 1 -> 2), adicionar aqui `MIGRATION_1_2`
 *   e criar um teste de migracao usando o schema exportado em `app/schemas/`.
 */
object DatabaseMigrations {
    val ALL_MIGRATIONS: Array<Migration> = emptyArray()
}
