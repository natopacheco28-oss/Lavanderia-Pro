package com.lavanderiapro.ui.screens.inicio

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lavanderiapro.AppContainer
import com.lavanderiapro.data.CajaDelDia
import com.lavanderiapro.data.EstadoOrden
import com.lavanderiapro.data.LavanderiaRepository
import com.lavanderiapro.data.PrefsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class InicioUiState(
    val cargando: Boolean = true,
    val negocio: String = "Lavandería",
    val pendientes: Int = 0,
    val listas: Int = 0,
    val caja: CajaDelDia = CajaDelDia(0.0, 0.0, 0, 0, 0, 0.0),
    val conteoEstados: Map<EstadoOrden, Int> = emptyMap(),
)

class InicioViewModel(application: Application) : AndroidViewModel(application) {

    private val repo: LavanderiaRepository = AppContainer.repositorio(application)
    private val prefs: PrefsManager = AppContainer.prefs(application)

    private val _estado = MutableStateFlow(InicioUiState())
    val estado: StateFlow<InicioUiState> = _estado.asStateFlow()

    init {
        refrescar()
    }

    fun refrescar() {
        viewModelScope.launch(Dispatchers.IO) {
            val inicioDelDia = inicioDelDia()
            val conteo = repo.ordenesPorEstado()
            val caja = repo.cajaDeHoy(inicioDelDia)
            val cfg = prefs.config
            _estado.update {
                InicioUiState(
                    cargando = false,
                    negocio = cfg.negocio.ifBlank { "Lavandería" },
                    pendientes = conteo[EstadoOrden.PENDIENTE] ?: 0,
                    listas = conteo[EstadoOrden.LISTA] ?: 0,
                    caja = caja,
                    conteoEstados = conteo,
                )
            }
        }
    }

    private fun inicioDelDia(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
