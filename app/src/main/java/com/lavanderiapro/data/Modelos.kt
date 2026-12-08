package com.lavanderiapro.data

/** Estado operativo de una orden. El número es el valor histórico guardado en `lav.db`. */
enum class EstadoOrden(val codigo: Int, val etiqueta: String) {
    PENDIENTE(0, "Pendiente"),
    LISTA(1, "Lista"),
    ENTREGADA(2, "Entregada"),
    CANCELADA(3, "Cancelada");

    val abierta: Boolean get() = this == PENDIENTE || this == LISTA

    companion object {
        fun desde(codigo: Int): EstadoOrden = entries.firstOrNull { it.codigo == codigo } ?: PENDIENTE
    }
}

data class Orden(
    val id: Long,
    val nombre: String,
    val tel: String,
    val detalle: String,
    val total: Double,
    val pagado: Double,
    val estado: EstadoOrden,
    val fecha: Long,
) {
    val saldo: Double get() = Moneda.redondear((total - pagado).coerceAtLeast(0.0))
    val cobrado: Boolean get() = saldo <= 0.004
}

data class Servicio(
    val id: Long,
    val nombre: String,
    val porKilo: Boolean,
    val precio: Double,
)

data class CajaDelDia(
    val cobradoEfectivo: Double,
    val porCobrar: Double,
    val cantidadOrdenes: Int,
    val cantidadPendientes: Int,
    val cantidadListas: Int,
    val totalCreado: Double,
)

object Moneda {
    fun redondear(valor: Double): Double = Math.round(valor * 100) / 100.0

    /** Formato de moneda usado en toda la app: $1,234.50 */
    fun formato(valor: Double): String =
        "\$" + String.format(java.util.Locale.US, "%,.2f", redondear(valor))

    /** Convierte el texto de un campo a número (>0) o null si no es válido. */
    fun parsear(texto: String): Double? {
        val limpio = texto.trim().replace(',', '.').replace(" ", "")
        if (limpio.isEmpty()) return null
        val valor = limpio.toDoubleOrNull() ?: return null
        return if (valor > 0.0) redondear(valor) else null
    }
}
