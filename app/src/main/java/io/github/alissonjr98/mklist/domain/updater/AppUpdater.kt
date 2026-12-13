package io.github.alissonjr98.mklist.domain.updater

/**
 * Canal de distribuicao ativo da variante (flavor) compilada.
 */
enum class UpdateChannel {
    GITHUB_RELEASES,
    GOOGLE_PLAY
}

/**
 * Contrato neutro de atualizacao compartilhado por todo o app.
 *
 * A implementacao concreta e fornecida exclusivamente pelo flavor compilado
 * (`src/github` ou `src/play`), garantindo que o flavor `play` nao contenha
 * nenhum codigo de download ou instalacao de APK.
 */
interface AppUpdater {
    val channel: UpdateChannel
    val supportsManualCheck: Boolean
}
