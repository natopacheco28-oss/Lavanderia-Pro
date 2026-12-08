package com.lavanderiapro.print

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.lavanderiapro.data.ConfigImpresora
import com.lavanderiapro.data.Moneda
import java.io.File

/**
 * Compone el trabajo de impresión completo (logo + texto + copias + avance)
 * con la configuración vigente. Se usa tanto para tickets como para la prueba.
 */
object Impresion {

    fun construirBytes(datos: DatosTicket): ByteArray {
        val cfg = datos.config
        val builder = EscPosBuilder(cfg.caracteresPorLinea)
        val texto = TicketBuilder.construir(datos)

        builder.inicializar()
        logo(cfg)?.let { bitmap ->
            try {
                builder.imagen(bitmap)
            } finally {
                bitmap.recycle()
            }
        }
        builder.alinearIzquierda()

        repeat(cfg.copias.coerceIn(1, ConfigImpresora.MAX_COPIAS)) {
            builder.texto(texto)
            builder.saltos(1)
        }
        builder.saltos(cfg.lineasAvance.coerceIn(0, ConfigImpresora.MAX_AVANCE))
        builder.cortar()
        return builder.construir()
    }

    /** Carga el logo del ticket ya reducido al ancho del papel. */
    private fun logo(cfg: ConfigImpresora): Bitmap? {
        if (cfg.logoPath.isBlank()) return null
        val archivo = File(cfg.logoPath)
        if (!archivo.exists()) return null
        return runCatching {
            val anchoMaximo = if (cfg.caracteresPorLinea >= 48) 384 else 320
            val original = BitmapFactory.decodeFile(archivo.absolutePath) ?: return null
            if (original.width <= anchoMaximo) {
                original
            } else {
                val alto = (original.height.toFloat() * anchoMaximo / original.width).toInt().coerceAtLeast(1)
                val reducido = Bitmap.createScaledBitmap(original, anchoMaximo, alto, true)
                if (reducido !== original) original.recycle()
                reducido
            }
        }.getOrNull()
    }

    /** Texto del ticket usado en WhatsApp (sin comandos de impresora). */
    fun textoParaWhatsApp(datos: DatosTicket, extra: String = ""): String =
        TicketBuilder.construir(datos) + extra

    /** Totales legibles para los mensajes de confirmación. */
    fun resumenImportes(datos: DatosTicket): String =
        "Total ${Moneda.formato(datos.total)} · Pagado ${Moneda.formato(datos.pagado)} · Resta ${Moneda.formato(datos.resta)}"
}
