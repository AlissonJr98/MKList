package io.github.alissonjr98.mklist.updater

import io.github.alissonjr98.mklist.domain.updater.AppUpdater
import io.github.alissonjr98.mklist.domain.updater.UpdateChannel
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementacao inicial (stub) do atualizador oficial da Google Play.
 * A integracao com Play In-App Updates (modo flexivel) sera construida na Etapa 13.
 */
@Singleton
class PlayAppUpdater @Inject constructor() : AppUpdater {
    override val channel: UpdateChannel = UpdateChannel.GOOGLE_PLAY
    override val supportsManualCheck: Boolean = false
}
