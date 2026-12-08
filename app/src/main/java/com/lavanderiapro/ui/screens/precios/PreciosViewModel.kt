package com.lavanderiapro.ui.screens.precios

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lavanderiapro.AppContainer
import com.lavanderiapro.data.LavanderiaRepository
import com.lavanderiapro.data.Moneda
import com.lavanderiapro.data.Servicio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PreciosUiState(
    val servicios: List<Servicio> = emptyList(),
    val cargando: Boolean = true,
)

/** Estado del formulario de alta/edición de un servicio. */
data class ServicioFormulario(
    val id: Long = 0L,
    val nombre: String = "",
    val precio: String = "",
    val porKilo: Boolean = false,
) {
    val precioValido: Double? get() = Moneda.parsear(precio)
    val valido: Boolean get() = nombre.isNotBlank() && precioValido != null
}

class PreciosViewModel(application: Application) : AndroidViewModel(application) {

    private val repo: LavanderiaRepository = AppContainer.repositorio(application)

    private val _estado = MutableStateFlow(PreciosUiState())
    val estado: StateFlow<PreciosUiState> = _estado.asStateFlow()

    private val _formulario = MutableStateFlow<ServicioFormulario?>(null)
    val formulario: StateFlow<ServicioFormulario?> = _formulario.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch(Dispatchers.IO) {
            val lista = repo.servicios()
            _estado.update { it.copy(servicios = lista, cargando = false) }
        }
    }

    fun abrirNuevo() {
        _formulario.value = ServicioFormulario()
    }

    fun abrirEdicion(servicio: Servicio) {
        _formulario.value = ServicioFormulario(
            id = servicio.id,
            nombre = servicio.nombre,
            precio = if (servicio.precio % 1.0 == 0.0) servicio.precio.toInt().toString() else servicio.precio.toString(),
            porKilo = servicio.porKilo,
        )
    }

    fun cerrarFormulario() {
        _formulario.value = null
    }

    fun cambiarNombre(valor: String) = _formulario.update { it?.copy(nombre = valor) }

    fun cambiarPrecio(valor: String) = _formulario.update {
        it?.copy(precio = valor.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(8))
    }

    fun cambiarPorKilo(valor: Boolean) = _formulario.update { it?.copy(porKilo = valor) }

    fun descartarMensaje() {
        _mensaje.value = null
    }

    fun guardar() {
        val formulario = _formulario.value ?: return
        val precio = formulario.precioValido
        if (formulario.nombre.isBlank() || precio == null) {
            _mensaje.value = "Revisa el nombre y el precio"
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            repo.guardarServicio(formulario.id, formulario.nombre.trim(), formulario.porKilo, precio)
            _formulario.value = null
            _mensaje.value = if (formulario.id == 0L) "Servicio agregado" else "Precio actualizado"
            cargar()
        }
    }

    fun borrar(servicio: Servicio) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.borrarServicio(servicio.id)
            _mensaje.value = "Servicio “${servicio.nombre}” borrado"
            cargar()
        }
    }
}
