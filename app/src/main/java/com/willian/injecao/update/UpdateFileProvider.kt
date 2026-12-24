package com.willian.injecao.update

import androidx.core.content.FileProvider

/** Subclasse própria para não colidir com outros FileProvider. */
class UpdateFileProvider : FileProvider()
