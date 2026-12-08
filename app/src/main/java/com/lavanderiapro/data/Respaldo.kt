package com.lavanderiapro.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream

/**
 * Respaldo completo de la base `lav.db` (un solo archivo, sin WAL).
 * La restauración reemplaza el archivo y cierra la conexión para que la app
 * vuelva a leer los datos restaurados.
 */
class Respaldo(private val context: Context, private val db: Db) {

    fun nombreSugerido(): String {
        val marca = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US)
            .format(java.util.Date())
        return "respaldo-lavanderia-$marca.db"
    }

    fun exportar(destino: Uri): Result<Long> = runCatching {
        val origen = File(db.rutaAbsoluta())
        if (!origen.exists()) error("No se encontró la base de datos")
        // Copia consistente: se cierra la conexión antes de copiar.
        db.close()
        val salida: OutputStream = context.contentResolver.openOutputStream(destino, "wt")
            ?: error("No se pudo abrir el destino")
        salida.use { out ->
            origen.inputStream().use { entrada -> entrada.copyTo(out) }
            out.flush()
        }
        origen.length()
    }

    fun importar(origen: Uri): Result<Unit> = runCatching {
        val entrada: InputStream = context.contentResolver.openInputStream(origen)
            ?: error("No se pudo leer el archivo elegido")
        val archivo = File(db.rutaAbsoluta())
        db.close()
        // Validación mínima: SQLite empieza con "SQLite format 3".
        val cabecera = ByteArray(16)
        entrada.use { input ->
            val leidos = input.read(cabecera)
            if (leidos < 16 || String(cabecera) != "SQLite format 3\u0000") {
                error("El archivo elegido no es un respaldo válido de Lavandería Pro")
            }
            FileOutputStream(archivo).use { out ->
                out.write(cabecera)
                input.copyTo(out)
                out.flush()
            }
        }
        // Limpiar archivos auxiliares de SQLite que podrían quedar del archivo previo.
        File(archivo.absolutePath + "-wal").delete()
        File(archivo.absolutePath + "-shm").delete()
        File(archivo.absolutePath + "-journal").delete()
        // La próxima consulta abre una conexión nueva sobre el archivo restaurado.
        db.close()
        archivo.length()
    }

    fun tamanoBase(): Long = runCatching { File(db.rutaAbsoluta()).length() }.getOrDefault(0L)
}
