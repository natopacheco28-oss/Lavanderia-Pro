package com.lavanderiapro.ui.screens.precios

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lavanderiapro.data.Moneda
import com.lavanderiapro.data.Servicio
import com.lavanderiapro.ui.components.AccionTopBar
import com.lavanderiapro.ui.components.Insignia
import com.lavanderiapro.ui.components.LavanderiaTopBar
import com.lavanderiapro.ui.components.Tarjeta
import com.lavanderiapro.ui.theme.BpGold
import com.lavanderiapro.ui.theme.BpGoldSoft
import com.lavanderiapro.ui.theme.BpInfoSoft
import com.lavanderiapro.ui.theme.BpTextSecondary
import com.lavanderiapro.ui.util.CampoLavanderia
import com.lavanderiapro.ui.util.DialogoConfirmacion

@Composable
fun PreciosScreen(
    alVolver: () -> Unit,
    viewModel: PreciosViewModel = viewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val formulario by viewModel.formulario.collectAsStateWithLifecycle()
    val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    var borrarServicio by remember { mutableStateOf<Servicio?>(null) }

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
                titulo = "Precios y servicios",
                subtitulo = "Cambia lo que cobras por cada servicio",
                alVolver = alVolver,
                acciones = { AccionTopBar(Icons.Rounded.Add, "Nuevo servicio", viewModel::abrirNuevo) },
            )
        },
    ) { relleno ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(relleno),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Insignia(
                    texto = "Los precios nuevos se aplican a las órdenes que registres desde ahora",
                    colorTexto = MaterialTheme.colorScheme.primary,
                    colorFondo = BpInfoSoft,
                )
            }

            if (estado.servicios.isEmpty()) {
                item {
                    Tarjeta {
                        Text(
                            text = "Todavía no hay servicios. Toca + para agregar el primero.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BpTextSecondary,
                        )
                    }
                }
            }

            items(estado.servicios, key = { it.id }) { servicio ->
                Tarjeta {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.LocalLaundryService,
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
                                text = (if (servicio.porKilo) "Por kilo" else "Por pieza") +
                                    " · " + Moneda.formato(servicio.precio),
                                style = MaterialTheme.typography.bodySmall,
                                color = BpTextSecondary,
                            )
                        }
                        IconButton(onClick = { viewModel.abrirEdicion(servicio) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar ${servicio.nombre}", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { borrarServicio = servicio }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Borrar ${servicio.nombre}", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = viewModel::abrirNuevo,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Agregar servicio", style = MaterialTheme.typography.titleMedium)
                }
            }
            item {
                Insignia(
                    texto = "Sugerencia: marca “por kilo” solo para ropa que se pesa",
                    colorTexto = BpGold,
                    colorFondo = BpGoldSoft,
                )
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    formulario?.let { datos ->
        AlertDialog(
            onDismissRequest = viewModel::cerrarFormulario,
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    if (datos.id == 0L) "Nuevo servicio" else "Editar servicio",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CampoLavanderia(
                        valor = datos.nombre,
                        alCambiar = viewModel::cambiarNombre,
                        etiqueta = "Nombre del servicio",
                        placeholder = "Ej. Edredón",
                        accionIme = ImeAction.Next,
                    )
                    CampoLavanderia(
                        valor = datos.precio,
                        alCambiar = viewModel::cambiarPrecio,
                        etiqueta = "Precio",
                        apoyo = datos.precioValido?.let { "Se cobrará " + Moneda.formato(it) },
                        icono = null,
                        tipoTeclado = KeyboardType.Decimal,
                        accionIme = ImeAction.Done,
                        error = datos.precio.isNotBlank() && datos.precioValido == null,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Se cobra por kilo", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (datos.porKilo) "Se pide el peso al vender" else "Se pide la cantidad de piezas",
                                style = MaterialTheme.typography.bodySmall,
                                color = BpTextSecondary,
                            )
                        }
                        Switch(checked = datos.porKilo, onCheckedChange = viewModel::cambiarPorKilo)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::guardar, enabled = datos.valido) {
                    Text("Guardar", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cerrarFormulario) {
                    Text("Cancelar", color = BpTextSecondary)
                }
            },
        )
    }

    borrarServicio?.let { servicio ->
        DialogoConfirmacion(
            titulo = "¿Borrar “${servicio.nombre}”?",
            mensaje = "Dejará de aparecer en las órdenes nuevas. Las órdenes ya guardadas no cambian.",
            textoConfirmar = "Sí, borrar",
            alConfirmar = {
                viewModel.borrar(servicio)
                borrarServicio = null
            },
            alCerrar = { borrarServicio = null },
            destructivo = true,
        )
    }
}
