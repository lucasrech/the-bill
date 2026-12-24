package com.lucasrech.thebill.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import java.io.Serializable

/** Telas da barra inferior. */
internal val Screen.isRoot: Boolean
    get() = this == Screen.Home || this == Screen.Sales || this == Screen.Purchases ||
        this == Screen.Stock || this == Screen.CashFlow

internal data class Entry(val id: Int, val screen: Screen) : Serializable {
    /**
     * Chave do estado da tela. A raiz mantém a dela (rolagem, filtros) ao trocar de aba;
     * cada tela interna tem a sua, descartada ao desempilhar.
     */
    val key: String get() = if (screen.isRoot) "root:${screen.javaClass.simpleName}" else "entry:$id"
}

/** Pilha de telas: Início, depois no máximo uma outra raiz, depois as telas internas. */
internal class StackNavigator(
    entries: List<Entry> = listOf(Entry(0, Screen.Home)),
    private var nextId: Int = 1,
    version: Int = 0,
) : Navigator {
    private val stack = mutableStateListOf<Entry>().apply { addAll(entries) }

    override var dataVersion: Int by mutableIntStateOf(version)
        private set

    var discardState: (String) -> Unit = {}

    val current: Entry get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1

    override fun go(screen: Screen) {
        // Ignora o toque duplo.
        if (screen == current.screen) return
        if (screen.isRoot) {
            while (stack.size > 1) back()
            if (screen == Screen.Home) return
        }
        stack.add(Entry(nextId++, screen))
    }

    override fun back() {
        if (!canGoBack) return
        val removed = stack.removeAt(stack.lastIndex)
        if (!removed.screen.isRoot) discardState(removed.key)
    }

    override fun dataChanged() {
        dataVersion++
    }

    companion object {
        @Suppress("UNCHECKED_CAST")
        val saver = listSaver<StackNavigator, Any>(
            save = { listOf(ArrayList(it.stack), it.nextId, it.dataVersion) },
            restore = { StackNavigator(it[0] as List<Entry>, it[1] as Int, it[2] as Int) },
        )
    }
}
