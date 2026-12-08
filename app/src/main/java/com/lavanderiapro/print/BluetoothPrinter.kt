package com.lavanderiapro.print

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.util.UUID

enum class PermisoBluetooth { CONCEDIDO, FALTA_PERMISO, NO_DISPONIBLE }

data class ImpresoraVinculada(val nombre: String, val mac: String)

/** Resultado de una operación de impresión, con mensaje listo para mostrar. */
sealed interface ResultadoImpresion {
    data object Exito : ResultadoImpresion
    data class Error(val motivo: ErrorImpresion, val detalle: String) : ResultadoImpresion
}

enum class ErrorImpresion(val mensaje: String) {
    BLUETOOTH_APAGADO(
        "El Bluetooth está apagado. Enciéndelo y vuelve a intentar."
    ),
    SIN_PERMISO(
        "Falta el permiso de Bluetooth. Acepta el permiso y vuelve a tocar el botón."
    ),
    SIN_IMPRESORA(
        "No hay impresora elegida. Toca “Elegir impresora”."
    ),
    NO_VINCULADA(
        "La impresora guardada no está vinculada a este equipo. Vincúlala en los ajustes de Bluetooth o elige otra."
    ),
    CONEXION(
        "No se pudo conectar con la impresora. Verifica que esté encendida y cerca."
    ),
    BLUETOOTH_NO_DISPONIBLE(
        "Este equipo no tiene Bluetooth disponible."
    ),
}

/**
 * Comunicación real con impresoras térmicas Bluetooth (SPP, 58/80 mm).
 * Nunca se llama desde el hilo principal: el llamador usa Dispatchers.IO.
 */
class BluetoothPrinter(private val context: Context) {

    private val manager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager

    private val adaptador: BluetoothAdapter? get() = manager?.adapter

    fun estadoPermiso(): PermisoBluetooth = when {
        adaptador == null -> PermisoBluetooth.NO_DISPONIBLE
        requierePermiso() && !tienePermiso() -> PermisoBluetooth.FALTA_PERMISO
        else -> PermisoBluetooth.CONCEDIDO
    }

    fun requierePermiso(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun tienePermiso(): Boolean = !requierePermiso() || ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.BLUETOOTH_CONNECT,
    ) == PackageManager.PERMISSION_GRANTED

    fun bluetoothEncendido(): Boolean = try {
        adaptador?.isEnabled == true
    } catch (e: SecurityException) {
        false
    }

    /** Impresoras ya vinculadas al equipo. Devuelve lista vacía si falta permiso o BT está apagado. */
    @SuppressLint("MissingPermission")
    fun vinculadas(): List<ImpresoraVinculada> {
        if (!tienePermiso()) return emptyList()
        return try {
            adaptador?.bondedDevices.orEmpty()
                .map { ImpresoraVinculada(nombreSeguro(it), it.address) }
                .sortedBy { it.nombre.lowercase() }
        } catch (e: SecurityException) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    private fun nombreSeguro(dispositivo: BluetoothDevice): String =
        try {
            dispositivo.name?.takeIf { it.isNotBlank() } ?: "Impresora sin nombre"
        } catch (e: SecurityException) {
            "Impresora sin nombre"
        }

    /**
     * Envía los bytes a la impresora indicada y devuelve el resultado.
     * Bloqueante: usar en Dispatchers.IO.
     */
    @SuppressLint("MissingPermission")
    fun imprimir(mac: String, bytes: ByteArray): ResultadoImpresion {
        if (mac.isBlank()) return ResultadoImpresion.Error(ErrorImpresion.SIN_IMPRESORA, "")
        if (adaptador == null) {
            return ResultadoImpresion.Error(ErrorImpresion.BLUETOOTH_NO_DISPONIBLE, "")
        }
        if (!tienePermiso()) return ResultadoImpresion.Error(ErrorImpresion.SIN_PERMISO, "")
        if (!bluetoothEncendido()) {
            return ResultadoImpresion.Error(ErrorImpresion.BLUETOOTH_APAGADO, "")
        }
        val dispositivo = try {
            adaptador?.getRemoteDevice(mac)
        } catch (e: IllegalArgumentException) {
            null
        } ?: return ResultadoImpresion.Error(ErrorImpresion.NO_VINCULADA, mac)

        if (dispositivo.bondState != BluetoothDevice.BOND_BONDED) {
            return ResultadoImpresion.Error(ErrorImpresion.NO_VINCULADA, mac)
        }

        var socket: BluetoothSocket? = null
        return try {
            val conexion: BluetoothSocket = dispositivo.createRfcommSocketToServiceRecord(SPP_UUID)
            socket = conexion
            try {
                adaptador?.cancelDiscovery()
            } catch (e: SecurityException) {
                // Sin permiso para cancelar el descubrimiento: no es crítico.
            }
            conexion.connect()
            conexion.outputStream.use { salida ->
                salida.write(bytes)
                salida.flush()
            }
            // Pausa breve para que la impresora termine el buffer antes de cerrar.
            Thread.sleep(700)
            ResultadoImpresion.Exito
        } catch (e: SecurityException) {
            ResultadoImpresion.Error(ErrorImpresion.SIN_PERMISO, e.message.orEmpty())
        } catch (e: Exception) {
            ResultadoImpresion.Error(ErrorImpresion.CONEXION, e.message.orEmpty())
        } finally {
            runCatching { socket?.close() }
        }
    }

    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }
}
