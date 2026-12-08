package com.lavanderiapro.ui.navigation

import kotlinx.serialization.Serializable

/**
 * Rutas tipadas de Navigation Compose.
 * Cada pantalla es un objeto serializable; los argumentos viajan en el objeto.
 */
@Serializable data object RutaInicio

@Serializable data object RutaNuevaOrden

@Serializable data class RutaOrdenes(val filtro: String = FILTRO_HISTORIAL)

@Serializable data class RutaDetalleOrden(val id: Long = 0L)

@Serializable data object RutaCaja

@Serializable data object RutaAjustes

@Serializable data object RutaPrecios

@Serializable data object RutaImpresora

@Serializable data object RutaRespaldo

const val FILTRO_PENDIENTES = "pendientes"
const val FILTRO_LISTAS = "listas"
const val FILTRO_HISTORIAL = "historial"
