package io.github.itskefren.cogat

import android.content.Context

/**
 * nuevos: promociones gratuitas activas que la app no había visto nunca.
 * activadas: promociones que antes estaban "próximamente" y ya están activas.
 */
data class NovedadesEpic(
    val nuevos: List<EpicGame>,
    val activadas: List<EpicGame>
)

class EpicHistory(context: Context) {

    private val preferences = context.getSharedPreferences(
        "epic_history",
        Context.MODE_PRIVATE
    )

    fun buscarNovedades(games: List<EpicGame>): NovedadesEpic {

        if (games.isEmpty()) return NovedadesEpic(emptyList(), emptyList())

        val saved = preferences.getStringSet(
            "registered_games",
            emptySet()
        )?.toMutableSet() ?: mutableSetOf()

        val initialized = preferences.getBoolean(
            "initialized",
            false
        )

        val nuevos = mutableListOf<EpicGame>()
        val activadas = mutableListOf<EpicGame>()

        if (initialized) {
            games.filter { !it.upcoming }.forEach { game ->
                if (gameKey(game) !in saved) {
                    if (upcomingKey(game) in saved) {
                        activadas.add(game)
                    } else {
                        nuevos.add(game)
                    }
                }
            }
        }

        games.forEach { game ->
            saved.add(gameKey(game))
        }

        preferences.edit()
            .putStringSet("registered_games", saved)
            .putBoolean("initialized", true)
            .apply()

        return NovedadesEpic(nuevos, activadas)
    }

    // Incluye "upcoming" para poder distinguir una promoción próxima
    // de la misma promoción cuando ya está activa.
    private fun gameKey(game: EpicGame): String =
        "${game.id}_${game.startDate}_${game.endDate}_${game.upcoming}"

    private fun upcomingKey(game: EpicGame): String =
        "${game.id}_${game.startDate}_${game.endDate}_true"
}
