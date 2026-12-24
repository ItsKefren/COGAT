package com.gamealerts.app

import android.content.Context

/**
 * Recuerda qué ofertas ya se tuvieron en cuenta, para avisar solo de las
 * nuevas. Solo guarda las ofertas de la última consulta: si una oferta
 * desaparece y vuelve más adelante, cuenta otra vez como nueva.
 */
class OfertasHistory(context: Context) {

    private val preferences = context.getSharedPreferences(
        "ofertas_history",
        Context.MODE_PRIVATE
    )

    fun buscarNuevas(
        todas: List<SteamDeal>,
        descuentoMinimo: Int
    ): List<SteamDeal> {

        val vistas = preferences.getStringSet("vistas", emptySet()) ?: emptySet()
        val inicializado = preferences.getBoolean("inicializado", false)

        val nuevas = if (!inicializado) {
            emptyList()
        } else {
            todas.filter { it.discount >= descuentoMinimo && clave(it) !in vistas }
        }

        preferences.edit()
            .putStringSet("vistas", todas.map { clave(it) }.toSet() + if (vistas.size < 3000) vistas else emptySet())
            .putBoolean("inicializado", true)
            .apply()

        return nuevas
    }

    private fun clave(deal: SteamDeal): String = "${deal.id}_${deal.discount}"
}
