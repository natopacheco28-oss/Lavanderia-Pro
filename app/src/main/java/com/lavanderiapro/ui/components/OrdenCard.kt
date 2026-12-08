package com.lavanderiapro.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lavanderiapro.data.EstadoOrden
import com.lavanderiapro.data.Moneda
import com.lavanderiapro.data.Orden
import com.lavanderiapro.print.TicketBuilder
import com.lavanderiapro.ui.theme.BpDeepBlue
import com.lavanderiapro.ui.theme.BpErrorRed
import com.lavanderiapro.ui.theme.BpSuccess
import com.lavanderiapro.ui.theme.BpTextSecondary

/** Tarjeta de orden para listas: folio, cliente, estado y saldo. */
@Composable
fun OrdenCard(
    orden: Orden,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Tarjeta(modifier = modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Folio #${orden.id}",
                style = MaterialTheme.typography.labelMedium,
                color = BpTextSecondary,
            )
            Spacer(Modifier.width(8.dp))
            InsigniaEstado(estado = orden.estado)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = orden.nombre.ifBlank { "Sin nombre" },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = Moneda.formato(orden.total),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = TicketBuilder.fechaLegible(orden.fecha),
                style = MaterialTheme.typography.bodySmall,
                color = BpTextSecondary,
            )
            when {
                orden.estado == EstadoOrden.CANCELADA -> Text(
                    text = "Cancelada · devuelto",
                    style = MaterialTheme.typography.labelMedium,
                    color = BpErrorRed,
                )
                orden.saldo > 0.0 -> Text(
                    text = "Debe " + Moneda.formato(orden.saldo),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (orden.estado == EstadoOrden.PENDIENTE) BpDeepBlue else MaterialTheme.colorScheme.primary,
                )
                else -> Text(
                    text = "Pagado",
                    style = MaterialTheme.typography.labelMedium,
                    color = BpSuccess,
                )
            }
        }
    }
}
