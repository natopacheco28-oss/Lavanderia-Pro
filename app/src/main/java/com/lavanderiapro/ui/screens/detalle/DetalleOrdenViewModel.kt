package com.lavanderiapro.ui.screens.detalle

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lavanderiapro.AppContainer
import com.lavanderiapro.data.ConfigImpresora
import com.lavanderiapro.data.EstadoOrden
import com.lavanderiapro.data.LavanderiaRepository
import com.lavanderiapro.data.Moneda
import com.lavanderiapro.data.Orden
import com.lavanderiapro.print.DatosTicket
import com.lavanderiapro.print.TicketBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetalleOrdenUiState(
    val id: Long = 0L,
    val orden: Orden? = null,
    val cargando: Boolean = true,
    val config: ConfigImpresora = ConfigImpresora(),
    val procesando: Boolean = false,
)

class DetalleOrdenViewModel(application: Application) : AndroidViewModel(application) {

    private val repo: LavanderiaRepository = AppContainer.repositorio(application)
    private val prefs = AppContainer.prefs(application)

    private val _estado = MutableStateFlow(DetalleOrdenUiState())
    val estado: StateFlow<DetalleOrdenUiState> = _estado.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    fun cargar(id: Long) {
        _estado.update { it.copy(id = id, cargando = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val orden = repo.orden(id)
            val cfg = prefs.config
            _estado.update { it.copy(orden = orden, config = cfg, cargando = false) }
        }
    }

    fun refrescar() = cargar(_estado.value.id)

    fun descartarMensaje() {
        _mensaje.value = null
    }

    fun marcarLista() {
        val orden = _estado.value.orden ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.cambiarEstado(orden.id, EstadoOrden.LISTA)
            recargarEnSegundoPlano(orden.id)
            _mensaje.value = "Orden #${orden.id} marcada como lista"
        }
    }

    fun volverAPendiente() {
        val orden = _estado.value.orden ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.cambiarEstado(orden.id, EstadoOrden.PENDIENTE)
            recargarEnSegundoPlano(orden.id)
            _mensaje.value = "Orden #${orden.id} vuelve a pendientes"
        }
    }

    /** Cobra el saldo y marca entregada. */
    fun entregarYcobrar() {
        val orden = _estado.value.orden ?: return
        val saldo = orden.saldo
        _estado.update { it.copy(procesando = true) }
        viewModelScope.launch(Dispatchers.IO) {
            repo.entregarYcobrar(orden.id)
            val actualizada = repo.orden(orden.id)
            _estado.update { it.copy(orden = actualizada, procesando = false) }
            _mensaje.value = if (saldo > 0.0) {
                "Cobrado ${Moneda.formato(saldo)} · orden entregada"
            } else {
                "Orden entregada"
            }
        }
    }

    /** Cancela y devuelve el anticipo. Devuelve el monto para el diálogo de resultado. */
    fun cancelar() {
        val orden = _estado.value.orden ?: return
        _estado.update { it.copy(procesando = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val devuelto = repo.cancelarYdevolver(orden.id)
            val actualizada = repo.orden(orden.id)
            _estado.update { it.copy(orden = actualizada, procesando = false) }
            _mensaje.value = if (devuelto > 0.0) {
                "Orden cancelada · devuelve ${Moneda.formato(devuelto)} al cliente"
            } else {
                "Orden cancelada"
            }
        }
    }

    private fun recargarEnSegundoPlano(id: Long) {
        val actualizada = repo.orden(id)
        _estado.update { it.copy(orden = actualizada) }
    }

    /** Ticket de texto con la configuración vigente (misma fuente para imprimir y WhatsApp). */
    fun ticket(): DatosTicket? {
        val orden = _estado.value.orden ?: return null
        return DatosTicket(
            config = _estado.value.config,
            folio = orden.id,
            fecha = orden.fecha,
            cliente = orden.nombre,
            telefono = orden.tel,
            detalle = orden.detalle,
            total = orden.total,
            pagado = orden.pagado,
            estado = orden.estado,
        )
    }

    fun textoWhatsApp(): String {
        val datos = ticket() ?: return ""
        val base = TicketBuilder.construir(datos)
        val extra = when (_estado.value.orden?.estado) {
            EstadoOrden.LISTA -> "\n¡Su ropa ya está lista para recoger!"
            EstadoOrden.ENTREGADA -> "\n¡Gracias por su preferencia!"
            EstadoOrden.CANCELADA -> "\nOrden cancelada."
            else -> ""
        }
        return base + extra
    }

    /** Teléfono en formato internacional para wa.me (52 + 10 dígitos). */
    fun telefonoWhatsApp(): String? {
        val tel = _estado.value.orden?.tel.orEmpty().filter { it.isDigit() }
        if (tel.length < 10) return null
        return if (tel.length == 10) "52$tel" else tel
    }
}
