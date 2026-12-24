package com.lucasrech.thebill.ui.nav

interface Navigator {
    fun go(screen: Screen)
    fun back()

    /** Chamar depois de gravar; muda [dataVersion] para as telas recarregarem. */
    fun dataChanged()
    val dataVersion: Int
}
