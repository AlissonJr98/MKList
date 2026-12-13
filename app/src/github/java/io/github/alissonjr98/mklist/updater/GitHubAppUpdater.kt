package io.github.alissonjr98.mklist.updater

import io.github.alissonjr98.mklist.domain.updater.AppUpdater
import io.github.alissonjr98.mklist.domain.updater.UpdateChannel
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementacao inicial (stub) do atualizador via GitHub Releases.
 * A logica completa de consulta a API, download, verificacao SHA-256 e instalacao
 * sera construida na Etapa 11.
 */
@Singleton
class GitHubAppUpdater @Inject constructor() : AppUpdater {
    override val channel: UpdateChannel = UpdateChannel.GITHUB_RELEASES
    override val supportsManualCheck: Boolean = true
}
