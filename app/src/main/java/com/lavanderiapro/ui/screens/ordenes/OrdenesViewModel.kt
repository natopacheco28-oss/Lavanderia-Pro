package com.lavanderiapro.ui.screens.ordenes

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lavanderiapro.AppContainer
import com.lavanderiapro.data.EstadoOrden
import com.lavanderiapro.data.LavanderiaRepository
import com.lavanderiapro.data.Moneda
import com.lavanderiapro.data.Orden
import com.lavanderiapro.ui.navigation.FILTRO_HISTORIAL
import com.lavanderiapro.ui.navigation.FILTRO_LISTAS
import com.lavanderiapro.ui.navigation.FILTRO_PENDIENTES
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OrdenesUiState(
    val filtro: String = FILTRO_HISTORIAL,
    val busqueda: String = "",
    val ordenes: List<Orden> = emptyList(),
    val cargando: Boolean = true,
) {
    val titulo: String
        get() = when (filtro) {
            FILTRO_PENDIENTES -> "Pendientes"
            FILTRO_LISTAS -> "Listas para entregar"
            else -> "Buscar / historial"
        }

    val totalFiltrado: Double get() = Moneda.redondear(ordenes.sumOf { it.total })
    val totalPorCobrar: Double get() = Moneda.redondear(ordenes.sumOf { it.saldo })
}

class OrdenesViewModel(application: Application) : AndroidViewModel(application) {

    private val repo: LavanderiaRepository = AppContainer.repositorio(application)

    private val _estado = MutableStateFlow(OrdenesUiState())
    val estado: StateFlow<OrdenesUiState> = _estado.asStateFlow()

    private var estadoInicializado = false

    /** Carga la lista. La primera llamada define el filtro pedido desde el inicio. */
    fun cargar(filtro: String) {
        if (!estadoInicializado) {
            estadoInicializado = true
            _estado.update { it.copy(filtro = filtro) }
        }
        consultar()
    }

    fun cambiarFiltro(filtro: String) {
        estadoInicializado = true
        _estado.update { it.copy(filtro = filtro) }
        consultar()
    }

    fun cambiarBusqueda(texto: String) {
        _estado.update { it.copy(busqueda = texto) }
    }

    fun buscar() = consultar()

    fun refrescar() = consultar()

    private fun consultar() {
        val actual = _estado.value
        val estado = when (actual.filtro) {
            FILTRO_PENDIENTES -> EstadoOrden.PENDIENTE
            FILTRO_LISTAS -> EstadoOrden.LISTA
            else -> null
        }
        _estado.update { it.copy(cargando = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val lista = try {
                repo.ordenes(estado, actual.busqueda)
            } catch (e: Exception) {
                emptyList()
            }
            _estado.update { it.copy(ordenes = lista, cargando = false) }
        }
    }
}
