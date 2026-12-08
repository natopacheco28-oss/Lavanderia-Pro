package com.lavanderiapro

import com.lavanderiapro.data.Moneda
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MonedaTest {

    @Test
    fun parseaPuntoYComaDecimal() {
        assertEquals(12.5, Moneda.parsear("12.5")!!, 0.001)
        assertEquals(12.5, Moneda.parsear("12,5")!!, 0.001)
    }

    @Test
    fun rechazaValoresInvalidos() {
        assertNull(Moneda.parsear(""))
        assertNull(Moneda.parsear("abc"))
        assertNull(Moneda.parsear("0"))
        assertNull(Moneda.parsear("-5"))
    }

    @Test
    fun redondeaADosDecimales() {
        assertEquals(10.13, Moneda.redondear(10.126), 0.0001)
        assertEquals(10.12, Moneda.redondear(10.124), 0.0001)
    }

    @Test
    fun formatoUsaMilesYCentavos() {
        assertEquals("\$1,234.50", Moneda.formato(1234.5))
        assertEquals("\$0.00", Moneda.formato(0.0))
    }
}
