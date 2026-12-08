package com.lavanderiapro

import android.content.Context
import com.lavanderiapro.data.Db
import com.lavanderiapro.data.LavanderiaRepository
import com.lavanderiapro.data.PrefsManager
import com.lavanderiapro.data.Respaldo
import com.lavanderiapro.print.BluetoothPrinter

/**
 * Dependencias de la app (sin frameworks de inyección para mantener el APK simple).
 * Se crean una sola vez y se comparten entre pantallas.
 */
object AppContainer {

    @Volatile private var db: Db? = null
    @Volatile private var repo: LavanderiaRepository? = null
    @Volatile private var prefs: PrefsManager? = null
    @Volatile private var impresora: BluetoothPrinter? = null
    @Volatile private var respaldo: Respaldo? = null

    fun db(context: Context): Db = db ?: synchronized(this) {
        db ?: Db(context.applicationContext).also { db = it }
    }

    fun repositorio(context: Context): LavanderiaRepository =
        repo ?: synchronized(this) {
            repo ?: LavanderiaRepository(db(context)).also { repo = it }
        }

    fun prefs(context: Context): PrefsManager = prefs ?: synchronized(this) {
        prefs ?: PrefsManager(context.applicationContext).also { prefs = it }
    }

    fun impresora(context: Context): BluetoothPrinter =
        impresora ?: synchronized(this) {
            impresora ?: BluetoothPrinter(context.applicationContext).also { impresora = it }
        }

    fun respaldo(context: Context): Respaldo = respaldo ?: synchronized(this) {
        respaldo ?: Respaldo(context.applicationContext, db(context)).also { respaldo = it }
    }
}
