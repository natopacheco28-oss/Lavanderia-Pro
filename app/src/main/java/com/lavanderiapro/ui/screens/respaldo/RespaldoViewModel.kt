package com.lavanderiapro.ui.screens.respaldo

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lavanderiapro.AppContainer
import com.lavanderiapro.data.LavanderiaRepository
import com.lavanderiapro.data.Respaldo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RespaldoUiState(
    val tamanoBase: String = "",
    val nombreSugerido: String = "",
    val cantidadOrdenes: Int = 0,
    val ocupado: Boolean = false,
)

class RespaldoViewModel(application: Application) : AndroidViewModel(application) {

    private val respaldo: Respaldo = AppContainer.respaldo(application)
    private val repo: LavanderiaRepository = AppContainer.repositorio(application)

    private val _estado = MutableStateFlow(RespaldoUiState())
    val estado: StateFlow<RespaldoUiState> = _estado.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    init {
        refrescar()
    }

    fun refrescar() {
        viewModelScope.launch(Dispatchers.IO) {
            val tamano = respaldo.tamanoBase()
            val ordenes = repo.ordenes(null, "").size
            _estado.update {
                it.copy(
                    tamanoBase = formatearTamano(tamano),
                    nombreSugerido = respaldo.nombreSugerido(),
                    cantidadOrdenes = ordenes,
                )
            }
        }
    }

    /** Guarda una copia de lav.db en la ubicación elegida por el usuario. */
    fun exportar(uri: android.net.Uri) {
        _estado.update { it.copy(ocupado = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val resultado = respaldo.exportar(uri)
            _estado.update { it.copy(ocupado = false) }
            _mensaje.value = resultado.fold(
                onSuccess = { bytes -> "Respaldo guardado (${formatearTamano(bytes)})" },
                onFailure = { "No se pudo guardar el respaldo: ${it.message ?: "error desconocido"}" },
            )
            refrescar()
        }
    }

    /**
     * Restaura un respaldo elegido por el usuario.
     * Pide reiniciar la app porque se reemplaza la base completa.
     */
    fun importar(uri: android.net.Uri) {
        _estado.update { it.copy(ocupado = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val resultado = respaldo.importar(uri)
            _estado.update { it.copy(ocupado = false) }
            _mensaje.value = resultado.fold(
                onSuccess = { "Respaldo restaurado. Cierra y vuelve a abrir la app." },
                onFailure = { "No se pudo restaurar: ${it.message ?: "archivo no válido"}" },
            )
            refrescar()
        }
    }

    fun descartarMensaje() {
        _mensaje.value = null
    }

    private fun formatearTamano(bytes: Long): String = when {
        bytes >= 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1024.0 / 1024.0)
        bytes >= 1024 -> String.format(java.util.Locale.US, "%.0f KB", bytes / 1024.0)
        else -> "$bytes bytes"
    }
}
