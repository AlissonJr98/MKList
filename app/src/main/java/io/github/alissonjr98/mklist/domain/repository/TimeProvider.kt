package io.github.alissonjr98.mklist.domain.repository

/**
 * Provedor de relogio injetavel para facilitar testes unitarios deterministicos.
 */
interface TimeProvider {
    fun nowEpochMs(): Long
}
