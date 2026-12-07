package com.gamealerts.app

import android.content.Context

/**
 * Juegos que el usuario marcó como reclamados a mano.
 * Epic y Steam no ofrecen una forma pública de saberlo automáticamente.
 */
class Reclamados(context: Context) {

    private val prefs = context.getSharedPreferences(
        "reclamados",
        Context.MODE_PRIVATE
    )

    private fun leer(): Set<String> =
        prefs.getStringSet("claves", emptySet()) ?: emptySet()

    fun esReclamado(clave: String): Boolean = leer().contains(clave)

    /** Devuelve el nuevo estado: true si quedó reclamado. */
    fun alternar(clave: String): Boolean {
        // Siempre se copia el conjunto: el que devuelve Android no se debe modificar.
        val nuevo = leer().toMutableSet()

        val ahoraReclamado = if (nuevo.contains(clave)) {
            nuevo.remove(clave)
            false
        } else {
            nuevo.add(clave)
            true
        }

        prefs.edit().putStringSet("claves", nuevo).apply()

        return ahoraReclamado
    }

    fun firma(): Int = leer().hashCode()

    companion object {
        fun claveEpic(id: String) = "epic_$id"
        fun claveSteam(id: String) = "steam_$id"
    }
}
