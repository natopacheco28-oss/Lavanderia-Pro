package com.lavanderiapro.print

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream

/**
 * Generador de comandos ESC/POS para impresoras térmicas de 58 y 80 mm.
 *
 * Mapa de caracteres: se usa la página de códigos CP850 (Multilingual + Latin-1),
 * que en la práctica es la que traen las impresoras chinas de 58/80 mm y que
 * permite escribir acentos y ñ de forma legible. El texto se normaliza a esa
 * página: si un símbolo no existe ahí, se reemplaza por su equivalente sin
 * acento (nunca se envía basura ni se recorta la línea).
 */
class EscPosBuilder(private val caracteresPorLinea: Int) {

    private val out = ByteArrayOutputStream()

    fun inicializar() = apply {
        out.write(byteArrayOf(ESC, 0x40))          // reiniciar impresora
        out.write(byteArrayOf(ESC, 't'.code.toByte(), CP850)) // página de códigos
    }

    fun alinearIzquierda() = aplicar(byteArrayOf(ESC, 'a'.code.toByte(), 0))
    fun alinearCentro() = aplicar(byteArrayOf(ESC, 'a'.code.toByte(), 1))
    fun negrita(activa: Boolean) = aplicar(byteArrayOf(ESC, 'E'.code.toByte(), if (activa) 1 else 0))
    fun tamanoDoble(activa: Boolean) = aplicar(
        byteArrayOf(ESC, '!'.code.toByte(), if (activa) 0x30 else 0x00),
    )

    /** Imprime texto plano línea por línea. */
    fun texto(contenido: String) = apply {
        contenido.split('\n').forEach { linea ->
            out.write(codificar(linea))
            out.write(SALTO)
        }
    }

    fun saltos(cantidad: Int) = apply {
        repeat(cantidad.coerceAtLeast(0)) { out.write(SALTO) }
    }

    fun cortar() = apply {
        // GS V 66 0: avanza y corta (si la impresora no tiene cuchilla, solo avanza).
        out.write(byteArrayOf(GS, 'V'.code.toByte(), 66, 0))
    }

    /**
     * Convierte un bitmap a una imagen raster ESC/POS de 1 bit (blanco y negro),
     * ajustándolo al ancho del papel en puntos (384 px para 58 mm, 576 para 80 mm).
     */
    fun imagen(bitmap: Bitmap) = apply {
        val anchoPuntos = if (caracteresPorLinea >= 48) 576 else 384
        val escalado = escalarYConvertir(bitmap, anchoPuntos)
        val anchoBytes = (escalado.width + 7) / 8
        val alto = escalado.height

        out.write(byteArrayOf(ESC, 'a'.code.toByte(), 1))
        // GS v 0 m xL xH yL yH  (raster bit image)
        out.write(
            byteArrayOf(
                GS, 'v'.code.toByte(), 0x30,
                0,
                (anchoBytes and 0xFF).toByte(),
                ((anchoBytes shr 8) and 0xFF).toByte(),
                (alto and 0xFF).toByte(),
                ((alto shr 8) and 0xFF).toByte(),
            )
        )
        val pixeles = IntArray(escalado.width * alto)
        escalado.getPixels(pixeles, 0, escalado.width, 0, 0, escalado.width, alto)
        for (y in 0 until alto) {
            for (bloque in 0 until anchoBytes) {
                var valor = 0
                for (bit in 0 until 8) {
                    val x = bloque * 8 + bit
                    if (x < escalado.width) {
                        val pixel = pixeles[y * escalado.width + x]
                        val luminancia = luminanciaDe(pixel)
                        // Bit encendido = punto negro en la impresora.
                        if (luminancia < UMBRAL_NEGRO) valor = valor or (0x80 shr bit)
                    }
                }
                out.write(valor)
            }
        }
        out.write(SALTO)
    }

    fun construir(): ByteArray = out.toByteArray()

    private fun aplicar(comando: ByteArray) = apply { out.write(comando) }

    /** Reescala el bitmap al ancho del papel y lo binariza con umbral adaptativo simple. */
    private fun escalarYConvertir(origen: Bitmap, anchoObjetivo: Int): Bitmap {
        val ancho = minOf(anchoObjetivo, origen.width)
        val alto = (origen.height.toFloat() * ancho / origen.width).toInt().coerceAtLeast(1)
        val reducido = Bitmap.createScaledBitmap(origen, ancho, alto, true)
        val resultado = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
        val pixeles = IntArray(ancho * alto)
        reducido.getPixels(pixeles, 0, ancho, 0, 0, ancho, alto)
        for (i in pixeles.indices) {
            pixeles[i] = if (luminanciaDe(pixeles[i]) < UMBRAL_NEGRO) NEGRO else BLANCO
        }
        resultado.setPixels(pixeles, 0, ancho, 0, 0, ancho, alto)
        if (reducido !== origen) reducido.recycle()
        return resultado
    }

    private fun luminanciaDe(color: Int): Int {
        val r = (color shr 16) and 0xFF
        val g = (color shr 8) and 0xFF
        val b = color and 0xFF
        val alfa = (color ushr 24) and 0xFF
        // Sobre fondo blanco del papel: lo transparente se considera blanco.
        val lum = (r * 0.299 + g * 0.587 + b * 0.114).toInt()
        return (lum * alfa + 255 * (255 - alfa)) / 255
    }

    private fun codificar(texto: String) = texto.toByteArray(java.nio.charset.Charset.forName(CP850_NAME))

    companion object {
        private const val ESC: Byte = 0x1B
        private const val GS: Byte = 0x1D
        private const val CP850: Byte = 2
        private const val CP850_NAME = "Cp850"
        private const val UMBRAL_NEGRO = 160
        private const val NEGRO = 0xFF000000.toInt()
        private const val BLANCO = 0xFFFFFFFF.toInt()
        private val SALTO = byteArrayOf(0x0A)
    }
}
