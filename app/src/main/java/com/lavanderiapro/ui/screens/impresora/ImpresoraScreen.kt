package com.lavanderiapro.ui.screens.impresora

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SettingsBluetooth
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lavanderiapro.data.ConfigImpresora
import com.lavanderiapro.ui.components.AccionTopBar
import com.lavanderiapro.ui.components.Insignia
import com.lavanderiapro.ui.components.LavanderiaTopBar
import com.lavanderiapro.ui.components.TarjetaSeccion
import com.lavanderiapro.ui.theme.BpInfoSoft
import com.lavanderiapro.ui.theme.BpSuccess
import com.lavanderiapro.ui.theme.BpSuccessSoft
import com.lavanderiapro.ui.theme.BpSurfaceVariant
import com.lavanderiapro.ui.theme.BpTextSecondary
import com.lavanderiapro.ui.theme.BpWarning
import com.lavanderiapro.ui.theme.BpWarningSoft
import com.lavanderiapro.ui.theme.TicketPreviewTextStyle
import com.lavanderiapro.ui.util.BotonPrincipal
import com.lavanderiapro.ui.util.CampoLavanderia
import com.lavanderiapro.ui.util.DialogoConfirmacion
import com.lavanderiapro.ui.util.FilaSeleccionable

/**
 * Pantalla "Impresora y tickets".
 * Cada ajuste se guarda al instante en `cfg` y la vista previa se actualiza sola.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ImpresoraScreen(
    alVolver: () -> Unit,
    viewModel: ImpresoraViewModel = viewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    val contexto = LocalContext.current
    var confirmarQuitarLogo by remember { mutableStateOf(false) }

    val permisoBluetooth = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { concedido -> viewModel.alResponderPermiso(concedido) }

    val elegirLogo = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let { viewModel.guardarLogo(it) } }

    LaunchedEffect(mensaje) {
        mensaje?.let {
            snackbarHost.showSnackbar(it)
            viewModel.descartarMensaje()
        }
    }

    // Al volver de los ajustes de Bluetooth del sistema se refresca el estado.
    LifecycleResumeEffect(Unit) {
        viewModel.refrescarEstadoBluetooth()
        onPauseOrDispose { }
    }

    val config = estado.config

    fun pedirPermiso() {
        if (estado.bluetoothDisponible && !estado.permisoConcedido) {
            permisoBluetooth.launch(android.Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            viewModel.refrescarEstadoBluetooth()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            LavanderiaTopBar(
                titulo = "Impresora y tickets",
                subtitulo = "Se guarda automáticamente",
                alVolver = alVolver,
                acciones = {
                    AccionTopBar(Icons.Rounded.Refresh, "Actualizar Bluetooth", viewModel::refrescarEstadoBluetooth)
                },
            )
        },
    ) { relleno ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(relleno),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ── 1. Impresora ────────────────────────────────────────────
            item {
                TarjetaSeccion(
                    titulo = "Impresora",
                    icono = Icons.Rounded.Print,
                    subtitulo = "Impresora térmica Bluetooth de 58 u 80 mm",
                ) {
                    EstadoBluetooth(
                        encendido = estado.bluetoothEncendido,
                        permiso = estado.permisoConcedido,
                        disponible = estado.bluetoothDisponible,
                        impresoraElegida = config.nombreImpresora,
                        mac = config.mac,
                    )
                    Spacer(Modifier.height(16.dp))

                    if (!estado.bluetoothDisponible) {
                        Aviso(
                            texto = "Este equipo no tiene Bluetooth disponible. La impresión no funcionará, pero puedes usar WhatsApp y el resto de la app.",
                            colorTexto = MaterialTheme.colorScheme.error,
                            colorFondo = MaterialTheme.colorScheme.errorContainer,
                        )
                        Spacer(Modifier.height(12.dp))
                    }

                    if (!estado.permisoConcedido && estado.bluetoothDisponible) {
                        Aviso(
                            texto = "Para usar la impresora hay que dar permiso de Bluetooth. Toca el botón y acepta.",
                            colorTexto = BpWarning,
                            colorFondo = BpWarningSoft,
                        )
                        Spacer(Modifier.height(12.dp))
                        BotonPrincipal(
                            texto = "Dar permiso de Bluetooth",
                            onClick = { pedirPermiso() },
                            icono = Icons.Rounded.Bluetooth,
                        )
                        Spacer(Modifier.height(12.dp))
                    }

                    if (!estado.bluetoothEncendido) {
                        Aviso(
                            texto = "El Bluetooth está apagado. Enciéndelo para imprimir.",
                            colorTexto = BpWarning,
                            colorFondo = BpWarningSoft,
                        )
                        Spacer(Modifier.height(12.dp))
                    }

                    OutlinedButton(
                        onClick = {
                            contexto.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Icon(Icons.Rounded.SettingsBluetooth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Abrir ajustes de Bluetooth", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Impresoras vinculadas",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Si no aparece tu impresora, vincúlala primero en los ajustes de Bluetooth del equipo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BpTextSecondary,
                    )
                    Spacer(Modifier.height(8.dp))

                    if (estado.impresoras.isEmpty()) {
                        Aviso(
                            texto = if (!estado.permisoConcedido) {
                                "Falta el permiso para ver las impresoras vinculadas."
                            } else if (!estado.bluetoothEncendido) {
                                "Enciende el Bluetooth para ver tus impresoras."
                            } else {
                                "No hay impresoras vinculadas todavía."
                            },
                            colorTexto = BpTextSecondary,
                            colorFondo = BpSurfaceVariant,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            estado.impresoras.forEach { vinculada ->
                                FilaSeleccionable(
                                    titulo = vinculada.nombre,
                                    subtitulo = vinculada.mac,
                                    seleccionada = vinculada.mac.equals(config.mac, ignoreCase = true),
                                    onClick = { viewModel.elegirImpresora(vinculada) },
                                    icono = Icons.Rounded.Print,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    BotonPrincipal(
                        texto = if (estado.imprimiendo) "Enviando…" else "Imprimir prueba",
                        onClick = viewModel::imprimirPrueba,
                        icono = Icons.Rounded.Print,
                        habilitado = !estado.imprimiendo,
                    )
                }
            }

            // ── 2. Papel ────────────────────────────────────────────────
            item {
                TarjetaSeccion(
                    titulo = "Papel y copias",
                    icono = Icons.Rounded.Receipt,
                    subtitulo = "Ajusta el papel según tu impresora",
                ) {
                    Text(text = "Ancho del papel", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = config.ancho == ConfigImpresora.ANCHO_58,
                            onClick = { viewModel.cambiarAncho(ConfigImpresora.ANCHO_58) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        ) {
                            Text("58 mm (32)", style = MaterialTheme.typography.labelLarge)
                        }
                        SegmentedButton(
                            selected = config.ancho == ConfigImpresora.ANCHO_80,
                            onClick = { viewModel.cambiarAncho(ConfigImpresora.ANCHO_80) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        ) {
                            Text("80 mm (48)", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Contador(
                        etiqueta = "Copias del ticket",
                        valor = config.copias.toString(),
                        apoyo = "De 1 a 3 copias por ticket",
                        alRestar = { viewModel.cambiarCopias(config.copias - 1) },
                        alSumar = { viewModel.cambiarCopias(config.copias + 1) },
                        puedeRestar = config.copias > 1,
                        puedeSumar = config.copias < ConfigImpresora.MAX_COPIAS,
                    )
                    Spacer(Modifier.height(16.dp))
                    Contador(
                        etiqueta = "Líneas de avance al final",
                        valor = config.lineasAvance.toString(),
                        apoyo = "Espacio para cortar el papel sin cortar el texto",
                        alRestar = { viewModel.cambiarLineasAvance(config.lineasAvance - 1) },
                        alSumar = { viewModel.cambiarLineasAvance(config.lineasAvance + 1) },
                        puedeRestar = config.lineasAvance > 0,
                        puedeSumar = config.lineasAvance < ConfigImpresora.MAX_AVANCE,
                    )
                }
            }

            // ── 3. Datos del ticket ─────────────────────────────────────
            item {
                TarjetaSeccion(
                    titulo = "Datos del negocio",
                    icono = Icons.Rounded.Settings,
                    subtitulo = "Aparecen en el encabezado de cada ticket",
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CampoLavanderia(
                            valor = config.negocio,
                            alCambiar = viewModel::cambiarNegocio,
                            etiqueta = "Nombre del negocio",
                            placeholder = "Lavandería",
                            accionIme = ImeAction.Next,
                        )
                        CampoLavanderia(
                            valor = config.dir,
                            alCambiar = viewModel::cambiarDireccion,
                            etiqueta = "Dirección",
                            placeholder = "Calle, número, colonia",
                            apoyo = "Puedes dejarla vacía",
                            accionIme = ImeAction.Next,
                        )
                        CampoLavanderia(
                            valor = config.fono,
                            alCambiar = viewModel::cambiarTelefono,
                            etiqueta = "Teléfono del negocio",
                            tipoTeclado = KeyboardType.Phone,
                            accionIme = ImeAction.Next,
                        )
                        CampoLavanderia(
                            valor = config.pie,
                            alCambiar = viewModel::cambiarPie,
                            etiqueta = "Mensaje de pie",
                            apoyo = "Ej. ¡Gracias por su preferencia!",
                            lineas = 2,
                            accionIme = ImeAction.Default,
                        )
                        CampoLavanderia(
                            valor = config.politicas,
                            alCambiar = viewModel::cambiarPoliticas,
                            etiqueta = "Políticas de entrega",
                            apoyo = "Ej. Ropa no recogida en 30 días causa pérdida del anticipo",
                            lineas = 3,
                            accionIme = ImeAction.Default,
                        )
                    }
                }
            }

            // ── 4. Interruptores del ticket ─────────────────────────────
            item {
                TarjetaSeccion(
                    titulo = "Qué mostrar en el ticket",
                    icono = Icons.Rounded.Receipt,
                ) {
                    Interruptor(
                        titulo = "Mostrar la fecha",
                        descripcion = "Fecha y hora de la orden",
                        activo = config.mostrarFecha,
                        alCambiar = viewModel::cambiarMostrarFecha,
                    )
                    Interruptor(
                        titulo = "Mostrar teléfono del cliente",
                        descripcion = "Útil para localizarlo",
                        activo = config.mostrarTelefonoCliente,
                        alCambiar = viewModel::cambiarMostrarTelefonoCliente,
                    )
                    Interruptor(
                        titulo = "Mostrar saldo pendiente",
                        descripcion = "Total, pagado y resta por cobrar",
                        activo = config.mostrarSaldo,
                        alCambiar = viewModel::cambiarMostrarSaldo,
                    )
                }
            }

            // ── 5. Logo ─────────────────────────────────────────────────
            item {
                TarjetaSeccion(
                    titulo = "Logo del ticket",
                    icono = Icons.Rounded.AddPhotoAlternate,
                    subtitulo = "Opcional · se imprime en blanco y negro",
                ) {
                    if (estado.tieneLogo) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Insignia(
                                texto = "Logo cargado",
                                colorTexto = BpSuccess,
                                colorFondo = BpSuccessSoft,
                            )
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { confirmarQuitarLogo = true }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(4.dp))
                                Text("Quitar", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    } else {
                        Text(
                            text = "Puedes elegir una imagen de tu equipo. Se ajusta al ancho del papel y se imprime en blanco y negro.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BpTextSecondary,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            elegirLogo.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (estado.tieneLogo) "Cambiar logo" else "Elegir logo del equipo",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // ── 6. Vista previa ─────────────────────────────────────────
            item {
                TarjetaSeccion(
                    titulo = "Vista previa",
                    subtitulo = "Así se verá el ticket en ${config.etiquetaPapel} · " +
                        "${config.caracteresPorLinea} caracteres por línea",
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 200.dp, max = 520.dp)
                                .background(BpSurfaceVariant.copy(alpha = 0.35f))
                                .padding(12.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Text(
                                text = estado.vistaPrevia,
                                style = TicketPreviewTextStyle,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Insignia(
                        texto = "La misma configuración se usa al imprimir y al enviar por WhatsApp",
                        colorTexto = MaterialTheme.colorScheme.primary,
                        colorFondo = BpInfoSoft,
                    )
                }
            }

            item {
                Aviso(
                    texto = "Los ajustes se guardan solos. No necesitas tocar un botón de guardar.",
                    colorTexto = BpTextSecondary,
                    colorFondo = BpSurfaceVariant,
                )
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    if (confirmarQuitarLogo) {
        DialogoConfirmacion(
            titulo = "¿Quitar el logo?",
            mensaje = "El ticket seguirá imprimiéndose, solo que sin imagen en el encabezado.",
            textoConfirmar = "Sí, quitar",
            alConfirmar = {
                viewModel.quitarLogo()
                confirmarQuitarLogo = false
            },
            alCerrar = { confirmarQuitarLogo = false },
            destructivo = true,
        )
    }
}

@Composable
private fun EstadoBluetooth(
    encendido: Boolean,
    permiso: Boolean,
    disponible: Boolean,
    impresoraElegida: String,
    mac: String,
) {
    val (texto, icono) = when {
        !disponible -> "Sin Bluetooth" to Icons.Rounded.BluetoothDisabled
        !permiso -> "Falta el permiso de Bluetooth" to Icons.Rounded.BluetoothSearching
        !encendido -> "Bluetooth apagado" to Icons.Rounded.BluetoothDisabled
        mac.isBlank() -> "Bluetooth listo · sin impresora elegida" to Icons.Rounded.Bluetooth
        else -> "Conectado a: $impresoraElegida" to Icons.Rounded.Bluetooth
    }
    val (colorTexto, colorFondo) = when {
        !disponible || !encendido -> BpWarning to BpWarningSoft
        !permiso || mac.isBlank() -> BpWarning to BpWarningSoft
        else -> BpSuccess to BpSuccessSoft
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(colorFondo, MaterialTheme.shapes.medium),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icono, contentDescription = null, tint = colorTexto, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = texto,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (mac.isNotBlank()) {
                Text(mac, style = MaterialTheme.typography.bodySmall, color = BpTextSecondary)
            }
        }
    }
}

@Composable
private fun Aviso(
    texto: String,
    colorTexto: androidx.compose.ui.graphics.Color,
    colorFondo: androidx.compose.ui.graphics.Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colorFondo,
        shape = MaterialTheme.shapes.small,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = texto,
                style = MaterialTheme.typography.bodySmall,
                color = colorTexto,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun Contador(
    etiqueta: String,
    valor: String,
    apoyo: String,
    alRestar: () -> Unit,
    alSumar: () -> Unit,
    puedeRestar: Boolean,
    puedeSumar: Boolean,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = etiqueta, style = MaterialTheme.typography.titleSmall)
            Text(text = apoyo, style = MaterialTheme.typography.bodySmall, color = BpTextSecondary)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = alRestar, enabled = puedeRestar) {
                Icon(Icons.Rounded.Remove, contentDescription = "Quitar uno a $etiqueta")
            }
            Text(
                text = valor,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            IconButton(onClick = alSumar, enabled = puedeSumar) {
                Icon(Icons.Rounded.Add, contentDescription = "Sumar uno a $etiqueta")
            }
        }
    }
}

@Composable
private fun Interruptor(
    titulo: String,
    descripcion: String,
    activo: Boolean,
    alCambiar: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = titulo, style = MaterialTheme.typography.titleSmall)
            Text(text = descripcion, style = MaterialTheme.typography.bodySmall, color = BpTextSecondary)
        }
        Switch(checked = activo, onCheckedChange = alCambiar)
    }
}
