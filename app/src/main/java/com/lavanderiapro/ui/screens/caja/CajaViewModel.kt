package com.lavanderiapro.ui.screens.caja

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lavanderiapro.AppContainer
import com.lavanderiapro.data.CajaDelDia
import com.lavanderiapro.data.EstadoOrden
import com.lavanderiapro.data.LavanderiaRepository
import com.lavanderiapro.data.Orden
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class CajaUiState(
    val cargando: Boolean = true,
    val caja: CajaDelDia = CajaDelDia(0.0, 0.0, 0, 0, 0, 0.0),
    val conteoEstados: Map<EstadoOrden, Int> = emptyMap(),
    val ordenesDeHoy: List<Orden> = emptyList(),
    val cobrosPorServicio: List<Pair<String, Double>> = emptyList(),
)

class CajaViewModel(application: Application) : AndroidViewModel(application) {

    private val repo: LavanderiaRepository = AppContainer.repositorio(application)

    private val _estado = MutableStateFlow(CajaUiState())
    val estado: StateFlow<CajaUiState> = _estado.asStateFlow()

    init {
        refrescar()
    }

    fun refrescar() {
        viewModelScope.launch(Dispatchers.IO) {
            val inicio = inicioDelDia()
            val caja = repo.cajaDeHoy(inicio)
            val conteo = repo.ordenesPorEstado()
            val deHoy = repo.ordenes(null, "", limite = 5000).filter { it.fecha >= inicio }
            val servicios = repo.cobrosPorServicio(inicio)
            _estado.update {
                CajaUiState(
                    cargando = false,
                    caja = caja,
                    conteoEstados = conteo,
                    ordenesDeHoy = deHoy,
                    cobrosPorServicio = servicios,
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
