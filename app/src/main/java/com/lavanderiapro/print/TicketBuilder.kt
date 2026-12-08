package com.lavanderiapro.print

import com.lavanderiapro.data.ConfigImpresora
import com.lavanderiapro.data.EstadoOrden
import com.lavanderiapro.data.Moneda
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Datos de un ticket. El mismo objeto alimenta la impresión ESC/POS,
 * el mensaje de WhatsApp y la vista previa: una sola configuración de texto.
 */
data class DatosTicket(
    val config: ConfigImpresora,
    val folio: Long?,
    val fecha: Long,
    val cliente: String = "",
    val telefono: String = "",
    val detalle: String = "",
    val total: Double = 0.0,
    val pagado: Double = 0.0,
    val estado: EstadoOrden? = null,
    val esPrueba: Boolean = false,
) {
    val resta: Double get() = Moneda.redondear((total - pagado).coerceAtLeast(0.0))
}

/**
 * Constructor de tickets en texto plano, independiente de Android.
 *
 * Reglas de formato:
 *  - El ancho lo define el papel configurado (32 caracteres en 58 mm, 48 en 80 mm).
 *  - Las líneas largas se ajustan por palabras; nunca se corta una palabra.
 *  - Las líneas de importes usan dos columnas (concepto a la izquierda, monto a la derecha).
 */
object TicketBuilder {

    private val formatoFecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US)

    fun construir(datos: DatosTicket): String {
        val ancho = datos.config.caracteresPorLinea
        val sb = StringBuilder()

        // ── Encabezado del negocio ───────────────────────────────────────
        val negocio = datos.config.negocio.ifBlank { "Lavandería" }
        sb.appendLine(centrar(negocio, ancho, mayusculas = true))
        if (datos.config.dir.isNotBlank()) sb.appendLine(centrar(datos.config.dir, ancho))
        if (datos.config.fono.isNotBlank()) sb.appendLine(centrar("Tel: ${datos.config.fono}", ancho))
        sb.appendLine(linea('-', ancho))

        // ── Datos del ticket ─────────────────────────────────────────────
        if (datos.esPrueba) {
            sb.appendLine(centrar("TICKET DE PRUEBA", ancho))
        }
        datos.folio?.let { sb.appendLine("Folio: #$it") }
        if (datos.config.mostrarFecha) {
            sb.appendLine("Fecha: " + formatoFecha.format(Date(datos.fecha)))
        }
        if (datos.cliente.isNotBlank()) {
            sb.appendLine(envolver("Cliente: ${datos.cliente}", ancho))
        }
        if (datos.config.mostrarTelefonoCliente && datos.telefono.isNotBlank()) {
            sb.appendLine(envolver("Tel cliente: ${datos.telefono}", ancho))
        }
        datos.estado?.let { sb.appendLine("Estado: ${it.etiqueta}") }
        sb.appendLine(linea('-', ancho))

        // ── Detalle de servicios ─────────────────────────────────────────
        val detalle = datos.detalle.trim()
        if (detalle.isEmpty()) {
            if (datos.esPrueba) {
                sb.appendLine("2 kg Ropa por kilo")
                sb.appendLine(par("  Importe", Moneda.formato(50.0), ancho))
                sb.appendLine("1 u Cobija")
                sb.appendLine(par("  Importe", Moneda.formato(60.0), ancho))
            }
        } else {
            detalle.split('\n').filter { it.isNotBlank() }.forEach { linea ->
                sb.appendLine(envolver(linea.trim(), ancho))
            }
        }
        sb.appendLine(linea('-', ancho))

        // ── Importes ─────────────────────────────────────────────────────
        val total = if (datos.esPrueba) 110.0 else datos.total
        val pagado = if (datos.esPrueba) 60.0 else datos.pagado
        val resta = Moneda.redondear((total - pagado).coerceAtLeast(0.0))
        sb.appendLine(par("TOTAL", Moneda.formato(total), ancho, mayusculas = true))
        if (datos.config.mostrarSaldo) {
            sb.appendLine(par("Pagado", Moneda.formato(pagado), ancho))
            sb.appendLine(par("Resta", Moneda.formato(resta), ancho))
        }

        // ── Políticas, pie y cierre ──────────────────────────────────────
        if (datos.config.politicas.isNotBlank()) {
            sb.appendLine(linea('-', ancho))
            datos.config.politicas.split('\n').filter { it.isNotBlank() }.forEach {
                sb.appendLine(envolver(it.trim(), ancho))
            }
        }
        if (datos.config.pie.isNotBlank()) {
            sb.appendLine(linea('-', ancho))
            datos.config.pie.split('\n').filter { it.isNotBlank() }.forEach {
                sb.appendLine(centrar(it.trim(), ancho))
            }
        }
        return sb.toString().trimEnd('\n')
    }

    // ── Utilidades de formato (también usadas por la vista previa) ───────

    fun linea(caracter: Char, ancho: Int): String = caracter.toString().repeat(ancho)

    /** Centra el texto dentro del ancho del papel. */
    fun centrar(texto: String, ancho: Int, mayusculas: Boolean = false): String {
        val t = (if (mayusculas) texto.uppercase(Locale.getDefault()) else texto).trim()
        if (t.length >= ancho) return envolver(t, ancho)
        val espacios = (ancho - t.length) / 2
        return " ".repeat(espacios) + t
    }

    /** Dos columnas: concepto a la izquierda, importe pegado al margen derecho. */
    fun par(etiqueta: String, valor: String, ancho: Int, mayusculas: Boolean = false): String {
        val izq = (if (mayusculas) etiqueta.uppercase(Locale.getDefault()) else etiqueta).trim()
        if (izq.length + valor.length >= ancho) {
            return envolver(izq, ancho) + "\n" + " ".repeat((ancho - valor.length).coerceAtLeast(0)) + valor
        }
        val relleno = ancho - izq.length - valor.length
        return izq + " ".repeat(relleno) + valor
    }

    /**
     * Ajusta un texto al ancho del papel cortando por espacios.
     * Si una palabra sola es más larga que el ancho, se parte en bloques
     * para que nunca se pierda contenido.
     */
    fun envolver(texto: String, ancho: Int): String {
        if (texto.isEmpty()) return ""
        val salida = StringBuilder()
        var restante = texto.trim()
        var primera = true
        while (restante.length > ancho) {
            var corte = restante.lastIndexOf(' ', ancho)
            if (corte <= 0) corte = ancho
            if (!primera) salida.append('\n')
            salida.append(restante.substring(0, corte).trimEnd())
            primera = false
            restante = restante.substring(corte).trimStart()
        }
        if (!primera) salida.append('\n')
        salida.append(restante)
        return salida.toString()
    }

    fun fechaLegible(millis: Long): String = formatoFecha.format(Date(millis))
}
