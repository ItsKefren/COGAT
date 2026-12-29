package io.github.itskefren.cogat

import android.content.Context
import android.util.Log
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.io.IOException
import java.time.Instant

class GameWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {

    override fun doWork(): Result {
        Log.d("GameAlerts", "Iniciando consulta")

        val contexto = applicationContext
        val ajustes = Ajustes(contexto)
        val forzar = inputData.getBoolean(Programador.CLAVE_FORZAR, false)

        Notificador.crearCanales(contexto)

        val epicOk = consultarEpic(ajustes)
        val steamOk = consultarSteam(ajustes)

        consultarExtra("GOG", ajustes.avisarGog) {
            GogApi().getFreeGames().map {
                SteamGame("gog-${it.id}", "gog-${it.id}", it.name, it.image, it.url, "GOG")
            }
        }
        consultarExtra("KEY", ajustes.avisarKeys) { KeysApi.getGiveaways() }

        consultarOfertas(ajustes, forzar)
        enviarRecordatorios(ajustes)

        MonitorState(contexto).marcarConsulta()

        Log.d("GameAlerts", "Consulta finalizada")

        // Si fallaron las dos tiendas, WorkManager reintenta más tarde.
        return if (!epicOk && !steamOk) Result.retry() else Result.success()
    }

    // ---------------------------------------------------------------
    // Epic
    // ---------------------------------------------------------------

    private fun consultarEpic(ajustes: Ajustes): Boolean {
        val state = MonitorState(applicationContext)

        return try {
            val games = EpicApi().getFreeGames()

            state.guardarEpic(games.size, Estados.CONECTADO)
            state.limpiarFallosDeFormato("epic")
            state.guardarEpicGames(games)

            Historial(applicationContext).registrarEpic(games)

            val novedades = EpicHistory(applicationContext)
                .buscarNovedades(games)

            Log.d(
                "GameAlerts",
                "Epic: ${games.size} promociones, " +
                    "${novedades.nuevos.size} nuevas, " +
                    "${novedades.activadas.size} activadas"
            )

            val reclamados = Reclamados(applicationContext)

            if (ajustes.avisarEpic) {
                novedades.nuevos
                    .filter { !reclamados.esReclamado(Reclamados.claveEpic(it.id)) }
                    .forEach { game ->
                        Notificador.enviar(
                            context = applicationContext,
                            canal = Notificador.CANAL_GRATIS,
                            id = "epic-nuevo-${game.id}".hashCode(),
                            titulo = "¡Nuevo juego gratis en Epic Games!",
                            texto = "${game.name} está gratis ahora en la Epic Games Store.",
                            url = game.url
                        )
                    }
            }

            if (ajustes.avisarEpic && ajustes.avisarActivacion) {
                novedades.activadas
                    .filter { !reclamados.esReclamado(Reclamados.claveEpic(it.id)) }
                    .forEach { game ->
                        Notificador.enviar(
                            context = applicationContext,
                            canal = Notificador.CANAL_GRATIS,
                            id = "epic-activa-${game.id}".hashCode(),
                            titulo = "¡Ya está gratis en Epic Games!",
                            texto = "${game.name} dejó de ser “próximamente” y ya puedes reclamarlo.",
                            url = game.url
                        )
                    }
            }

            true
        } catch (e: Exception) {
            state.guardarEpic(
                state.obtenerEpicTotal(),
                registrarFallo("epic", "Epic Games", e)
            )
            false
        }
    }

    // ---------------------------------------------------------------
    // Steam (gratis)
    // ---------------------------------------------------------------

    private fun consultarSteam(ajustes: Ajustes): Boolean {
        val state = MonitorState(applicationContext)

        return try {
            val games = SteamApi().getFreeGames()

            state.guardarSteam(games.size, Estados.CONECTADO)
            state.limpiarFallosDeFormato("steam")
            state.guardarSteamGames(games)

            Historial(applicationContext).registrarSteam(games)

            val newGames = SteamHistory(applicationContext).findNewGames(games)

            Log.d(
                "GameAlerts",
                "Steam: ${games.size} promociones, ${newGames.size} nuevas"
            )

            if (ajustes.avisarSteam) {
                val reclamados = Reclamados(applicationContext)

                newGames
                    .filter { !reclamados.esReclamado(Reclamados.claveSteam(it.id)) }
                    .forEach { game ->
                        Notificador.enviar(
                            context = applicationContext,
                            canal = Notificador.CANAL_GRATIS,
                            id = "steam-${game.id}".hashCode(),
                            titulo = "¡Nuevo juego gratis en Steam!",
                            texto = "${game.name} tiene una promoción gratuita en Steam.",
                            url = game.url
                        )
                    }
            }

            true
        } catch (e: Exception) {
            state.guardarSteam(
                state.obtenerSteamTotal(),
                registrarFallo("steam", "Steam", e)
            )
            false
        }
    }

    // ---------------------------------------------------------------
    // GOG y keys
    // ---------------------------------------------------------------

    private fun consultarExtra(tienda: String, avisar: Boolean, consulta: () -> List<SteamGame>) {
        try {
            val games = consulta()
            MonitorState(applicationContext).guardarExtras(tienda, games)
            Historial(applicationContext).registrarSteam(games)

            // La primera consulta solo registra lo que ya hay.
            val prefs = applicationContext.getSharedPreferences("vistos_extra", Context.MODE_PRIVATE)
            val vistos = prefs.getStringSet(tienda, null)
            prefs.edit().putStringSet(tienda, vistos.orEmpty() + games.map { it.id }).apply()
            if (vistos == null || !avisar) return

            val reclamados = Reclamados(applicationContext)
            val estado = MonitorState(applicationContext)
            val yaAvisados = if (tienda != "KEY") emptySet() else
                (estado.obtenerEpicGames().filter { !it.upcoming }.map { it.name } +
                    estado.obtenerSteamGames().map { it.name } +
                    estado.obtenerExtras("GOG").map { it.name }).map { tituloBase(it) }.toSet()

            games.filter { it.id !in vistos && tituloBase(it.name) !in yaAvisados }
                .filter { !reclamados.esReclamado(Reclamados.claveSteam(it.id)) }
                .forEach { game ->
                    Notificador.enviar(
                        context = applicationContext,
                        canal = Notificador.CANAL_GRATIS,
                        id = "gratis-${game.id}".hashCode(),
                        titulo = "¡Gratis! ${nombreTienda(tienda)}",
                        texto = game.name,
                        url = game.url
                    )
                }
        } catch (e: Exception) {
            Log.e("GameAlerts", "Error consultando $tienda", e)
        }
    }

    // ---------------------------------------------------------------
    // Ofertas con gran descuento (Steam)
    // ---------------------------------------------------------------

    private fun consultarOfertas(ajustes: Ajustes, forzar: Boolean) {
        val state = MonitorState(applicationContext)

        // Es una petición pesada: como mucho una cada 30 minutos,
        // salvo que el usuario pulse "Actualizar ahora".
        val pasado = System.currentTimeMillis() - state.obtenerUltimaConsultaOfertas()
        if (!forzar && pasado < 30 * 60 * 1000) return

        try {
            val ofertas = DealsApi.getDeals()

            state.guardarOfertas(ofertas)
            state.limpiarFallosDeFormato("ofertas")

            val nuevas = OfertasHistory(applicationContext)
                .buscarNuevas(ofertas, ajustes.descuentoMinimo)

            Log.d(
                "GameAlerts",
                "Ofertas: ${ofertas.size} encontradas, ${nuevas.size} nuevas"
            )

            if (!ajustes.avisarOfertas || nuevas.isEmpty()) return

            if (nuevas.size <= 3) {
                nuevas.forEach { oferta ->
                    Notificador.enviar(
                        context = applicationContext,
                        canal = Notificador.CANAL_OFERTAS,
                        id = "oferta-${oferta.id}".hashCode(),
                        titulo = "-${oferta.discount}% · ${oferta.name}",
                        texto = "Antes ${oferta.originalPrice}, ahora ${oferta.finalPrice} en ${nombreTienda(oferta.tienda)}.",
                        url = oferta.url
                    )
                }
            } else {
                // Muchas a la vez (típico de una rebaja grande): un solo aviso.
                val ejemplos = nuevas.take(3).joinToString(", ") { it.name }

                Notificador.enviar(
                    context = applicationContext,
                    canal = Notificador.CANAL_OFERTAS,
                    id = "ofertas-resumen".hashCode(),
                    titulo = "${nuevas.size} ofertas nuevas",
                    texto = "Con ${ajustes.descuentoMinimo}% o más: $ejemplos y más.",
                    url = null
                )
            }
        } catch (e: Exception) {
            registrarFallo("ofertas", "las ofertas", e)
        }
    }

    // ---------------------------------------------------------------
    // Fallos
    // ---------------------------------------------------------------

    /**
     * Anota el fallo de una tienda y devuelve el estado que se muestra en la app.
     * Si la respuesta ilegible se repite 3 veces seguidas, avisa una sola vez
     * (probablemente la tienda cambió su página y hace falta actualizar la app).
     */
    private fun registrarFallo(tienda: String, nombre: String, error: Exception): String {
        Log.e("GameAlerts", "Error consultando $nombre", error)

        return when (error) {
            is FormatoInesperadoException -> {
                val veces = MonitorState(applicationContext)
                    .registrarFalloDeFormato(tienda)

                if (veces == 3) {
                    Notificador.enviar(
                        context = applicationContext,
                        canal = Notificador.CANAL_SISTEMA,
                        id = "formato-$tienda".hashCode(),
                        titulo = "COGAT no puede leer $nombre",
                        texto = "Parece que $nombre cambió su página y la app ya no entiende " +
                            "lo que responde. Puede hacer falta actualizar COGAT.",
                        url = null
                    )
                }

                Estados.ERROR_FORMATO
            }

            is IOException -> Estados.ERROR_CONEXION

            else -> Estados.ERROR_INTERNO
        }
    }

    // ---------------------------------------------------------------
    // Recordatorio antes de que termine una promo de Epic
    // ---------------------------------------------------------------

    private fun enviarRecordatorios(ajustes: Ajustes) {
        if (!ajustes.recordarFin) return

        val prefs = applicationContext.getSharedPreferences(
            "recordatorios",
            Context.MODE_PRIVATE
        )

        val enviados = (prefs.getStringSet("claves", emptySet()) ?: emptySet())
            .toMutableSet()

        val reclamados = Reclamados(applicationContext)
        val ahora = System.currentTimeMillis()
        val ventana = ajustes.horasAntes * 60L * 60L * 1000L

        var cambio = false

        MonitorState(applicationContext).obtenerEpicGames()
            .filter { !it.upcoming && it.endDate.isNotBlank() }
            .forEach { game ->
                val fin = try {
                    Instant.parse(game.endDate).toEpochMilli()
                } catch (e: Exception) {
                    return@forEach
                }

                val restante = fin - ahora
                val clave = "${game.id}_${game.endDate}"

                if (
                    restante > 0 &&
                    restante <= ventana &&
                    clave !in enviados &&
                    !reclamados.esReclamado(Reclamados.claveEpic(game.id))
                ) {
                    Notificador.enviar(
                        context = applicationContext,
                        canal = Notificador.CANAL_RECORDATORIOS,
                        id = "fin-${game.id}".hashCode(),
                        titulo = "Termina pronto: ${game.name}",
                        texto = "Te queda ${tiempoRestante(restante)} para reclamarlo gratis en Epic Games.",
                        url = game.url
                    )

                    enviados.add(clave)
                    cambio = true
                }
            }

        if (cambio) {
            prefs.edit().putStringSet("claves", enviados).apply()
        }
    }

    private fun tiempoRestante(milis: Long): String {
        val minutos = milis / 60_000

        return when {
            minutos < 60 -> "$minutos min"
            else -> {
                val horas = minutos / 60
                if (horas == 1L) "1 hora" else "$horas horas"
            }
        }
    }
}
