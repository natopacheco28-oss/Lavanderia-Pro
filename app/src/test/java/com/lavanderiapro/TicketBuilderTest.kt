package com.lavanderiapro

import com.lavanderiapro.data.ConfigImpresora
import com.lavanderiapro.data.EstadoOrden
import com.lavanderiapro.print.DatosTicket
import com.lavanderiapro.print.TicketBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas del formato de tickets: son la base de la impresión y de WhatsApp,
 * por lo que se ejecutan sin emulador ni impresora.
 */
class TicketBuilderTest {

    private fun config(ancho: Int = ConfigImpresora.ANCHO_58) = ConfigImpresora(
        ancho = ancho,
        negocio = "Lavandería El Progreso",
        dir = "Av. Juárez 123, Col. Centro, Ignacio Zaragoza",
        fono = "984 123 4567",
        pie = "¡Gracias por su preferencia!",
        politicas = "Ropa no recogida en 30 días causa pérdida del anticipo.",
    )

    private fun ticket(ancho: Int = ConfigImpresora.ANCHO_58) = DatosTicket(
        config = config(ancho),
        folio = 42L,
        fecha = 1_700_000_000_000L,
        cliente = "María López Peña",
        telefono = "9841234567",
        detalle = "3 kg Ropa por kilo  \$75.00\n2 x Cobija  \$120.00",
        total = 195.0,
        pagado = 50.0,
        estado = EstadoOrden.PENDIENTE,
    )

    @Test
    fun ningunaLinea_superaElAnchoDe58mm() {
        val texto = TicketBuilder.construir(ticket(ConfigImpresora.ANCHO_58))
        texto.split('\n').forEach { linea ->
            assertTrue("Línea demasiado larga: '$linea'", linea.length <= 32)
        }
    }

    @Test
    fun ningunaLinea_superaElAnchoDe80mm() {
        val texto = TicketBuilder.construir(ticket(ConfigImpresora.ANCHO_80))
        texto.split('\n').forEach { linea ->
            assertTrue("Línea demasiado larga: '$linea'", linea.length <= 48)
        }
    }

    @Test
    fun noSeCortanPalabrasAlAjustar() {
        val texto = TicketBuilder.envolver(
            "Lavandería que lava ropa por kilo y por pieza con servicio a domicilio",
            20,
        )
        // Cada palabra debe aparecer completa en alguna línea.
        texto.split('\n').forEach { linea ->
            assertTrue(linea.length <= 20)
        }
        assertTrue(texto.replace("\n", " ").contains("domicilio"))
    }

    @Test
    fun incluyeFolioTotalesYCliente() {
        val texto = TicketBuilder.construir(ticket())
        assertTrue(texto.contains("Folio: #42"))
        assertTrue(texto.contains("María López"))
        assertTrue(texto.contains("TOTAL"))
        assertTrue(texto.contains("Resta"))
        assertTrue(texto.contains("Gracias"))
    }

    @Test
    fun losInterruptoresOcultanDatos() {
        val datos = ticket().let {
            it.copy(
                config = it.config.copy(
                    mostrarFecha = false,
                    mostrarTelefonoCliente = false,
                    mostrarSaldo = false,
                ),
            )
        }
        val texto = TicketBuilder.construir(datos)
        assertFalse(texto.contains("Fecha:"))
        assertFalse(texto.contains("9841234567"))
        assertFalse(texto.contains("Resta"))
        // El total nunca se oculta: es obligatorio en el comprobante.
        assertTrue(texto.contains("TOTAL"))
    }

    @Test
    fun etiquetaDePapelEsCorrecta() {
        assertEquals("58 mm", config(ConfigImpresora.ANCHO_58).etiquetaPapel)
        assertEquals("80 mm", config(ConfigImpresora.ANCHO_80).etiquetaPapel)
        assertEquals(32, config(ConfigImpresora.ANCHO_58).caracteresPorLinea)
        assertEquals(48, config(ConfigImpresora.ANCHO_80).caracteresPorLinea)
    }

    @Test
    fun laLineaDeImportesQuedaAlineadaAlMargenDerecho() {
        val linea = TicketBuilder.par("TOTAL", "$195.00", 32)
        assertEquals(32, linea.length)
        assertTrue(linea.endsWith("\$195.00"))
    }

    @Test
    fun acentosYEnieSeConservanEnElTextoDelTicket() {
        // Línea corta: el encabezado con el nombre del negocio nunca se parte.
        val texto = TicketBuilder.construir(ticket(ConfigImpresora.ANCHO_80))
        val plano = texto.split('\n').joinToString(" ") { it.trim() }
        assertTrue(plano.contains("Lavandería"))
        // Depuración temporal: guarda el ticket generado para revisarlo en CI.
        val salidaArchivo = java.io.File("build-ticket.txt")
        runCatching { salidaArchivo.writeText(texto) }
        assertTrue(
            "No se pudo escribir el archivo de diagnóstico en " + salidaArchivo.absolutePath,
            salidaArchivo.exists(),
        )
        assertTrue(plano.contains("Peña"))
        assertTrue(plano.contains("Juárez"))
        // Se imprimen acentos reales, no signos de reemplazo.
        assertFalse(texto.contains('\uFFFD'))
    }
}
