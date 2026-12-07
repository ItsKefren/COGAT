
package com.gamealerts.app

import android.content.Context

class SteamHistory(context: Context) {

    private val preferences = context.getSharedPreferences(
        "steam_history",
        Context.MODE_PRIVATE
    )

    fun findNewGames(games: List<SteamGame>): List<SteamGame> {

        if (games.isEmpty()) return emptyList()

        val saved = preferences.getStringSet(
            "registered_games",
            emptySet()
        )?.toMutableSet() ?: mutableSetOf()

        val initialized = preferences.getBoolean(
            "initialized",
            false
        )

        val newGames = if (!initialized) {
            emptyList()
        } else {
            games.filter { game ->
                gameKey(game) !in saved
            }
        }

        games.forEach { game ->
            saved.add(gameKey(game))
        }

        preferences.edit()
            .putStringSet("registered_games", saved)
            .putBoolean("initialized", true)
            .apply()

        return newGames
    }

    private fun gameKey(game: SteamGame): String {
        return "${game.id}_${game.packageId}"
    }
}
