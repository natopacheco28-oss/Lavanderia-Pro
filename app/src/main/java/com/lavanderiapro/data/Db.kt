package com.lavanderiapro.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Base de datos histórica de la app: archivo `lav.db`, versión 1.
 *
 * IMPORTANTE: el esquema y los datos iniciales son los de la versión Java.
 * Una instalación nueva sobre la app anterior debe encontrar exactamente las
 * mismas tablas (orden, pago, precio) para no perder órdenes ni precios.
 */
class Db(private val contexto: Context) :
    SQLiteOpenHelper(contexto.applicationContext, NOMBRE, null, VERSION) {

    /** Ruta física del archivo `lav.db`, usada por el respaldo. */
    fun rutaAbsoluta(): String = contexto.getDatabasePath(NOMBRE).absolutePath

    init {
        // Sin WAL: el respaldo copia un único archivo y queda íntegro.
        setWriteAheadLoggingEnabled(false)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE orden(id INTEGER PRIMARY KEY AUTOINCREMENT, nombre TEXT, tel TEXT," +
                "detalle TEXT, total REAL, pagado REAL, estado INTEGER, fecha INTEGER)"
        )
        db.execSQL("CREATE TABLE pago(monto REAL, fecha INTEGER)")
        db.execSQL("CREATE TABLE precio(id INTEGER PRIMARY KEY, nombre TEXT, kilo INTEGER, precio REAL)")
        val base = listOf(
            arrayOf("Ropa por kilo", 1, 25.0),
            arrayOf("Edredón", 0, 90.0),
            arrayOf("Cobija", 0, 60.0),
            arrayOf("Camisa planchada", 0, 20.0),
        )
        for (p in base) {
            db.execSQL(
                "INSERT INTO precio(nombre,kilo,precio) VALUES(?,?,?)",
                arrayOf(p[0], p[1], p[2]),
            )
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // La versión 1 es definitiva; no hay migraciones pendientes.
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // No borrar datos si alguien vuelve a una versión anterior de la app.
    }

    companion object {
        const val NOMBRE = "lav.db"
        const val VERSION = 1
    }
}

/** Acceso a datos: todas las funciones son suspend y se ejecutan en Dispatchers.IO. */
class LavanderiaRepository(private val db: Db) {

    // ── Órdenes ──────────────────────────────────────────────────────────

    fun crearOrden(
        nombre: String,
        tel: String,
        detalle: String,
        total: Double,
        anticipo: Double,
    ): Long {
        val valores = ContentValues().apply {
            put("nombre", nombre)
            put("tel", tel)
            put("detalle", detalle)
            put("total", total)
            put("pagado", anticipo)
            put("estado", EstadoOrden.PENDIENTE.codigo)
            put("fecha", System.currentTimeMillis())
        }
        val id = db.writableDatabase.insertOrThrow("orden", null, valores)
        if (anticipo > 0.0) registrarPago(anticipo)
        return id
    }

    fun orden(id: Long): Orden? = db.readableDatabase.rawQuery(
        "SELECT id,nombre,tel,detalle,total,pagado,estado,fecha FROM orden WHERE id=?",
        arrayOf(id.toString()),
    ).use { c -> if (c.moveToFirst()) leerOrden(c) else null }

    /**
     * Órdenes para la lista de trabajo.
     * @param filtroEstado null = historial completo.
     * @param texto búsqueda por nombre, teléfono o folio (vacío = todas).
     */
    fun ordenes(filtroEstado: EstadoOrden?, texto: String, limite: Int = 200): List<Orden> {
        val q = texto.trim()
        val args = ArrayList<String>()
        val cond = StringBuilder("1=1")
        if (filtroEstado != null) {
            cond.append(" AND estado=?")
            args.add(filtroEstado.codigo.toString())
        }
        if (q.isNotEmpty()) {
            cond.append(" AND (nombre LIKE ? OR tel LIKE ? OR CAST(id AS TEXT)=?)")
            args.add("%$q%")
            args.add("%$q%")
            args.add(q.trimStart('#'))
        }
        return db.readableDatabase.rawQuery(
            "SELECT id,nombre,tel,detalle,total,pagado,estado,fecha FROM orden" +
                " WHERE $cond ORDER BY id DESC LIMIT $limite",
            args.toTypedArray(),
        ).use { c ->
            val lista = ArrayList<Orden>(c.count)
            while (c.moveToNext()) lista.add(leerOrden(c))
            lista
        }
    }

    private fun leerOrden(c: Cursor) = Orden(
        id = c.getLong(0),
        nombre = c.getString(1) ?: "",
        tel = c.getString(2) ?: "",
        detalle = c.getString(3) ?: "",
        total = c.getDouble(4),
        pagado = c.getDouble(5),
        estado = EstadoOrden.desde(c.getInt(6)),
        fecha = c.getLong(7),
    )

    fun cambiarEstado(id: Long, estado: EstadoOrden) {
        db.writableDatabase.execSQL(
            "UPDATE orden SET estado=${estado.codigo} WHERE id=$id",
        )
    }

    /** Cobra el saldo pendiente y marca la orden como entregada. */
    fun entregarYcobrar(id: Long) {
        val o = orden(id) ?: return
        val saldo = o.saldo
        if (saldo > 0.0) registrarPago(saldo)
        db.writableDatabase.execSQL("UPDATE orden SET pagado=total, estado=${EstadoOrden.ENTREGADA.codigo} WHERE id=$id")
    }

    /**
     * Cancela la orden y devuelve el anticipo recibido (movimiento negativo en caja).
     * Devuelve el monto devuelto para mostrarlo en pantalla.
     */
    fun cancelarYdevolver(id: Long): Double {
        val o = orden(id) ?: return 0.0
        val devolver = Moneda.redondear(o.pagado)
        if (devolver > 0.0) registrarPago(-devolver)
        db.writableDatabase.execSQL(
            "UPDATE orden SET pagado=0, estado=${EstadoOrden.CANCELADA.codigo} WHERE id=$id",
        )
        return devolver
    }

    fun registrarPago(monto: Double) {
        db.writableDatabase.execSQL(
            "INSERT INTO pago(monto,fecha) VALUES(?,?)",
            arrayOf(monto, System.currentTimeMillis()),
        )
    }

    // ── Servicios / precios ──────────────────────────────────────────────

    fun servicios(): List<Servicio> = db.readableDatabase.rawQuery(
        "SELECT id,nombre,kilo,precio FROM precio ORDER BY id",
        null,
    ).use { c ->
        val lista = ArrayList<Servicio>(c.count)
        while (c.moveToNext()) {
            lista.add(
                Servicio(
                    id = c.getLong(0),
                    nombre = c.getString(1) ?: "",
                    porKilo = c.getInt(2) == 1,
                    precio = c.getDouble(3),
                )
            )
        }
        lista
    }

    fun guardarServicio(id: Long, nombre: String, porKilo: Boolean, precio: Double): Long {
        val valores = ContentValues().apply {
            put("nombre", nombre)
            put("kilo", if (porKilo) 1 else 0)
            put("precio", precio)
        }
        return if (id == 0L) {
            db.writableDatabase.insert("precio", null, valores)
        } else {
            db.writableDatabase.update("precio", valores, "id=$id", null)
            id
        }
    }

    fun borrarServicio(id: Long) {
        db.writableDatabase.delete("precio", "id=$id", null)
    }

    // ── Caja del día ─────────────────────────────────────────────────────

    fun cajaDeHoy(inicioDelDia: Long): CajaDelDia {
        val cobrado = escalar("SELECT TOTAL(monto) FROM pago WHERE fecha>=$inicioDelDia")
        val porCobrar = escalar("SELECT TOTAL(total-pagado) FROM orden WHERE estado<2")
        val cantidad = escalar("SELECT COUNT(*) FROM orden WHERE fecha>=$inicioDelDia").toInt()
        val pendientes = escalar("SELECT COUNT(*) FROM orden WHERE estado=0").toInt()
        val listas = escalar("SELECT COUNT(*) FROM orden WHERE estado=1").toInt()
        val creado = escalar("SELECT TOTAL(total) FROM orden WHERE fecha>=$inicioDelDia AND estado<>3")
        return CajaDelDia(
            cobradoEfectivo = Moneda.redondear(cobrado),
            porCobrar = Moneda.redondear(porCobrar),
            cantidadOrdenes = cantidad,
            cantidadPendientes = pendientes,
            cantidadListas = listas,
            totalCreado = Moneda.redondear(creado),
        )
    }

    private fun escalar(sql: String): Double = db.readableDatabase.rawQuery(sql, null).use { c ->
        if (c.moveToFirst() && !c.isNull(0)) c.getDouble(0) else 0.0
    }

    // ── Datos para gráficas ──────────────────────────────────────────────

    /** Conteo de órdenes por estado, indexado por el código de estado. */
    fun ordenesPorEstado(): Map<EstadoOrden, Int> {
        val mapa = EstadoOrden.entries.associateWith { 0 }.toMutableMap()
        db.readableDatabase.rawQuery("SELECT estado, COUNT(*) FROM orden GROUP BY estado", null).use { c ->
            while (c.moveToNext()) {
                val e = EstadoOrden.desde(c.getInt(0))
                mapa[e] = c.getInt(1)
            }
        }
        return mapa
    }

    /** Cobros (solo positivos) por servicio dentro de un rango de fechas. */
    fun cobrosPorServicio(desde: Long): List<Pair<String, Double>> {
        val resultado = ArrayList<Pair<String, Double>>()
        db.readableDatabase.rawQuery(
            "SELECT nombre, TOTAL(total) AS t FROM orden WHERE fecha>=$desde AND estado<>3" +
                " GROUP BY nombre ORDER BY t DESC LIMIT 8",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val nombre = c.getString(0)?.takeIf { it.isNotBlank() } ?: "Cliente sin nombre"
                resultado.add(nombre to Moneda.redondear(c.getDouble(1)))
            }
        }
        return resultado
    }
}
