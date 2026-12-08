package com.lavanderiapro.ui.screens.respaldo

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lavanderiapro.ui.components.FilaDato
import com.lavanderiapro.ui.components.Insignia
import com.lavanderiapro.ui.components.LavanderiaTopBar
import com.lavanderiapro.ui.components.Tarjeta
import com.lavanderiapro.ui.components.TarjetaSeccion
import com.lavanderiapro.ui.theme.BpInfoSoft
import com.lavanderiapro.ui.theme.BpTextSecondary
import com.lavanderiapro.ui.theme.BpWarning
import com.lavanderiapro.ui.util.BotonPrincipal
import com.lavanderiapro.ui.util.DialogoConfirmacion

/**
 * Respaldo y restauración de `lav.db`.
 * El archivo se guarda donde el usuario elija (Documentos, Drive local, USB…).
 */
@Composable
fun RespaldoScreen(
    alVolver: () -> Unit,
    viewModel: RespaldoViewModel = viewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    var confirmarRestaurar by remember { mutableStateOf(false) }

    val crearRespaldo = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri -> uri?.let { viewModel.exportar(it) } }

    val abrirRespaldo = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { viewModel.importar(it) } }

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
                titulo = "Respaldo de datos",
                subtitulo = "Copia de seguridad de las órdenes",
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
                TarjetaSeccion(titulo = "Estado actual", icono = Icons.Rounded.FolderZip) {
                    FilaDato("Tamaño de la base de datos", estado.tamanoBase)
                    FilaDato("Órdenes guardadas", estado.cantidadOrdenes.toString())
                    Spacer(Modifier.height(8.dp))
                    Insignia(
                        texto = "Se recomienda respaldar al menos una vez por semana",
                        colorTexto = MaterialTheme.colorScheme.primary,
                        colorFondo = BpInfoSoft,
                    )
                }
            }

            item {
                BotonPrincipal(
                    texto = if (estado.ocupado) "Trabajando…" else "Guardar respaldo",
                    onClick = { crearRespaldo.launch(estado.nombreSugerido) },
                    habilitado = !estado.ocupado,
                    icono = Icons.Rounded.SaveAlt,
                    alto = 56,
                )
            }

            item {
                BotonPrincipal(
                    texto = "Restaurar un respaldo",
                    onClick = { confirmarRestaurar = true },
                    habilitado = !estado.ocupado,
                    icono = Icons.Rounded.Restore,
                    color = MaterialTheme.colorScheme.surface,
                    colorTexto = MaterialTheme.colorScheme.primary,
                    alto = 56,
                )
            }

            item {
                Tarjeta {
                    Text(
                        text = "Al restaurar se reemplazan TODAS las órdenes actuales por las del archivo elegido.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "El archivo de respaldo termina en .db y se guarda con la fecha del día. Guárdalo en un lugar seguro (correo, USB o la nube).",
                        style = MaterialTheme.typography.bodySmall,
                        color = BpTextSecondary,
                    )
                }
            }

            item {
                Tarjeta {
                    Text(
                        text = "Después de restaurar, cierra y vuelve a abrir la app para ver los datos restaurados.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BpWarning,
                    )
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    if (confirmarRestaurar) {
        DialogoConfirmacion(
            titulo = "¿Restaurar un respaldo?",
            mensaje = "Se reemplazarán las órdenes actuales por las del archivo que elijas. Esta acción no se puede deshacer.",
            textoConfirmar = "Elegir archivo",
            alConfirmar = {
                confirmarRestaurar = false
                abrirRespaldo.launch(arrayOf("application/octet-stream", "application/x-sqlite3", "*/*"))
            },
            alCerrar = { confirmarRestaurar = false },
            destructivo = true,
        )
    }
}
