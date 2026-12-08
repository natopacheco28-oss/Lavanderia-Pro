package com.lavanderiapro.ui.screens.nueva

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lavanderiapro.AppContainer
import com.lavanderiapro.data.EstadoOrden
import com.lavanderiapro.data.LavanderiaRepository
import com.lavanderiapro.data.Moneda
import com.lavanderiapro.data.Servicio
import com.lavanderiapro.print.DatosTicket
import com.lavanderiapro.print.TicketBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Línea de servicio agregada a la orden en curso. */
data class LineaServicio(
    val servicioId: Long,
    val nombre: String,
    val porKilo: Boolean,
    val cantidad: Double,
    val precioUnitario: Double,
) {
    val importe: Double get() = Moneda.redondear(cantidad * precioUnitario)

    /** Formato histórico usado en el campo `detalle` de lav.db. */
    fun textoDetalle(): String {
        val cantidadTexto = if (porKilo) {
            if (cantidad % 1.0 == 0.0) cantidad.toInt().toString() else cantidad.toString()
        } else {
            cantidad.toInt().toString()
        }
        val unidad = if (porKilo) " kg " else " x "
        return "$cantidadTexto$unidad$nombre  ${Moneda.formato(importe)}"
    }
}

data class NuevaOrdenUiState(
    val servicios: List<Servicio> = emptyList(),
    val cliente: String = "",
    val telefono: String = "",
    val anticipo: String = "",
    val lineas: List<LineaServicio> = emptyList(),
    val guardando: Boolean = false,
    val ordenGuardada: Long? = null,
) {
    val total: Double get() = Moneda.redondear(lineas.sumOf { it.importe })
    val anticipoSolicitado: Double get() = Moneda.parsear(anticipo) ?: 0.0
    val saldo: Double get() = Moneda.redondear((total - anticipoSolicitado).coerceAtLeast(0.0))
    val detalle: String get() = lineas.joinToString("\n") { it.textoDetalle() }
    val puedeGuardar: Boolean
        get() = cliente.isNotBlank() && total > 0.0 && !guardando &&
            (anticipo.isBlank() || (Moneda.parsear(anticipo) ?: -1.0) <= total)
}

class NuevaOrdenViewModel(application: Application) : AndroidViewModel(application) {

    private val repo: LavanderiaRepository = AppContainer.repositorio(application)
    private val prefs = AppContainer.prefs(application)

    private val _estado = MutableStateFlow(NuevaOrdenUiState())
    val estado: StateFlow<NuevaOrdenUiState> = _estado.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val lista = repo.servicios()
            _estado.update { it.copy(servicios = lista) }
        }
    }

    fun cambiarCliente(valor: String) = _estado.update { it.copy(cliente = valor) }

    fun cambiarTelefono(valor: String) =
        _estado.update { it.copy(telefono = valor.filter { c -> c.isDigit() }.take(10)) }

    fun cambiarAnticipo(valor: String) {
        val limpio = valor.filter { it.isDigit() || it == '.' || it == ',' }.take(10)
        _estado.update { it.copy(anticipo = limpio) }
    }

    /** Agrega (o suma) un servicio a la orden. */
    fun agregarServicio(servicio: Servicio, cantidad: Double) {
        if (cantidad <= 0.0) {
            _mensaje.value = "La cantidad debe ser mayor que cero"
            return
        }
        _estado.update { actual ->
            val iguales = actual.lineas.indexOfFirst {
                it.servicioId == servicio.id && it.precioUnitario == servicio.precio
            }
            val nuevas = if (iguales >= 0) {
                val linea = actual.lineas[iguales]
                actual.lineas.toMutableList().also {
                    it[iguales] = linea.copy(cantidad = linea.cantidad + cantidad)
                }
            } else {
                actual.lineas + LineaServicio(
                    servicioId = servicio.id,
                    nombre = servicio.nombre,
                    porKilo = servicio.porKilo,
                    cantidad = cantidad,
                    precioUnitario = servicio.precio,
                )
            }
            actual.copy(lineas = nuevas)
        }
    }

    /** Agrega un servicio por kilo con una cantidad fija (atajo de un toque). */
    fun agregarKiloRapido(servicio: Servicio) = agregarServicio(servicio, 1.0)

    fun quitarLinea(indice: Int) = _estado.update { actual ->
        if (indice in actual.lineas.indices) {
            actual.copy(lineas = actual.lineas.toMutableList().also { it.removeAt(indice) })
        } else {
            actual
        }
    }

    fun quitarTodo() = _estado.update { it.copy(lineas = emptyList(), anticipo = "") }

    fun descartarMensaje() {
        _mensaje.value = null
    }

    /** Guarda la orden en lav.db y publica el folio creado. */
    fun guardar() {
        val actual = _estado.value
        if (actual.cliente.isBlank()) {
            _mensaje.value = "Escribe el nombre del cliente"
            return
        }
        if (actual.lineas.isEmpty()) {
            _mensaje.value = "Agrega al menos un servicio"
            return
        }
        val anticipo = actual.anticipoSolicitado
        if (anticipo > actual.total) {
            _mensaje.value = "El anticipo no puede ser mayor que el total"
            return
        }
        _estado.update { it.copy(guardando = true) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val id = repo.crearOrden(
                    nombre = actual.cliente.trim(),
                    tel = actual.telefono,
                    detalle = actual.detalle,
                    total = actual.total,
                    anticipo = anticipo,
                )
                _estado.update { it.copy(guardando = false, ordenGuardada = id) }
            } catch (e: Exception) {
                _estado.update { it.copy(guardando = false) }
                _mensaje.value = "No se pudo guardar la orden. Intenta de nuevo."
            }
        }
    }

    fun olvidarOrdenGuardada() = _estado.update { it.copy(ordenGuardada = null) }

    /** Ticket en texto de la orden recién creada (para WhatsApp / impresión rápida). */
    fun construirTicket(): DatosTicket? {
        val actual = _estado.value
        val id = actual.ordenGuardada ?: return null
        return DatosTicket(
            config = prefs.config,
            folio = id,
            fecha = System.currentTimeMillis(),
            cliente = actual.cliente.trim(),
            telefono = actual.telefono,
            detalle = actual.detalle,
            total = actual.total,
            pagado = actual.anticipoSolicitado,
            estado = EstadoOrden.PENDIENTE,
        )
    }

    fun textoWhatsApp(): String {
        val datos = construirTicket() ?: return ""
        return TicketBuilder.construir(datos) + "\n¡Gracias por su preferencia!"
    }
}
