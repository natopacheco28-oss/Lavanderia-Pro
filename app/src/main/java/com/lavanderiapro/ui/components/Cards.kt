package com.lavanderiapro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lavanderiapro.data.EstadoOrden
import com.lavanderiapro.ui.theme.BpDeepBlue
import com.lavanderiapro.ui.theme.BpErrorRed
import com.lavanderiapro.ui.theme.BpErrorSoft
import com.lavanderiapro.ui.theme.BpGold
import com.lavanderiapro.ui.theme.BpGoldSoft
import com.lavanderiapro.ui.theme.BpInfoSoft
import com.lavanderiapro.ui.theme.BpNeutralSoft
import com.lavanderiapro.ui.theme.BpSuccess
import com.lavanderiapro.ui.theme.BpSuccessSoft
import com.lavanderiapro.ui.theme.BpTextSecondary
import com.lavanderiapro.ui.theme.BpWarning
import com.lavanderiapro.ui.theme.BpWarningSoft

/** Tarjeta blanca base de la app. */
@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    onClick: (() -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val forma = MaterialTheme.shapes.large
    val elevacion = CardDefaults.cardElevation(defaultElevation = 0.dp)
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = forma, colors = CardDefaults.cardColors(containerColor = color), elevation = elevacion) {
            Column(modifier = Modifier.padding(16.dp), content = contenido)
        }
    } else {
        Card(modifier = modifier.fillMaxWidth(), shape = forma, colors = CardDefaults.cardColors(containerColor = color), elevation = elevacion) {
            Column(modifier = Modifier.padding(16.dp), content = contenido)
        }
    }
}

/** Tarjeta con título, subtítulo e icono de acento. */
@Composable
fun TarjetaSeccion(
    titulo: String,
    icono: ImageVector? = null,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Tarjeta(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icono != null) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }
        if (subtitulo != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitulo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        contenido()
    }
}

/** Insignia de estado de orden: color y contenedor según la especificación. */
@Composable
fun InsigniaEstado(estado: EstadoOrden, modifier: Modifier = Modifier) {
    val (texto, fondo) = when (estado) {
        EstadoOrden.PENDIENTE -> BpWarning to BpWarningSoft
        EstadoOrden.LISTA -> BpSuccess to BpSuccessSoft
        EstadoOrden.ENTREGADA -> BpTextSecondary to BpNeutralSoft
        EstadoOrden.CANCELADA -> BpErrorRed to BpErrorSoft
    }
    Insignia(texto = estado.etiqueta, colorTexto = texto, colorFondo = fondo, modifier = modifier)
}

/** Insignia genérica: píldora con color de texto y fondo suave. */
@Composable
fun Insignia(
    texto: String,
    colorTexto: Color,
    colorFondo: Color = MaterialTheme.colorScheme.surfaceVariant,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
) {
    Surface(
        modifier = modifier,
        color = colorFondo,
        shape = CircleShape,
        border = BorderStroke(1.dp, colorTexto.copy(alpha = 0.22f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icono != null) {
                Icon(icono, contentDescription = null, tint = colorTexto, modifier = Modifier.size(14.dp))
            }
            Text(
                text = texto,
                style = MaterialTheme.typography.labelMedium,
                color = colorTexto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Insignia dorada: solo para detalles y reconocimientos. */
@Composable
fun InsigniaDorada(texto: String, modifier: Modifier = Modifier) {
    Insignia(texto = texto, colorTexto = BpGold, colorFondo = BpGoldSoft, modifier = modifier)
}

/** Bloque de cifra grande: valor + etiqueta, para totales y caja. */
@Composable
fun CifraDestacada(
    valor: String,
    etiqueta: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    icono: ImageVector? = null,
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icono != null) {
                Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(text = etiqueta, style = MaterialTheme.typography.labelMedium, color = BpTextSecondary)
        }
        Spacer(Modifier.height(4.dp))
        Text(text = valor, style = MaterialTheme.typography.headlineMedium, color = color)
    }
}

/** Fila de dato: etiqueta a la izquierda, valor a la derecha. */
@Composable
fun FilaDato(
    etiqueta: String,
    valor: String,
    modifier: Modifier = Modifier,
    colorValor: Color = MaterialTheme.colorScheme.onSurface,
    destacado: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodyMedium,
            color = BpTextSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = valor,
            style = if (destacado) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            color = colorValor,
        )
    }
}

/** Tarjeta de acción grande para el inicio (apta para quien no usa tecnología). */
@Composable
fun TarjetaAccionGrande(
    titulo: String,
    descripcion: String,
    icono: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colorIcono: Color = MaterialTheme.colorScheme.primary,
    fondoIcono: Color = BpInfoSoft,
    insignia: String? = null,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(fondoIcono, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icono, contentDescription = null, tint = colorIcono, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = titulo, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(text = descripcion, style = MaterialTheme.typography.bodySmall, color = BpTextSecondary)
            }
            if (insignia != null) {
                Insignia(
                    texto = insignia,
                    colorTexto = MaterialTheme.colorScheme.primary,
                    colorFondo = BpInfoSoft,
                )
            }
        }
    }
}

/** Color de la leyenda/gráfica para cada estado. */
fun colorDeEstado(estado: EstadoOrden): Color = when (estado) {
    EstadoOrden.PENDIENTE -> BpWarning
    EstadoOrden.LISTA -> BpSuccess
    EstadoOrden.ENTREGADA -> BpTextSecondary
    EstadoOrden.CANCELADA -> BpErrorRed
}

/** Color profundo para encabezados con degradado suave. */
val BpHeaderDeep: Color = BpDeepBlue
