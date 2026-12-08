package com.lavanderiapro

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.lavanderiapro.data.ConfigImpresora
import com.lavanderiapro.data.Db
import com.lavanderiapro.data.EstadoOrden
import com.lavanderiapro.data.LavanderiaRepository
import com.lavanderiapro.data.Moneda
import com.lavanderiapro.data.PrefsManager
import com.lavanderiapro.data.Respaldo
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Calendar

/**
 * Pruebas de flujo completo sobre la base SQLite real (Robolectric, sin emulador):
 * totales, anticipos, entrega, cancelación con devolución, caja del día,
 * precios, respaldo/restauración y persistencia de las preferencias `cfg`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class FlujoOrdenesTest {

    private lateinit var contexto: Context
    private lateinit var db: Db
    private lateinit var repo: LavanderiaRepository

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
        // Base limpia para que las pruebas sean independientes.
        contexto.deleteDatabase(Db.NOMBRE)
        db = Db(contexto)
        repo = LavanderiaRepository(db)
    }

    @After
    fun limpiar() {
        db.close()
        contexto.deleteDatabase(Db.NOMBRE)
    }

    private fun inicioDelDia(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun laBaseNuevaTraeLosCuatroServiciosHistoricos() {
        val servicios = repo.servicios()
        assertEquals(4, servicios.size)
        assertEquals(listOf("Ropa por kilo", "Edredón", "Cobija", "Camisa planchada"), servicios.map { it.nombre })
        assertTrue(servicios.first().porKilo)
        assertEquals(25.0, servicios.first().precio, 0.001)
        assertFalse(servicios[1].porKilo)
    }

    @Test
    fun crearOrdenConAnticipo_calculaTotalYSaldoYRegistraCaja() {
        val total = Moneda.redondear(3 * 25.0 + 2 * 60.0) // 195.00
        val id = repo.crearOrden(
            nombre = "María López",
            tel = "9841234567",
            detalle = "3 kg Ropa por kilo  \$75.00\n2 x Cobija  \$120.00",
            total = total,
            anticipo = 50.0,
        )
        val orden = repo.orden(id)!!
        assertEquals(195.0, orden.total, 0.001)
        assertEquals(50.0, orden.pagado, 0.001)
        assertEquals(145.0, orden.saldo, 0.001)
        assertEquals(EstadoOrden.PENDIENTE, orden.estado)

        val caja = repo.cajaDeHoy(inicioDelDia())
        assertEquals(50.0, caja.cobradoEfectivo, 0.001)
        assertEquals(145.0, caja.porCobrar, 0.001)
        assertEquals(1, caja.cantidadOrdenes)
    }

    @Test
    fun marcarListaYEntregarCobraElSaldoYQuedaPagada() {
        val id = repo.crearOrden("Juan", "9840000000", "1 x Edredón  \$90.00", 90.0, 10.0)
        repo.cambiarEstado(id, EstadoOrden.LISTA)
        assertEquals(EstadoOrden.LISTA, repo.orden(id)!!.estado)

        repo.entregarYcobrar(id)
        val entregada = repo.orden(id)!!
        assertEquals(EstadoOrden.ENTREGADA, entregada.estado)
        assertEquals(0.0, entregada.saldo, 0.001)
        assertTrue(entregada.cobrado)
        // Se cobró el saldo (80) además del anticipo (10).
        assertEquals(90.0, repo.cajaDeHoy(inicioDelDia()).cobradoEfectivo, 0.001)
    }

    @Test
    fun cancelarDevuelveElAnticipoYNoDejaSaldoPendiente() {
        val id = repo.crearOrden("Pedro", "9841111111", "2 x Cobija  \$120.00", 120.0, 40.0)
        val devuelto = repo.cancelarYdevolver(id)
        assertEquals(40.0, devuelto, 0.001)

        val cancelada = repo.orden(id)!!
        assertEquals(EstadoOrden.CANCELADA, cancelada.estado)
        assertEquals(0.0, cancelada.pagado, 0.001)

        val caja = repo.cajaDeHoy(inicioDelDia())
        // Anticipo 40 y devolución -40: la caja queda en cero.
        assertEquals(0.0, caja.cobradoEfectivo, 0.001)
        assertEquals(0.0, caja.porCobrar, 0.001)
    }

    @Test
    fun laBusquedaEncuentraPorNombreTelefonoYFolio() {
        val a = repo.crearOrden("María López", "9841234567", "1 kg Ropa por kilo  \$25.00", 25.0, 0.0)
        repo.crearOrden("Ana Ruiz", "9849999999", "1 x Camisa planchada  \$20.00", 20.0, 0.0)

        assertEquals(1, repo.ordenes(null, "María").size)
        assertEquals(1, repo.ordenes(null, "984999").size)
        assertEquals(1, repo.ordenes(null, a.toString()).size)
        assertEquals(1, repo.ordenes(null, "#$a").size)
        assertEquals(2, repo.ordenes(null, "").size)
        assertEquals(1, repo.ordenes(EstadoOrden.PENDIENTE, "María").size)
        assertEquals(0, repo.ordenes(EstadoOrden.LISTA, "").size)
    }

    @Test
    fun losPreciosSePuedenEditarAgregarYBorrar() {
        val servicio = repo.servicios().first { it.nombre == "Cobija" }
        repo.guardarServicio(servicio.id, "Cobija grande", false, 75.0)
        val editado = repo.servicios().first { it.id == servicio.id }
        assertEquals("Cobija grande", editado.nombre)
        assertEquals(75.0, editado.precio, 0.001)

        val nuevoId = repo.guardarServicio(0L, "Traje", false, 150.0)
        assertEquals(5, repo.servicios().size)

        repo.borrarServicio(nuevoId)
        assertEquals(4, repo.servicios().size)
    }

    @Test
    fun elRespaldoGuardaYRestauraLasOrdenes() {
        val id = repo.crearOrden("Cliente respaldo", "9845555555", "1 x Edredón  \$90.00", 90.0, 20.0)

        // Exportar copiando el archivo a una ruta temporal (equivale al documento elegido).
        val archivoRespaldo = File(contexto.cacheDir, "respaldo-test.db")
        db.close()
        File(db.rutaAbsoluta()).copyTo(archivoRespaldo, overwrite = true)

        // Se borra la orden para comprobar que la restauración la devuelve.
        db = Db(contexto)
        repo = LavanderiaRepository(db)
        db.writableDatabase.execSQL("DELETE FROM orden")
        assertNull(repo.orden(id))

        // Restaurar: reemplaza el archivo de la base.
        db.close()
        archivoRespaldo.copyTo(File(db.rutaAbsoluta()), overwrite = true)
        db = Db(contexto)
        repo = LavanderiaRepository(db)

        val restaurada = repo.orden(id)
        assertNotNull(restaurada)
        assertEquals("Cliente respaldo", restaurada!!.nombre)
        assertEquals(20.0, restaurada.pagado, 0.001)
        assertEquals(4, repo.servicios().size)
    }

    @Test
    fun respaldoRechazaUnArchivoQueNoEsBaseDeDatos() {
        val archivoFalso = File(contexto.cacheDir, "falso.db")
        archivoFalso.writeText("no es sqlite")
        val respaldo = Respaldo(contexto, db)
        val resultado = respaldo.importar(android.net.Uri.fromFile(archivoFalso))
        assertTrue(resultado.isFailure)
    }

    @Test
    fun lasPreferenciasSeGuardanYPersisten() {
        val prefs = PrefsManager(contexto)
        val config = ConfigImpresora(
            mac = "00:11:22:33:44:55",
            nombreImpresora = "PT-210",
            ancho = ConfigImpresora.ANCHO_80,
            copias = 2,
            lineasAvance = 4,
            negocio = "Lavandería El Progreso",
            dir = "Av. Juárez 123",
            fono = "9841234567",
            pie = "¡Gracias!",
            politicas = "Ropa no recogida en 30 días causa pérdida del anticipo",
            mostrarFecha = false,
            mostrarTelefonoCliente = true,
            mostrarSaldo = false,
        )
        prefs.config = config
        assertEquals(config, prefs.config)

        // Un nuevo PrefsManager lee lo mismo (persistencia real en disco).
        val otraInstancia = PrefsManager(contexto)
        assertEquals("Lavandería El Progreso", otraInstancia.config.negocio)
        assertEquals(48, otraInstancia.config.caracteresPorLinea)
        assertEquals("80 mm", otraInstancia.config.etiquetaPapel)
        assertFalse(otraInstancia.config.mostrarFecha)
        assertTrue(otraInstancia.config.tieneImpresora)
    }

    @Test
    fun lasClavesHistoricasDeCfgSiguenSiendoLegibles() {
        // La app anterior escribía estas claves: deben conservarse.
        contexto.getSharedPreferences("cfg", Context.MODE_PRIVATE).edit()
            .putString("negocio", "Lavandería Antigua")
            .putString("dir", "Calle 1")
            .putString("fono", "9990000000")
            .putString("pie", "Vuelva pronto")
            .putInt("copias", 3)
            .putString("mac", "AA:BB:CC:DD:EE:FF")
            .putInt("ancho", 48)
            .apply()

        val config = PrefsManager(contexto).config
        assertEquals("Lavandería Antigua", config.negocio)
        assertEquals("Calle 1", config.dir)
        assertEquals("9990000000", config.fono)
        assertEquals("Vuelva pronto", config.pie)
        assertEquals(3, config.copias)
        assertEquals("AA:BB:CC:DD:EE:FF", config.mac)
        assertEquals(48, config.ancho)
    }

    @Test
    fun elTrabajoDeImpresionIncluyeLogoTextoCopiasYAvance() {
        val cfg = ConfigImpresora(
            ancho = ConfigImpresora.ANCHO_58,
            copias = 2,
            lineasAvance = 3,
            negocio = "Lavandería",
            pie = "Gracias",
        )
        val datos = com.lavanderiapro.print.DatosTicket(
            config = cfg,
            folio = 7L,
            fecha = 1_700_000_000_000L,
            cliente = "Ana",
            detalle = "1 x Cobija  \$60.00",
            total = 60.0,
            pagado = 0.0,
            estado = EstadoOrden.PENDIENTE,
        )
        val bytes = com.lavanderiapro.print.Impresion.construirBytes(datos)
        assertTrue(bytes.isNotEmpty())
        // Inicializa la impresora (ESC @) y termina con corte (GS V).
        assertEquals(0x1B.toByte(), bytes[0])
        assertEquals(0x40.toByte(), bytes[1])
        assertTrue(bytes.toList().contains(0x1D.toByte()))
        // Se usa CP850 para acentos y ñ: el nombre del negocio va en mayúsculas.
        val comoTexto = String(bytes, java.nio.charset.Charset.forName("Cp850"))
        assertTrue(comoTexto.contains("LAVANDERÍA"))
        assertTrue(comoTexto.contains("Gracias"))
        // Dos copias: el folio aparece dos veces en el flujo enviado.
        assertEquals(2, comoTexto.windowed(6).count { it == "Folio:" })
    }

    @Test
    fun laOrdenGuardadaTieneElMismoDetalleQueLaVersionAnterior() {
        val id = repo.crearOrden(
            nombre = "María",
            tel = "9841234567",
            detalle = "3 kg Ropa por kilo  \$75.00\n2 x Cobija  \$120.00",
            total = 195.0,
            anticipo = 0.0,
        )
        val guardada = repo.orden(id)!!
        assertEquals("3 kg Ropa por kilo  \$75.00\n2 x Cobija  \$120.00", guardada.detalle)
    }
}
