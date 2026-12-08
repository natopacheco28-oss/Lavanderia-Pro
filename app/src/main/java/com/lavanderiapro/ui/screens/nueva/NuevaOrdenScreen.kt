package com.lavanderiapro.ui.screens.nueva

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lavanderiapro.data.Moneda
import com.lavanderiapro.data.Servicio
import com.lavanderiapro.ui.components.FilaDato
import com.lavanderiapro.data.EstadoOrden
import com.lavanderiapro.ui.components.Insignia
import com.lavanderiapro.ui.components.InsigniaEstado
import com.lavanderiapro.ui.components.LavanderiaTopBar
import com.lavanderiapro.ui.components.Tarjeta
import com.lavanderiapro.ui.components.TarjetaSeccion
import com.lavanderiapro.ui.theme.BpInfoSoft
import com.lavanderiapro.ui.theme.BpSuccess
import com.lavanderiapro.ui.theme.BpTextSecondary
import com.lavanderiapro.ui.util.BotonPrincipal
import com.lavanderiapro.ui.util.CampoLavanderia
import com.lavanderiapro.ui.util.DialogoConfirmacion

@Composable
fun NuevaOrdenScreen(
    alVolver: () -> Unit,
    alVerOrden: (Long) -> Unit,
    alWhatsApp: (texto: String, telefono: String?) -> Unit,
    viewModel: NuevaOrdenViewModel = viewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    var servicioElegido by remember { mutableStateOf<Servicio?>(null) }
    var confirmarLimpiar by remember { mutableStateOf(false) }

    LaunchedEffect(mensaje) {
        mensaje?.let {
            snackbarHost.showSnackbar(it)
            viewModel.descartarMensaje()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            LavanderiaTopBar(
                titulo = "Nueva orden",
                subtitulo = "Paso 1: cliente · Paso 2: ropa · Paso 3: guardar",
                alVolver = alVolver,
            )
        },
    ) { relleno ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(relleno),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                TarjetaSeccion(titulo = "Datos del cliente", icono = Icons.Rounded.Person) {
                    CampoLavanderia(
                        valor = estado.cliente,
                        alCambiar = viewModel::cambiarCliente,
                        etiqueta = "Nombre del cliente",
                        icono = Icons.Rounded.Person,
                        accionIme = ImeAction.Next,
                    )
                    Spacer(Modifier.height(12.dp))
                    CampoLavanderia(
                        valor = estado.telefono,
                        alCambiar = viewModel::cambiarTelefono,
                        etiqueta = "Teléfono (opcional)",
                        apoyo = "10 dígitos, para enviar el ticket por WhatsApp",
                        icono = Icons.Rounded.Phone,
                        tipoTeclado = KeyboardType.Phone,
                        accionIme = ImeAction.Done,
                    )
                }
            }

            item {
                TarjetaSeccion(
                    titulo = "Ropa y servicios",
                    icono = Icons.Rounded.LocalLaundryService,
                    subtitulo = "Toca un servicio para agregarlo a la orden",
                ) {
                    if (estado.servicios.isEmpty()) {
                        Text(
                            text = "No hay servicios cargados. Agrégalos en Ajustes › Precios.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BpTextSecondary,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        estado.servicios.forEach { servicio ->
                            BotonServicio(servicio = servicio) { servicioElegido = servicio }
                        }
                    }
                }
            }

            if (estado.lineas.isNotEmpty()) {
                item {
                    TarjetaSeccion(
                        titulo = "Detalle de la orden",
                        subtitulo = "${estado.lineas.size} servicio(s) agregado(s)",
                    ) {
                        estado.lineas.forEachIndexed { indice, linea ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = linea.nombre,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = cantidadLegible(linea) + " × " + Moneda.formato(linea.precioUnitario),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BpTextSecondary,
                                    )
                                }
                                Text(
                                    text = Moneda.formato(linea.importe),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                IconButton(onClick = { viewModel.quitarLinea(indice) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Quitar ${linea.nombre}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Tarjeta {
                    FilaDato("Total de la orden", Moneda.formato(estado.total), destacado = true)
                    Spacer(Modifier.height(12.dp))
                    CampoLavanderia(
                        valor = estado.anticipo,
                        alCambiar = viewModel::cambiarAnticipo,
                        etiqueta = "Anticipo recibido (opcional)",
                        apoyo = "Déjalo vacío si el cliente no deja dinero ahora",
                        icono = Icons.Rounded.Savings,
                        tipoTeclado = KeyboardType.Decimal,
                        accionIme = ImeAction.Done,
                        error = estado.anticipo.isNotBlank() && estado.anticipoSolicitado > estado.total,
                    )
                    Spacer(Modifier.height(8.dp))
                    FilaDato("Anticipo", Moneda.formato(estado.anticipoSolicitado))
                    FilaDato("Resta por cobrar", Moneda.formato(estado.saldo), destacado = true)
                }
            }

            item {
                BotonPrincipal(
                    texto = if (estado.guardando) "Guardando…" else "Guardar orden",
                    onClick = viewModel::guardar,
                    habilitado = estado.puedeGuardar,
                    icono = Icons.Rounded.CheckCircle,
                    alto = 56,
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { confirmarLimpiar = true },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Vaciar", style = MaterialTheme.typography.titleSmall)
                    }
                    OutlinedButton(
                        onClick = alVolver,
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text("Volver", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
            item {
                Insignia(
                    texto = "Los datos se guardan en este equipo, sin internet",
                    colorTexto = MaterialTheme.colorScheme.primary,
                    colorFondo = BpInfoSoft,
                )
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    // ── Diálogo de cantidad ──────────────────────────────────────────────
    servicioElegido?.let { servicio ->
        DialogoCantidad(
            servicio = servicio,
            alCancelar = { servicioElegido = null },
            alAceptar = { cantidad ->
                viewModel.agregarServicio(servicio, cantidad)
                servicioElegido = null
            },
        )
    }

    if (confirmarLimpiar) {
        DialogoConfirmacion(
            titulo = "¿Vaciar la orden?",
            mensaje = "Se quitarán todos los servicios agregados. El nombre del cliente se mantiene.",
            textoConfirmar = "Sí, vaciar",
            alConfirmar = {
                viewModel.quitarTodo()
                confirmarLimpiar = false
            },
            alCerrar = { confirmarLimpiar = false },
            destructivo = true,
        )
    }

    // ── Orden guardada: ofrecer ir al detalle o enviar por WhatsApp ──────
    estado.ordenGuardada?.let { folio ->
        AlertDialog(
            onDismissRequest = {},
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            icon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = BpSuccess) },
            title = { Text(text = "Orden #$folio guardada") },
            text = {
                Column {
                    Text(
                        text = "Total ${Moneda.formato(estado.total)} · Anticipo ${Moneda.formato(estado.anticipoSolicitado)} · Resta ${Moneda.formato(estado.saldo)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    InsigniaEstado(estado = EstadoOrden.PENDIENTE)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.olvidarOrdenGuardada()
                        alVerOrden(folio)
                    },
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text("Ver la orden")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    val texto = viewModel.textoWhatsApp()
                    viewModel.olvidarOrdenGuardada()
                    if (texto.isNotBlank()) alWhatsApp(texto, null)
                }) {
                    Text("Enviar por WhatsApp")
                }
            },
        )
    }
}

private fun cantidadLegible(linea: LineaServicio): String {
    val cantidad = if (linea.cantidad % 1.0 == 0.0) {
        linea.cantidad.toInt().toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", linea.cantidad).trimEnd('0').trimEnd('.')
    }
    return if (linea.porKilo) "$cantidad kg" else "$cantidad pza"
}

@Composable
private fun BotonServicio(servicio: Servicio, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = servicio.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (servicio.porKilo) "Se cobra por kilo" else "Se cobra por pieza",
                    style = MaterialTheme.typography.bodySmall,
                    color = BpTextSecondary,
                )
            }
            Text(
                text = Moneda.formato(servicio.precio) + if (servicio.porKilo) "/kg" else "",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun DialogoCantidad(
    servicio: Servicio,
    alCancelar: () -> Unit,
    alAceptar: (Double) -> Unit,
) {
    var texto by remember { mutableStateOf("") }
    val valor = Moneda.parsear(texto)
    AlertDialog(
        onDismissRequest = alCancelar,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                if (servicio.porKilo) "¿Cuántos kilos?" else "¿Cuántas piezas?",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column {
                Text(
                    text = servicio.nombre + " · " + Moneda.formato(servicio.precio) +
                        if (servicio.porKilo) " por kilo" else " por pieza",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                CampoLavanderia(
                    valor = texto,
                    alCambiar = { nuevo ->
                        texto = nuevo.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(8)
                    },
                    etiqueta = if (servicio.porKilo) "Kilos" else "Piezas",
                    apoyo = valor?.let { "Importe: " + Moneda.formato(it * servicio.precio) },
                    error = texto.isNotBlank() && valor == null,
                    tipoTeclado = if (servicio.porKilo) KeyboardType.Decimal else KeyboardType.Number,
                    accionIme = ImeAction.Done,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { valor?.let(alAceptar) }, enabled = valor != null) {
                Text("Agregar", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = alCancelar) {
                Text("Cancelar", color = BpTextSecondary)
            }
        },
    )
}
