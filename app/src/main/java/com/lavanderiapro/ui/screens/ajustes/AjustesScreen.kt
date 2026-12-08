package com.lavanderiapro.ui.screens.ajustes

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
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.PriceChange
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lavanderiapro.ui.components.Insignia
import com.lavanderiapro.ui.components.LavanderiaTopBar
import com.lavanderiapro.ui.components.LogoCircular
import com.lavanderiapro.ui.components.Tarjeta
import com.lavanderiapro.ui.components.TarjetaAccionGrande
import com.lavanderiapro.ui.components.TarjetaSeccion
import com.lavanderiapro.ui.theme.BpGold
import com.lavanderiapro.ui.theme.BpGoldSoft
import com.lavanderiapro.ui.theme.BpInfoSoft
import com.lavanderiapro.ui.theme.BpTurquoise
import com.lavanderiapro.ui.theme.BpTurquoiseContainer

@Composable
fun AjustesScreen(
    alVolver: () -> Unit,
    alPrecios: () -> Unit,
    alImpresora: () -> Unit,
    alRespaldo: () -> Unit,
    viewModel: AjustesViewModel = viewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Refresca precios/impresora cada vez que se vuelve a Ajustes.
    LaunchedEffect(Unit) { viewModel.cargar() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LavanderiaTopBar(
                titulo = "Ajustes",
                subtitulo = "Todo lo que puedes configurar",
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
                Tarjeta {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LogoCircular(texto = estado.negocio, tamano = 56)
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = estado.negocio,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (estado.impresora.isBlank()) "Sin impresora configurada" else estado.impresora,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Insignia(texto = "Local", colorTexto = BpGold, colorFondo = BpGoldSoft)
                    }
                }
            }

            item {
                TarjetaAccionGrande(
                    titulo = "Precios y servicios",
                    descripcion = "${estado.cantidadServicios} servicio(s) configurado(s)",
                    icono = Icons.Rounded.PriceChange,
                    onClick = alPrecios,
                )
            }
            item {
                TarjetaAccionGrande(
                    titulo = "Impresora y tickets",
                    descripcion = "Papel ${estado.papel}, logo, vista previa y prueba",
                    icono = Icons.Rounded.Print,
                    onClick = alImpresora,
                    insignia = if (estado.impresora.isBlank()) "Falta" else null,
                )
            }
            item {
                TarjetaAccionGrande(
                    titulo = "Respaldo de datos",
                    descripcion = "Guardar copia de seguridad o restaurar",
                    icono = Icons.Rounded.Backup,
                    onClick = alRespaldo,
                    colorIcono = BpTurquoise,
                    fondoIcono = BpTurquoiseContainer,
                )
            }

            item {
                TarjetaSeccion(titulo = "Sobre la app", icono = Icons.Rounded.Info) {
                    Text(
                        text = "Lavandería Pro funciona sin internet en este equipo. Solo WhatsApp usa datos o wifi.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.LocalLaundryService,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Insignia(
                            texto = "Datos guardados en el equipo",
                            colorTexto = MaterialTheme.colorScheme.primary,
                            colorFondo = BpInfoSoft,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Versión ${estado.version}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}
