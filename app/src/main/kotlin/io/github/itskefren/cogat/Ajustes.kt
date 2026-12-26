package io.github.itskefren.cogat

import android.content.Context

/** Preferencias del usuario (pantalla de Ajustes). */
class Ajustes(context: Context) {

    private val prefs = context.getSharedPreferences(
        "ajustes",
        Context.MODE_PRIVATE
    )

    var avisarEpic: Boolean
        get() = prefs.getBoolean("avisar_epic", true)
        set(v) = prefs.edit().putBoolean("avisar_epic", v).apply()

    var avisarSteam: Boolean
        get() = prefs.getBoolean("avisar_steam", true)
        set(v) = prefs.edit().putBoolean("avisar_steam", v).apply()

    var avisarGog: Boolean
        get() = prefs.getBoolean("avisar_gog", true)
        set(v) = prefs.edit().putBoolean("avisar_gog", v).apply()

    var avisarKeys: Boolean
        get() = prefs.getBoolean("avisar_keys", true)
        set(v) = prefs.edit().putBoolean("avisar_keys", v).apply()

    var modoOscuro: Boolean
        get() = prefs.getBoolean("modo_oscuro", true)
        set(v) = prefs.edit().putBoolean("modo_oscuro", v).apply()

    var silencioNocturno: Boolean
        get() = prefs.getBoolean("silencio_nocturno", false)
        set(v) = prefs.edit().putBoolean("silencio_nocturno", v).apply()

    /** Avisar cuando una promo "próxima" de Epic pasa a estar activa. */
    var avisarActivacion: Boolean
        get() = prefs.getBoolean("avisar_activacion", true)
        set(v) = prefs.edit().putBoolean("avisar_activacion", v).apply()

    /** Recordatorio antes de que termine una promo de Epic. */
    var recordarFin: Boolean
        get() = prefs.getBoolean("recordar_fin", true)
        set(v) = prefs.edit().putBoolean("recordar_fin", v).apply()

    var horasAntes: Int
        get() = prefs.getInt("horas_antes", 6)
        set(v) = prefs.edit().putInt("horas_antes", v).apply()

    /** Avisos de ofertas con gran descuento (apagado por defecto). */
    var avisarOfertas: Boolean
        get() = prefs.getBoolean("avisar_ofertas_v4", true)
        set(v) = prefs.edit().putBoolean("avisar_ofertas_v4", v).apply()

    var descuentoMinimo: Int
        get() = prefs.getInt("descuento_min_v4", 90)
        set(v) = prefs.edit().putInt("descuento_min_v4", v).apply()

    /** Cada cuántos minutos consulta en segundo plano (mínimo 15). */
    var frecuenciaMinutos: Int
        get() = prefs.getInt("frecuencia_min", 15)
        set(v) = prefs.edit().putInt("frecuencia_min", v).apply()

    var ocultarReclamados: Boolean
        get() = prefs.getBoolean("ocultar_reclamados", false)
        set(v) = prefs.edit().putBoolean("ocultar_reclamados", v).apply()

    /** Cambia cuando cambia cualquier ajuste (para redibujar la pantalla). */
    fun firma(): String = prefs.all.toSortedMap().toString()
}
