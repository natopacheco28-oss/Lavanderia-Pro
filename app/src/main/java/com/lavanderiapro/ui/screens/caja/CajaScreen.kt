package com.lavanderiapro.ui.screens.caja

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Receipt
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
import com.lavanderiapro.data.EstadoOrden
import com.lavanderiapro.data.Moneda
import com.lavanderiapro.ui.components.AccionTopBar
import com.lavanderiapro.ui.components.BarrasHorizontales
import com.lavanderiapro.ui.components.FilaDato
import com.lavanderiapro.ui.components.GraficoDona
import com.lavanderiapro.ui.components.Insignia
import com.lavanderiapro.ui.components.LavanderiaTopBar
import com.lavanderiapro.ui.components.LeyendaGrafica
import com.lavanderiapro.ui.components.OrdenCard
import com.lavanderiapro.ui.components.Porcion
import com.lavanderiapro.ui.components.Tarjeta
import com.lavanderiapro.ui.components.TarjetaSeccion
import com.lavanderiapro.ui.components.colorDeEstado
import com.lavanderiapro.ui.theme.BpChartColors
import com.lavanderiapro.ui.theme.BpGold
import com.lavanderiapro.ui.theme.BpGoldSoft
import com.lavanderiapro.ui.theme.BpSuccess
import com.lavanderiapro.ui.theme.BpTextSecondary
import com.lavanderiapro.ui.util.EstadoVacio

@Composable
fun CajaScreen(
    alVolver: () -> Unit,
    alDetalle: (Long) -> Unit,
    viewModel: CajaViewModel = viewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refrescar() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LavanderiaTopBar(
                titulo = "Caja de hoy",
                subtitulo = "Movimientos desde las 00:00",
                alVolver = alVolver,
                acciones = {
                    AccionTopBar(Icons.Rounded.Refresh, "Actualizar", viewModel::refrescar)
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Cobrado hoy", style = MaterialTheme.typography.labelMedium, color = BpTextSecondary)
                            Text(
                                text = Moneda.formato(estado.caja.cobradoEfectivo),
                                style = MaterialTheme.typography.displaySmall,
                                color = BpSuccess,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Órdenes creadas: ${estado.caja.cantidadOrdenes} · Facturado ${Moneda.formato(estado.caja.totalCreado)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = BpTextSecondary,
                            )
                        }
                        GraficoDona(
                            porciones = listOf(
                                Porcion("Cobrado", estado.caja.cobradoEfectivo.toFloat(), BpSuccess),
                                Porcion("Por cobrar", estado.caja.porCobrar.toFloat(), BpGold),
                            ),
                            textoCentro = Moneda.formato(estado.caja.cobradoEfectivo + estado.caja.porCobrar),
                            subtextoCentro = "total",
                            modifier = Modifier,
                        )
                    }
                }
            }

            item {
                TarjetaSeccion(titulo = "Resumen del día", icono = Icons.Rounded.Payments) {
                    FilaDato("Cobrado (efectivo y anticipos)", Moneda.formato(estado.caja.cobradoEfectivo), colorValor = BpSuccess, destacado = true)
                    FilaDato("Por cobrar en órdenes abiertas", Moneda.formato(estado.caja.porCobrar), destacado = true)
                    FilaDato("Pendientes", "${estado.caja.cantidadPendientes} orden(es)")
                    FilaDato("Listas", "${estado.caja.cantidadListas} orden(es)")
                }
            }

            item {
                TarjetaSeccion(titulo = "Órdenes por estado", subtitulo = "Todas las órdenes registradas") {
                    val porciones = EstadoOrden.entries.map { e ->
                        Porcion(e.etiqueta, (estado.conteoEstados[e] ?: 0).toFloat(), colorDeEstado(e))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GraficoDona(
                            porciones = porciones,
                            textoCentro = porciones.fold(0f) { suma, porcion -> suma + porcion.valor }.toInt().toString(),
                            subtextoCentro = "órdenes",
                        )
                        Spacer(Modifier.padding(horizontal = 8.dp))
                        LeyendaGrafica(porciones = porciones, modifier = Modifier.weight(1f))
                    }
                }
            }

            if (estado.cobrosPorServicio.isNotEmpty()) {
                item {
                    TarjetaSeccion(titulo = "Servicios cobrados hoy", subtitulo = "Monto facturado por tipo de servicio") {
                        BarrasHorizontales(
                            datos = estado.cobrosPorServicio.mapIndexed { i, par ->
                                Porcion(par.first, par.second.toFloat(), BpChartColors[i % BpChartColors.size])
                            },
                            formatoValor = { Moneda.formato(it.toDouble()) },
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Órdenes de hoy",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (estado.ordenesDeHoy.isEmpty()) {
                item {
                    Tarjeta {
                        EstadoVacio(
                            titulo = "Sin movimientos",
                            mensaje = "Todavía no hay órdenes registradas hoy.",
                            icono = Icons.Rounded.Receipt,
                        )
                    }
                }
            } else {
                items(estado.ordenesDeHoy, key = { it.id }) { orden ->
                    OrdenCard(orden = orden, onClick = { alDetalle(orden.id) })
                }
            }

            item {
                Insignia(
                    texto = "El dinero cobrado incluye anticipos y devoluciones",
                    colorTexto = BpGold,
                    colorFondo = BpGoldSoft,
                )
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}
