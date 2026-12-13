package io.github.alissonjr98.mklist.data.local.media

import androidx.core.content.FileProvider

/**
 * FileProvider dedicado para captura de fotos de itens pela camera.
 * Fica separado do FileProvider do atualizador (exclusivo do flavor github) para evitar
 * conflito de authorities no Manifesto e preservar o isolamento do flavor play.
 */
class CameraPhotoFileProvider : FileProvider()
