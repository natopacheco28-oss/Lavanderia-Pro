package com.lavanderiapro.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.edit

/**
 * Preferencia de impresora / tickets del negocio.
 * Guarda las mismas claves históricas del archivo `cfg` y agrega las nuevas
 * (logo, políticas, líneas de avance, interruptores del ticket).
 */
data class ConfigImpresora(
    val mac: String = "",
    val nombreImpresora: String = "",
    val ancho: Int = ANCHO_58,
    val copias: Int = 1,
    val lineasAvance: Int = 3,
    val negocio: String = "Lavandería",
    val dir: String = "",
    val fono: String = "",
    val pie: String = "",
    val politicas: String = "",
    val mostrarFecha: Boolean = true,
    val mostrarTelefonoCliente: Boolean = true,
    val mostrarSaldo: Boolean = true,
    val logoPath: String = "",
) {
    val caracteresPorLinea: Int get() = if (ancho == ANCHO_80) 48 else 32
    val etiquetaPapel: String get() = if (ancho == ANCHO_80) "80 mm" else "58 mm"
    val tieneImpresora: Boolean get() = mac.isNotBlank()

    companion object {
        const val ANCHO_58 = 32
        const val ANCHO_80 = 48
        const val MAX_COPIAS = 3
        const val MAX_AVANCE = 8
    }
}

class PrefsManager(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    var config: ConfigImpresora
        get() = ConfigImpresora(
            mac = prefs.getString(KEY_MAC, "").orEmpty(),
            nombreImpresora = prefs.getString(KEY_NOMBRE_IMPRESORA, "").orEmpty(),
            ancho = when (prefs.getInt(KEY_ANCHO, ConfigImpresora.ANCHO_58)) {
                ConfigImpresora.ANCHO_80 -> ConfigImpresora.ANCHO_80
                else -> ConfigImpresora.ANCHO_58
            },
            copias = prefs.getInt(KEY_COPIAS, 1).coerceIn(1, ConfigImpresora.MAX_COPIAS),
            lineasAvance = prefs.getInt(KEY_AVANCE, 3).coerceIn(0, ConfigImpresora.MAX_AVANCE),
            negocio = prefs.getString(KEY_NEGOCIO, "Lavandería").orEmpty(),
            dir = prefs.getString(KEY_DIR, "").orEmpty(),
            fono = prefs.getString(KEY_FONO, "").orEmpty(),
            pie = prefs.getString(KEY_PIE, "").orEmpty(),
            politicas = prefs.getString(KEY_POLITICAS, "").orEmpty(),
            mostrarFecha = prefs.getBoolean(KEY_MOSTRAR_FECHA, true),
            mostrarTelefonoCliente = prefs.getBoolean(KEY_MOSTRAR_TEL_CLIENTE, true),
            mostrarSaldo = prefs.getBoolean(KEY_MOSTRAR_SALDO, true),
            logoPath = prefs.getString(KEY_LOGO_PATH, "").orEmpty(),
        )
        set(valor) {
            prefs.edit {
                putString(KEY_MAC, valor.mac)
                putString(KEY_NOMBRE_IMPRESORA, valor.nombreImpresora)
                putInt(KEY_ANCHO, valor.ancho)
                putInt(KEY_COPIAS, valor.copias)
                putInt(KEY_AVANCE, valor.lineasAvance)
                putString(KEY_NEGOCIO, valor.negocio)
                putString(KEY_DIR, valor.dir)
                putString(KEY_FONO, valor.fono)
                putString(KEY_PIE, valor.pie)
                putString(KEY_POLITICAS, valor.politicas)
                putBoolean(KEY_MOSTRAR_FECHA, valor.mostrarFecha)
                putBoolean(KEY_MOSTRAR_TEL_CLIENTE, valor.mostrarTelefonoCliente)
                putBoolean(KEY_MOSTRAR_SALDO, valor.mostrarSaldo)
                putString(KEY_LOGO_PATH, valor.logoPath)
            }
        }

    // ── Logo del ticket ──────────────────────────────────────────────────

    /** Copia el logo elegido de la galería al almacenamiento privado de la app. */
    fun guardarLogoDesde(uri: Uri): String? {
        return try {
            val original = appContext.contentResolver.openInputStream(uri)?.use { entrada ->
                BitmapFactory.decodeStream(entrada)
            } ?: return null
            // Reescalar: el logo nunca necesita más de 384 px de ancho para 80 mm.
            val escala = minOf(1f, 384f / original.width)
            val ancho = (original.width * escala).toInt().coerceAtLeast(1)
            val alto = (original.height * escala).toInt().coerceAtLeast(1)
            val reducida = Bitmap.createScaledBitmap(original, ancho, alto, true)
            val destino = java.io.File(appContext.filesDir, "logo_ticket.png")
            java.io.FileOutputStream(destino).use { salida ->
                reducida.compress(Bitmap.CompressFormat.PNG, 100, salida)
            }
            if (reducida !== original) original.recycle()
            destino.absolutePath
        } catch (e: Exception) {
            null
        }
    }

    fun borrarLogo(ruta: String) {
        if (ruta.isNotBlank()) {
            runCatching { java.io.File(ruta).delete() }
        }
        prefs.edit { putString(KEY_LOGO_PATH, "") }
    }

    /** Toma la URI persistente del logo para poder volver a leerlo. */
    fun tomarPermisoLectura(uri: Uri) {
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    companion object {
        const val ARCHIVO = "cfg"
        private const val KEY_MAC = "mac"
        private const val KEY_NOMBRE_IMPRESORA = "nombre_impresora"
        private const val KEY_ANCHO = "ancho"
        private const val KEY_COPIAS = "copias"
        private const val KEY_AVANCE = "avance"
        private const val KEY_NEGOCIO = "negocio"
        private const val KEY_DIR = "dir"
        private const val KEY_FONO = "fono"
        private const val KEY_PIE = "pie"
        private const val KEY_POLITICAS = "politicas"
        private const val KEY_MOSTRAR_FECHA = "mostrar_fecha"
        private const val KEY_MOSTRAR_TEL_CLIENTE = "mostrar_tel_cliente"
        private const val KEY_MOSTRAR_SALDO = "mostrar_saldo"
        private const val KEY_LOGO_PATH = "logo_path"
    }
}
