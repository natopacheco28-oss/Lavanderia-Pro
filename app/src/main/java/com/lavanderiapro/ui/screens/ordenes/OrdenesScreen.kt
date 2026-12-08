package com.lavanderiapro.ui.screens.ordenes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lavanderiapro.data.Moneda
import com.lavanderiapro.ui.components.LavanderiaTopBar
import com.lavanderiapro.ui.components.OrdenCard
import com.lavanderiapro.ui.components.Tarjeta
import com.lavanderiapro.ui.navigation.FILTRO_HISTORIAL
import com.lavanderiapro.ui.navigation.FILTRO_LISTAS
import com.lavanderiapro.ui.navigation.FILTRO_PENDIENTES
import com.lavanderiapro.ui.util.CampoLavanderia
import com.lavanderiapro.ui.util.EstadoVacio
import com.lavanderiapro.ui.theme.BpTextSecondary

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun OrdenesScreen(
    filtroInicial: String,
    alVolver: () -> Unit,
    alDetalle: (Long) -> Unit,
    viewModel: OrdenesViewModel = viewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(filtroInicial) { viewModel.cargar(filtroInicial) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LavanderiaTopBar(
                titulo = estado.titulo,
                subtitulo = "${estado.ordenes.size} orden(es)",
                alVolver = alVolver,
                acciones = {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 12.dp).size(24.dp),
                    )
                },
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
                    CampoLavanderia(
                        valor = estado.busqueda,
                        alCambiar = viewModel::cambiarBusqueda,
                        etiqueta = "Buscar cliente, teléfono o folio",
                        icono = Icons.Rounded.Search,
                        tipoTeclado = KeyboardType.Text,
                        accionIme = ImeAction.Search,
                        apoyo = "Ejemplo: María, 9841234567 o 12",
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChipFiltro("Pendientes", FILTRO_PENDIENTES, estado.filtro, viewModel::cambiarFiltro)
                        ChipFiltro("Listas", FILTRO_LISTAS, estado.filtro, viewModel::cambiarFiltro)
                        ChipFiltro("Historial", FILTRO_HISTORIAL, estado.filtro, viewModel::cambiarFiltro)
                    }
                }
            }

            if (estado.ordenes.isNotEmpty()) {
                item {
                    Tarjeta {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(text = "Total", style = MaterialTheme.typography.labelMedium, color = BpTextSecondary)
                                Text(
                                    text = Moneda.formato(estado.totalFiltrado),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = "Por cobrar", style = MaterialTheme.typography.labelMedium, color = BpTextSecondary)
                                Text(
                                    text = Moneda.formato(estado.totalPorCobrar),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            if (!estado.cargando && estado.ordenes.isEmpty()) {
                item {
                    Tarjeta {
                        EstadoVacio(
                            titulo = "No hay órdenes",
                            mensaje = if (estado.busqueda.isBlank()) {
                                "Cuando registres una orden aparecerá aquí."
                            } else {
                                "No encontramos coincidencias para “${estado.busqueda}”."
                            },
                            icono = Icons.Rounded.SearchOff,
                        )
                    }
                }
            }

            items(estado.ordenes, key = { it.id }) { orden ->
                OrdenCard(orden = orden, onClick = { alDetalle(orden.id) })
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun ChipFiltro(
    texto: String,
    valor: String,
    seleccionado: String,
    alElegir: (String) -> Unit,
) {
    val activo = valor == seleccionado
    FilterChip(
        selected = activo,
        onClick = { alElegir(valor) },
        label = { Text(texto, style = MaterialTheme.typography.labelLarge) },
        shape = MaterialTheme.shapes.small,
        leadingIcon = iconoDeFiltro(valor),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
            selectedTrailingIconColor = MaterialTheme.colorScheme.primary,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            labelColor = BpTextSecondary,
            leadingIconColor = BpTextSecondary,
            trailingIconColor = BpTextSecondary,
        ),
    )
}

/** Icono de acento para cada filtro; "Historial" no lleva icono. */
@Composable
private fun iconoDeFiltro(valor: String): (@Composable () -> Unit)? = when (valor) {
    FILTRO_PENDIENTES -> {
        { Icon(Icons.Rounded.HourglassEmpty, contentDescription = null, modifier = Modifier.size(18.dp)) }
    }
    FILTRO_LISTAS -> {
        { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp)) }
    }
    else -> null
}
