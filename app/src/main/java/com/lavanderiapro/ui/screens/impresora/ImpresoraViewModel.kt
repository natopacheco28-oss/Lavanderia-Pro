package com.lavanderiapro.ui.screens.impresora

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lavanderiapro.AppContainer
import com.lavanderiapro.data.ConfigImpresora
import com.lavanderiapro.data.EstadoOrden
import com.lavanderiapro.data.PrefsManager
import com.lavanderiapro.print.BluetoothPrinter
import com.lavanderiapro.print.DatosTicket
import com.lavanderiapro.print.ErrorImpresion
import com.lavanderiapro.print.Impresion
import com.lavanderiapro.print.ImpresoraVinculada
import com.lavanderiapro.print.PermisoBluetooth
import com.lavanderiapro.print.ResultadoImpresion
import com.lavanderiapro.print.TicketBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ImpresoraUiState(
    val cargando: Boolean = true,
    val config: ConfigImpresora = ConfigImpresora(),
    val impresoras: List<ImpresoraVinculada> = emptyList(),
    val bluetoothEncendido: Boolean = false,
    val permisoConcedido: Boolean = false,
    val bluetoothDisponible: Boolean = true,
    val imprimiendo: Boolean = false,
    val vistaPrevia: String = "",
    val tieneLogo: Boolean = false,
)

/**
 * ViewModel de "Impresora y tickets".
 * Cada cambio de ajuste se guarda de inmediato en las preferencias `cfg`
 * y recalcula la vista previa en vivo.
 */
class ImpresoraViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs: PrefsManager = AppContainer.prefs(application)
    private val impresora: BluetoothPrinter = AppContainer.impresora(application)

    private val _estado = MutableStateFlow(ImpresoraUiState())
    val estado: StateFlow<ImpresoraUiState> = _estado.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    init {
        _estado.update { it.copy(config = prefs.config, cargando = false) }
        actualizarVistaPrevia()
        refrescarEstadoBluetooth()
    }

    // ── Estado del Bluetooth ─────────────────────────────────────────────

    fun refrescarEstadoBluetooth() {
        val disponible = impresora.estadoPermiso() != PermisoBluetooth.NO_DISPONIBLE
        val permiso = impresora.tienePermiso()
        val encendido = impresora.bluetoothEncendido()
        val vinculadas = if (permiso && encendido) impresora.vinculadas() else emptyList()
        _estado.update {
            it.copy(
                impresoras = vinculadas,
                bluetoothEncendido = encendido,
                permisoConcedido = permiso,
                bluetoothDisponible = disponible,
            )
        }
    }

    fun alResponderPermiso(concedido: Boolean) {
        if (!concedido) _mensaje.value = ErrorImpresion.SIN_PERMISO.mensaje
        refrescarEstadoBluetooth()
    }

    // ── Cambios de configuración (se guardan al instante) ────────────────

    fun elegirImpresora(vinculada: ImpresoraVinculada) {
        actualizarConfig { it.copy(mac = vinculada.mac, nombreImpresora = vinculada.nombre) }
        _mensaje.value = "Impresora guardada: ${vinculada.nombre}"
    }

    fun cambiarAncho(ancho: Int) = actualizarConfig {
        it.copy(ancho = if (ancho == ConfigImpresora.ANCHO_80) ConfigImpresora.ANCHO_80 else ConfigImpresora.ANCHO_58)
    }

    fun cambiarCopias(copias: Int) = actualizarConfig {
        it.copy(copias = copias.coerceIn(1, ConfigImpresora.MAX_COPIAS))
    }

    fun cambiarLineasAvance(lineas: Int) = actualizarConfig {
        it.copy(lineasAvance = lineas.coerceIn(0, ConfigImpresora.MAX_AVANCE))
    }

    fun cambiarNegocio(valor: String) = actualizarConfig { it.copy(negocio = valor) }

    fun cambiarDireccion(valor: String) = actualizarConfig { it.copy(dir = valor) }

    fun cambiarTelefono(valor: String) = actualizarConfig {
        it.copy(fono = valor.filter { c -> c.isDigit() || c == '+' || c == '-' || c == ' ' }.take(20))
    }

    fun cambiarPie(valor: String) = actualizarConfig { it.copy(pie = valor) }

    fun cambiarPoliticas(valor: String) = actualizarConfig { it.copy(politicas = valor) }

    fun cambiarMostrarFecha(valor: Boolean) = actualizarConfig { it.copy(mostrarFecha = valor) }

    fun cambiarMostrarTelefonoCliente(valor: Boolean) = actualizarConfig { it.copy(mostrarTelefonoCliente = valor) }

    fun cambiarMostrarSaldo(valor: Boolean) = actualizarConfig { it.copy(mostrarSaldo = valor) }

    private fun actualizarConfig(transformacion: (ConfigImpresora) -> ConfigImpresora) {
        val nueva = transformacion(_estado.value.config)
        prefs.config = nueva
        _estado.update { it.copy(config = nueva) }
        actualizarVistaPrevia()
    }

    // ── Logo ─────────────────────────────────────────────────────────────

    fun guardarLogo(uri: android.net.Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            prefs.tomarPermisoLectura(uri)
            val ruta = prefs.guardarLogoDesde(uri)
            if (ruta == null) {
                _mensaje.value = "No se pudo leer la imagen elegida"
            } else {
                prefs.config = prefs.config.copy(logoPath = ruta)
                _estado.update { it.copy(config = prefs.config, tieneLogo = true) }
                actualizarVistaPrevia()
                _mensaje.value = "Logo agregado al ticket"
            }
        }
    }

    fun quitarLogo() {
        viewModelScope.launch(Dispatchers.IO) {
            prefs.borrarLogo(prefs.config.logoPath)
            _estado.update { it.copy(config = prefs.config, tieneLogo = false) }
            actualizarVistaPrevia()
            _mensaje.value = "Logo quitado del ticket"
        }
    }

    // ── Vista previa ─────────────────────────────────────────────────────

    private fun actualizarVistaPrevia() {
        val cfg = _estado.value.config
        val demo = DatosTicket(
            config = cfg,
            folio = 0L,
            fecha = System.currentTimeMillis(),
            cliente = "María López",
            telefono = "9841234567",
            detalle = "3 kg Ropa por kilo  $75.00\n2 x Cobija  $120.00",
            total = 195.00,
            pagado = 50.00,
            estado = EstadoOrden.PENDIENTE,
            esPrueba = true,
        )
        val logo = cfg.logoPath.isNotBlank() && java.io.File(cfg.logoPath).exists()
        _estado.update { it.copy(vistaPrevia = TicketBuilder.construir(demo), tieneLogo = logo) }
    }

    // ── Impresión ────────────────────────────────────────────────────────

    /** Imprime un ticket de prueba con los ajustes actuales. */
    fun imprimirPrueba() {
        val cfg = _estado.value.config
        when {
            !cfg.tieneImpresora -> {
                _mensaje.value = ErrorImpresion.SIN_IMPRESORA.mensaje
                return
            }
            !impresora.bluetoothEncendido() -> {
                _mensaje.value = ErrorImpresion.BLUETOOTH_APAGADO.mensaje
                return
            }
            !impresora.tienePermiso() -> {
                _mensaje.value = ErrorImpresion.SIN_PERMISO.mensaje
                return
            }
        }
        enviarAImpresora(
            DatosTicket(
                config = cfg,
                folio = null,
                fecha = System.currentTimeMillis(),
                cliente = "Cliente de prueba",
                telefono = "9841234567",
                total = 110.0,
                pagado = 60.0,
                esPrueba = true,
            ),
        )
    }

    /** Imprime el ticket de una orden ya cargada (usado desde el detalle). */
    fun imprimirTicket(datos: DatosTicket) = enviarAImpresora(datos)

    private fun enviarAImpresora(datos: DatosTicket) {
        _estado.update { it.copy(imprimiendo = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val bytes = Impresion.construirBytes(datos)
            val resultado = impresora.imprimir(datos.config.mac, bytes)
            _estado.update { it.copy(imprimiendo = false) }
            _mensaje.value = when (resultado) {
                is ResultadoImpresion.Exito ->
                    if (datos.esPrueba) "Ticket de prueba enviado a la impresora" else "Ticket enviado a la impresora"
                is ResultadoImpresion.Error -> resultado.motivo.mensaje
            }
        }
    }

    fun descartarMensaje() {
        _mensaje.value = null
    }
}
