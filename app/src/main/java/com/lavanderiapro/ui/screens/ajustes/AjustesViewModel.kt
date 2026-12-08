package com.lavanderiapro.ui.screens.ajustes

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lavanderiapro.AppContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AjustesUiState(
    val negocio: String = "Lavandería",
    val impresora: String = "",
    val papel: String = "58 mm",
    val cantidadServicios: Int = 0,
    val version: String = "",
)

class AjustesViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = AppContainer.repositorio(application)
    private val prefs = AppContainer.prefs(application)

    private val _estado = MutableStateFlow(AjustesUiState())
    val estado: StateFlow<AjustesUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch(Dispatchers.IO) {
            val servicios = repo.servicios()
            val cfg = prefs.config
            val version = runCatching {
                getApplication<Application>().packageManager
                    .getPackageInfo(getApplication<Application>().packageName, 0).versionName
            }.getOrNull().orEmpty()
            _estado.update {
                AjustesUiState(
                    negocio = cfg.negocio.ifBlank { "Lavandería" },
                    impresora = cfg.nombreImpresora,
                    papel = cfg.etiquetaPapel,
                    cantidadServicios = servicios.size,
                    version = version,
                )
            }
        }
    }
}
