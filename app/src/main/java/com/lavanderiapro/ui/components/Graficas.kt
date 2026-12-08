package com.lavanderiapro.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lavanderiapro.ui.theme.BpOutlineVariant
import com.lavanderiapro.ui.theme.BpTextSecondary
import kotlin.math.max

/** Porción de una gráfica: etiqueta, valor y color. */
data class Porcion(val etiqueta: String, val valor: Float, val color: Color)

/**
 * Gráfica de dona con centro libre para el total.
 * Se usa en Caja del día y en el resumen del inicio.
 */
@Composable
fun GraficoDona(
    porciones: List<Porcion>,
    modifier: Modifier = Modifier,
    textoCentro: String = "",
    subtextoCentro: String = "",
    grosor: Float = 26f,
) {
    val total = porciones.sumOf { it.valor.toDouble() }.toFloat()
    val vacio = total <= 0f
    Box(modifier = modifier.size(148.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(148.dp)) {
            val trazo = Stroke(width = grosor, cap = StrokeCap.Butt)
            val inset = grosor / 2f
            val arco = Size(size.width - grosor, size.height - grosor)
            drawArc(
                color = BpOutlineVariant,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arco,
                style = trazo,
            )
            if (!vacio) {
                var inicio = -90f
                porciones.filter { it.valor > 0f }.forEach { p ->
                    val barrido = 360f * (p.valor / total)
                    drawArc(
                        color = p.color,
                        startAngle = inicio + 1.5f,
                        sweepAngle = max(0f, barrido - 3f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arco,
                        style = trazo,
                    )
                    inicio += barrido
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (vacio) "0" else textoCentro,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtextoCentro.isNotEmpty()) {
                Text(
                    text = subtextoCentro,
                    style = MaterialTheme.typography.labelSmall,
                    color = BpTextSecondary,
                )
            }
        }
    }
}

/** Leyenda de la dona: punto de color, etiqueta y valor. */
@Composable
fun LeyendaGrafica(
    porciones: List<Porcion>,
    modifier: Modifier = Modifier,
    mostrarValores: Boolean = true,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        porciones.forEach { p ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(p.color),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = p.etiqueta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (mostrarValores) {
                    Text(
                        text = p.valor.toInt().toString(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/**
 * Barras horizontales con proporción relativa al valor máximo.
 * Se usan para "Órdenes por estado" y "Cobros por servicio".
 */
@Composable
fun BarrasHorizontales(
    datos: List<Porcion>,
    modifier: Modifier = Modifier,
    formatoValor: (Float) -> String = { it.toInt().toString() },
) {
    val maximo = datos.maxOfOrNull { it.valor } ?: 0f
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        datos.forEach { d ->
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = d.etiqueta,
                        style = MaterialTheme.typography.bodySmall,
                        color = BpTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatoValor(d.valor),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    val fraccion = if (maximo <= 0f) 0f else (d.valor / maximo).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (fraccion <= 0f) 0.02f else fraccion)
                            .height(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(d.color),
                    )
                }
            }
        }
    }
}

/** Barra de progreso segmentada simple (sin Material LinearProgressIndicator para controlar color). */
@Composable
fun BarraProgreso(
    fraccion: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    altura: Int = 8,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(altura.dp)
            .clip(RoundedCornerShape(altura.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraccion.coerceIn(0f, 1f))
                .height(altura.dp)
                .clip(RoundedCornerShape(altura.dp))
                .background(color),
        )
    }
}

/** Pequeña tarjeta de estadística usada en cuadrículas de resumen. */
@Composable
fun Estadistica(
    valor: String,
    etiqueta: String,
    modificador: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(
        modifier = modificador
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
    ) {
        Text(text = valor, style = MaterialTheme.typography.headlineSmall, color = color)
        Text(text = etiqueta, style = MaterialTheme.typography.bodySmall, color = BpTextSecondary)
    }
}
