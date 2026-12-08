package com.lavanderiapro.ui.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Abre WhatsApp con el ticket ya escrito. Es la única función de la app que usa red.
 * @param telefono número en formato internacional (52XXXXXXXXXX) o null para elegir contacto.
 * @return true si se pudo abrir WhatsApp.
 */
fun abrirWhatsApp(contexto: Context, telefono: String?, texto: String): Boolean {
    val url = if (telefono.isNullOrBlank()) {
        "https://wa.me/?text=" + Uri.encode(texto)
    } else {
        "https://wa.me/$telefono?text=" + Uri.encode(texto)
    }
    return try {
        contexto.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: Exception) {
        false
    }
}

/** Normaliza un teléfono local de 10 dígitos a formato internacional mexicano. */
fun telefonoInternacional(numero: String): String? {
    val soloDigitos = numero.filter { it.isDigit() }
    return when {
        soloDigitos.length == 10 -> "52$soloDigitos"
        soloDigitos.length in 11..13 -> soloDigitos
        else -> null
    }
}
