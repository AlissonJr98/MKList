package io.github.alissonjr98.mklist.domain.repository

/**
 * Notifica widgets da tela inicial quando listas ou itens sao alterados.
 */
fun interface WidgetRefresher {
    fun refreshWidgets()
}
