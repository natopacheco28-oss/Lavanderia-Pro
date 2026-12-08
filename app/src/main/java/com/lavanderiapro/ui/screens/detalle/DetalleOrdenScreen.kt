package com.lavanderiapro.ui.screens.detalle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lavanderiapro.data.EstadoOrden
import com.lavanderiapro.data.Moneda
import com.lavanderiapro.print.ErrorImpresion
import com.lavanderiapro.print.TicketBuilder
import com.lavanderiapro.ui.components.FilaDato
import com.lavanderiapro.ui.components.Insignia
import com.lavanderiapro.ui.components.InsigniaEstado
import com.lavanderiapro.ui.components.LavanderiaTopBar
import com.lavanderiapro.ui.components.Tarjeta
import com.lavanderiapro.ui.components.TarjetaSeccion
import com.lavanderiapro.ui.screens.impresora.ImpresoraViewModel
import com.lavanderiapro.ui.theme.BpErrorRed
import com.lavanderiapro.ui.theme.BpGold
import com.lavanderiapro.ui.theme.BpGoldSoft
import com.lavanderiapro.ui.theme.BpInfoSoft
import com.lavanderiapro.ui.theme.BpSuccess
import com.lavanderiapro.ui.theme.BpSuccessSoft
import com.lavanderiapro.ui.theme.BpTextSecondary
import com.lavanderiapro.ui.theme.BpTurquoise
import com.lavanderiapro.ui.theme.BpTurquoiseContainer
import com.lavanderiapro.ui.theme.BpWarning
import com.lavanderiapro.ui.theme.BpWarningSoft
import com.lavanderiapro.ui.util.BotonPrincipal
import com.lavanderiapro.ui.util.DialogoConfirmacion
import kotlinx.coroutines.launch

@Composable
fun DetalleOrdenScreen(
    idOrden: Long,
    alVolver: () -> Unit,
    alWhatsApp: (texto: String, telefono: String?) -> Unit,
    viewModel: DetalleOrdenViewModel = viewModel(),
) {
    // Mismo ViewModel que la pantalla de impresora: comparte la configuración guardada.
    val impresoraViewModel: ImpresoraViewModel = viewModel()
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()
    val mensajeImpresora by impresoraViewModel.mensaje.collectAsStateWithLifecycle()
    val estadoImpresora by impresoraViewModel.estado.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()

    var confirmarEntrega by remember { mutableStateOf(false) }
    var confirmarCancelar by remember { mutableStateOf(false) }

    LaunchedEffect(idOrden) { viewModel.cargar(idOrden) }
    LaunchedEffect(mensaje) {
        mensaje?.let {
            snackbarHost.showSnackbar(it)
            viewModel.descartarMensaje()
        }
    }
    LaunchedEffect(mensajeImpresora) {
        mensajeImpresora?.let {
            snackbarHost.showSnackbar(it)
            impresoraViewModel.descartarMensaje()
        }
    }

    val orden = estado.orden

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            LavanderiaTopBar(
                titulo = "Orden #$idOrden",
                subtitulo = orden?.nombre ?: "Cargando…",
                alVolver = alVolver,
            )
        },
    ) { relleno ->
        if (orden == null) {
            Column(modifier = Modifier.fillMaxWidth().padding(relleno).padding(24.dp)) {
                Text(text = "Cargando orden…", style = MaterialTheme.typography.bodyLarge, color = BpTextSecondary)
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(relleno),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Tarjeta {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = orden.nombre.ifBlank { "Sin nombre" },
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (orden.tel.isNotBlank()) {
                                Text(
                                    text = "Tel. ${orden.tel}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BpTextSecondary,
                                )
                            }
                        }
                        InsigniaEstado(estado = orden.estado)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = TicketBuilder.fechaLegible(orden.fecha),
                            style = MaterialTheme.typography.bodySmall,
                            color = BpTextSecondary,
                        )
                    }
                }
            }

            item {
                TarjetaSeccion(titulo = "Ropa y servicios", icono = Icons.Rounded.LocalLaundryService) {
                    if (orden.detalle.isBlank()) {
                        Text("Sin detalle registrado", style = MaterialTheme.typography.bodyMedium, color = BpTextSecondary)
                    }
                    orden.detalle.split('\n').filter { it.isNotBlank() }.forEach { linea ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = linea,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            item {
                Tarjeta {
                    FilaDato("Total", Moneda.formato(orden.total), destacado = true)
                    FilaDato("Pagado (anticipo)", Moneda.formato(orden.pagado), colorValor = BpSuccess)
                    FilaDato(
                        etiqueta = if (orden.estado == EstadoOrden.CANCELADA) "Devuelto al cliente" else "Resta por cobrar",
                        valor = if (orden.estado == EstadoOrden.CANCELADA) Moneda.formato(orden.pagado) else Moneda.formato(orden.saldo),
                        destacado = true,
                        colorValor = if (orden.estado == EstadoOrden.CANCELADA) BpTextSecondary else MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(8.dp))
                    when (orden.estado) {
                        EstadoOrden.PENDIENTE -> Insignia(
                            texto = "En proceso de lavado",
                            colorTexto = BpWarning,
                            colorFondo = BpWarningSoft,
                            icono = Icons.Rounded.HourglassEmpty,
                        )
                        EstadoOrden.LISTA -> Insignia(
                            texto = "Lista para entregar",
                            colorTexto = BpSuccess,
                            colorFondo = BpSuccessSoft,
                            icono = Icons.Rounded.CheckCircle,
                        )
                        EstadoOrden.ENTREGADA -> Insignia(
                            texto = "Entregada y pagada",
                            colorTexto = BpTextSecondary,
                            colorFondo = BpInfoSoft,
                            icono = Icons.Rounded.Inventory2,
                        )
                        EstadoOrden.CANCELADA -> Insignia(
                            texto = "Cancelada",
                            colorTexto = BpErrorRed,
                            colorFondo = MaterialTheme.colorScheme.errorContainer,
                            icono = Icons.Rounded.Cancel,
                        )
                    }
                }
            }

            // ── Acciones según el estado ─────────────────────────────────
            if (orden.estado == EstadoOrden.PENDIENTE) {
                item {
                    BotonPrincipal(
                        texto = "Marcar como lista",
                        onClick = viewModel::marcarLista,
                        icono = Icons.Rounded.CheckCircle,
                        color = BpSuccess,
                        colorTexto = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }

            if (orden.estado == EstadoOrden.LISTA) {
                item {
                    BotonPrincipal(
                        texto = "Cobrar y entregar (${Moneda.formato(orden.saldo)})",
                        onClick = { confirmarEntrega = true },
                        icono = Icons.Rounded.Payments,
                        habilitado = !estado.procesando,
                    )
                }
                item {
                    OutlinedButton(
                        onClick = viewModel::volverAPendiente,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(text = "Volver a pendiente", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }

            item {
                BotonPrincipal(
                    texto = "Enviar por WhatsApp",
                    onClick = {
                        val telefono = viewModel.telefonoWhatsApp()
                        if (telefono == null) {
                            alcance.launch { snackbarHost.showSnackbar("Esta orden no tiene un teléfono válido de 10 dígitos") }
                        } else {
                            alWhatsApp(viewModel.textoWhatsApp(), telefono)
                        }
                    },
                    icono = Icons.Rounded.Chat,
                    color = BpTurquoise,
                    colorTexto = MaterialTheme.colorScheme.onSecondary,
                )
            }

            item {
                OutlinedButton(
                    onClick = {
                        val datos = viewModel.ticket()
                        when {
                            datos == null -> alcance.launch { snackbarHost.showSnackbar("La orden aún no está cargada") }
                            !datos.config.tieneImpresora -> alcance.launch {
                                snackbarHost.showSnackbar(ErrorImpresion.SIN_IMPRESORA.mensaje)
                            }
                            else -> impresoraViewModel.imprimirTicket(datos)
                        }
                    },
                    enabled = !estadoImpresora.imprimiendo,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (estadoImpresora.imprimiendo) "Enviando a la impresora…" else "Imprimir ticket",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            if (orden.estado.abierta) {
                item {
                    TextButton(
                        onClick = { confirmarCancelar = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, tint = BpErrorRed, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Cancelar orden",
                            style = MaterialTheme.typography.titleSmall,
                            color = BpErrorRed,
                        )
                    }
                }
            }

            if (orden.estado == EstadoOrden.ENTREGADA) {
                item {
                    Insignia(
                        texto = "Orden cerrada",
                        colorTexto = BpGold,
                        colorFondo = BpGoldSoft,
                        icono = Icons.Rounded.CheckCircle,
                    )
                }
            }
            if (orden.estado == EstadoOrden.CANCELADA) {
                item {
                    Insignia(
                        texto = "Anticipo devuelto registrado en caja",
                        colorTexto = BpTurquoise,
                        colorFondo = BpTurquoiseContainer,
                    )
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    if (confirmarEntrega && orden != null) {
        DialogoConfirmacion(
            titulo = "¿Entregar la ropa?",
            mensaje = "Se registrará el cobro de ${Moneda.formato(orden.saldo)} y la orden quedará como entregada.",
            textoConfirmar = "Sí, cobrar y entregar",
            alConfirmar = {
                confirmarEntrega = false
                viewModel.entregarYcobrar()
            },
            alCerrar = { confirmarEntrega = false },
        )
    }

    if (confirmarCancelar && orden != null) {
        DialogoConfirmacion(
            titulo = "¿Cancelar la orden #${orden.id}?",
            mensaje = if (orden.pagado > 0.0) {
                "Se devolverá el anticipo de ${Moneda.formato(orden.pagado)} al cliente y quedará registrado en la caja."
            } else {
                "La orden quedará cancelada. No hay anticipo que devolver."
            },
            textoConfirmar = "Sí, cancelar",
            alConfirmar = {
                confirmarCancelar = false
                viewModel.cancelar()
            },
            alCerrar = { confirmarCancelar = false },
            destructivo = true,
        )
    }
}
