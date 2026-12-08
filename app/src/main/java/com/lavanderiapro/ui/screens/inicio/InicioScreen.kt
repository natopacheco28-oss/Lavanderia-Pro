package com.lavanderiapro.ui.screens.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lavanderiapro.data.Moneda
import com.lavanderiapro.ui.components.GraficoDona
import com.lavanderiapro.ui.components.Insignia
import com.lavanderiapro.ui.components.LavanderiaTopBar
import com.lavanderiapro.ui.components.LeyendaGrafica
import com.lavanderiapro.ui.components.LogoCircular
import com.lavanderiapro.ui.components.Porcion
import com.lavanderiapro.ui.components.Tarjeta
import com.lavanderiapro.ui.components.TarjetaAccionGrande
import com.lavanderiapro.ui.components.TarjetaSeccion
import com.lavanderiapro.ui.theme.BpInfoSoft
import com.lavanderiapro.ui.theme.BpSuccess
import com.lavanderiapro.ui.theme.BpSuccessSoft
import com.lavanderiapro.ui.theme.BpTextSecondary
import com.lavanderiapro.ui.theme.BpTurquoise
import com.lavanderiapro.ui.theme.BpTurquoiseContainer
import com.lavanderiapro.ui.theme.BpWarning
import com.lavanderiapro.ui.theme.BpWarningSoft

@Composable
fun InicioScreen(
    alNuevaOrden: () -> Unit,
    alPendientes: () -> Unit,
    alListas: () -> Unit,
    alHistorial: () -> Unit,
    alCaja: () -> Unit,
    alAjustes: () -> Unit,
    viewModel: InicioViewModel = viewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }

    // Refresca los contadores cada vez que se vuelve al inicio.
    androidx.compose.runtime.LaunchedEffect(Unit) { viewModel.refrescar() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            LavanderiaTopBar(
                titulo = estado.negocio,
                subtitulo = "Panel del día",
                acciones = {
                    LogoCircular(texto = estado.negocio, tamano = 40)
                    Spacer(Modifier.padding(horizontal = 4.dp))
                },
            )
        },
    ) { relleno ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(relleno),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Tarjeta {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GraficoDona(
                            porciones = listOf(
                                Porcion("Pendientes", estado.pendientes.toFloat(), BpWarning),
                                Porcion("Listas", estado.listas.toFloat(), BpSuccess),
                            ),
                            textoCentro = (estado.pendientes + estado.listas).toString(),
                            subtextoCentro = "abiertas",
                        )
                        Spacer(Modifier.padding(horizontal = 8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Trabajo de hoy",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            LeyendaGrafica(
                                porciones = listOf(
                                    Porcion("Pendientes", estado.pendientes.toFloat(), BpWarning),
                                    Porcion("Listas", estado.listas.toFloat(), BpSuccess),
                                ),
                            )
                        }
                    }
                }
            }

            item {
                TarjetaSeccion(
                    titulo = "Caja del día",
                    subtitulo = "Cobros registrados hoy",
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cobrado",
                                style = MaterialTheme.typography.labelMedium,
                                color = BpTextSecondary,
                            )
                            Text(
                                text = Moneda.formato(estado.caja.cobradoEfectivo),
                                style = MaterialTheme.typography.headlineMedium,
                                color = BpSuccess,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Por cobrar",
                                style = MaterialTheme.typography.labelMedium,
                                color = BpTextSecondary,
                            )
                            Text(
                                text = Moneda.formato(estado.caja.porCobrar),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            item {
                TarjetaAccionGrande(
                    titulo = "Nueva orden",
                    descripcion = "Registrar ropa y anticipo",
                    icono = Icons.Rounded.AddCircle,
                    onClick = alNuevaOrden,
                    fondoIcono = BpInfoSoft,
                    insignia = "Nueva",
                )
            }
            item {
                TarjetaAccionGrande(
                    titulo = "Pendientes",
                    descripcion = "Órdenes que aún no están listas",
                    icono = Icons.Rounded.HourglassEmpty,
                    onClick = alPendientes,
                    colorIcono = BpWarning,
                    fondoIcono = BpWarningSoft,
                    insignia = if (estado.pendientes > 0) estado.pendientes.toString() else null,
                )
            }
            item {
                TarjetaAccionGrande(
                    titulo = "Listas para entregar",
                    descripcion = "Ropa lista, esperando al cliente",
                    icono = Icons.Rounded.CheckCircle,
                    onClick = alListas,
                    colorIcono = BpSuccess,
                    fondoIcono = BpSuccessSoft,
                    insignia = if (estado.listas > 0) estado.listas.toString() else null,
                )
            }
            item {
                TarjetaAccionGrande(
                    titulo = "Buscar / historial",
                    descripcion = "Por nombre, teléfono o folio",
                    icono = Icons.Rounded.Search,
                    onClick = alHistorial,
                    colorIcono = BpTurquoise,
                    fondoIcono = BpTurquoiseContainer,
                )
            }
            item {
                TarjetaAccionGrande(
                    titulo = "Caja de hoy",
                    descripcion = "Cobros, por cobrar y resumen",
                    icono = Icons.Rounded.Payments,
                    onClick = alCaja,
                    colorIcono = MaterialTheme.colorScheme.primary,
                    fondoIcono = BpInfoSoft,
                )
            }
            item {
                TarjetaAccionGrande(
                    titulo = "Ajustes",
                    descripcion = "Precios, impresora, tickets y respaldo",
                    icono = Icons.Rounded.Settings,
                    onClick = alAjustes,
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Insignia(
                        texto = "Funciona sin internet",
                        colorTexto = BpTurquoise,
                        colorFondo = BpTurquoiseContainer,
                        icono = Icons.Rounded.LocalLaundryService,
                    )
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}
