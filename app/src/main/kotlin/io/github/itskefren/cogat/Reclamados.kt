package io.github.itskefren.cogat

import android.content.Context
import org.json.JSONObject

/** Datos de un juego reclamado, guardados para poder mostrarlo después. */
data class EntradaReclamado(
    val clave: String,
    val plataforma: String,   // "EPIC" o "STEAM"
    val name: String,
    val image: String,
    val url: String,
    val fecha: Long           // 0 si no se conoce (reclamados con versiones anteriores)
)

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

    /** Todas las claves marcadas como reclamadas. */
    fun claves(): Set<String> = leer()

    /**
     * Devuelve el nuevo estado: true si quedó reclamado.
     * Al reclamar se guarda el juego (nombre, imagen, enlace) para que siga
     * apareciendo en la lista de reclamados cuando la promoción termine.
     */
    fun alternar(clave: String, juego: EntradaReclamado): Boolean {
        // Siempre se copia el conjunto: el que devuelve Android no se debe modificar.
        val nuevo = leer().toMutableSet()

        val ahoraReclamado = if (nuevo.contains(clave)) {
            nuevo.remove(clave)
            quitarDetalle(clave)
            false
        } else {
            nuevo.add(clave)
            guardarDetalle(juego)
            true
        }

        prefs.edit().putStringSet("claves", nuevo).apply()

        return ahoraReclamado
    }

    fun guardarDetalle(juego: EntradaReclamado) {
        val todos = leerDetalles()

        todos.put(
            juego.clave,
            JSONObject()
                .put("plataforma", juego.plataforma)
                .put("name", juego.name)
                .put("image", juego.image)
                .put("url", juego.url)
                .put("fecha", juego.fecha)
        )

        prefs.edit().putString("detalles", todos.toString()).apply()
    }

    private fun quitarDetalle(clave: String) {
        val todos = leerDetalles()
        todos.remove(clave)
        prefs.edit().putString("detalles", todos.toString()).apply()
    }

    /** Detalles guardados, por clave. */
    fun obtenerDetalles(): Map<String, EntradaReclamado> {
        val todos = leerDetalles()
        val mapa = mutableMapOf<String, EntradaReclamado>()

        for (clave in todos.keys()) {
            val o = todos.optJSONObject(clave) ?: continue

            mapa[clave] = EntradaReclamado(
                clave = clave,
                plataforma = o.optString("plataforma"),
                name = o.optString("name"),
                image = o.optString("image"),
                url = o.optString("url"),
                fecha = o.optLong("fecha")
            )
        }

        return mapa
    }

    private fun leerDetalles(): JSONObject =
        try {
            JSONObject(prefs.getString("detalles", "{}") ?: "{}")
        } catch (e: Exception) {
            JSONObject()
        }

    fun firma(): Int =
        listOf(leer(), prefs.getString("detalles", "")).hashCode()

    companion object {
        fun claveEpic(id: String) = "epic_$id"
        fun claveSteam(id: String) = "steam_$id"
        fun claveGog(id: String) = "gog_$id"
    }
}
