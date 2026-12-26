package io.github.itskefren.cogat

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Animatable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Pantalla de bienvenida: el logo se arma con una animación,
 * pulsa un resplandor y después se abre la app. Se puede saltar tocándola.
 */
class SplashActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private var yaAbierta = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Ui.prepararVentana(this)

        // Bloque del logo: resplandor + tarjeta + dibujo animado.
        val bloque = FrameLayout(this).apply {
            clipChildren = false
            clipToPadding = false
        }

        val resplandor = View(this).apply {
            background = GradientDrawable().apply {
                gradientType = GradientDrawable.RADIAL_GRADIENT
                gradientRadius = dp(150).toFloat()
                colors = intArrayOf(
                    Color.parseColor("#778B6CFF"),
                    Color.parseColor("#00000000")
                )
            }
            alpha = 0f
        }

        bloque.addView(
            resplandor,
            FrameLayout.LayoutParams(dp(300), dp(300), Gravity.CENTER)
        )

        val tarjeta = FrameLayout(this).apply {
            clipChildren = false
            background = GradientDrawable().apply {
                orientation = GradientDrawable.Orientation.TL_BR
                colors = intArrayOf(
                    Color.parseColor("#1B1533"),
                    Color.parseColor("#0C0A15")
                )
                cornerRadius = dp(46).toFloat()
                setStroke(dp(3), Color.parseColor(Ui.MORADO))
            }
        }

        val logo = ImageView(this).apply {
            setImageResource(R.drawable.avd_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        tarjeta.addView(
            logo,
            FrameLayout.LayoutParams(dp(230), dp(230), Gravity.CENTER)
        )

        bloque.addView(
            tarjeta,
            FrameLayout.LayoutParams(dp(190), dp(190), Gravity.CENTER)
        )

        val titulo = TextView(this).apply {
            text = "COGAT"
            setTextColor(Color.WHITE)
            textSize = 26f
            letterSpacing = 0.22f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            alpha = 0f
        }

        val subtitulo = TextView(this).apply {
            text = "Juegos gratis. Cero oportunidades perdidas."
            setTextColor(Color.parseColor("#AAA4BA"))
            textSize = 13f
            gravity = Gravity.CENTER
            alpha = 0f
        }

        val version = TextView(this).apply {
            text = getString(R.string.version)
            setTextColor(Color.parseColor(Ui.ACENTO))
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(10), dp(4), dp(10), dp(4))
            background = Ui.fondoRedondeado(Ui.CHIP, dp(10).toFloat())
            alpha = 0f
        }

        val columna = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            clipChildren = false
        }

        columna.addView(
            bloque,
            LinearLayout.LayoutParams(dp(300), dp(300))
        )

        columna.addView(
            titulo,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        )

        columna.addView(
            subtitulo,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        )

        columna.addView(
            version,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(18) }
        )

        val raiz = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor(Ui.FONDO))
            addView(
                columna,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
            )
            setOnClickListener { abrirPrincipal() }
        }

        setContentView(raiz)

        // ---- Animaciones ----

        // La tarjeta aparece girando un poco y con rebote.
        tarjeta.alpha = 0f
        tarjeta.scaleX = 0.6f
        tarjeta.scaleY = 0.6f
        tarjeta.rotation = -8f

        tarjeta.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .rotation(0f)
            .setDuration(550)
            .setInterpolator(OvershootInterpolator(1.4f))
            .start()

        // El resplandor pulsa dos veces.
        pulsar(resplandor, 250L)
        handler.postDelayed({ pulsar(resplandor, 0L) }, 1500L)

        // El logo se dibuja solo.
        handler.postDelayed({
            (logo.drawable as? Animatable)?.start()
        }, 300L)

        // Textos que suben suavemente.
        entrarTexto(titulo, 1000L, 30)
        entrarTexto(subtitulo, 1200L, 24)
        entrarTexto(version, 1400L, 18)

        handler.postDelayed({ abrirPrincipal() }, 2700L)
    }

    private fun pulsar(vista: View, retraso: Long) {
        vista.scaleX = 0.7f
        vista.scaleY = 0.7f
        vista.alpha = 0f

        vista.animate()
            .alpha(1f)
            .scaleX(1.05f)
            .scaleY(1.05f)
            .setStartDelay(retraso)
            .setDuration(550)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                vista.animate()
                    .alpha(0f)
                    .scaleX(1.3f)
                    .scaleY(1.3f)
                    .setStartDelay(0)
                    .setDuration(650)
                    .setInterpolator(AccelerateDecelerateInterpolator())
                    .start()
            }
            .start()
    }

    private fun entrarTexto(vista: View, retraso: Long, subidaDp: Int) {
        vista.translationY = dp(subidaDp).toFloat()

        vista.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(retraso)
            .setDuration(500)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    @Suppress("DEPRECATION")
    private fun abrirPrincipal() {
        if (yaAbierta) return
        yaAbierta = true

        handler.removeCallbacksAndMessages(null)

        startActivity(Intent(this, MainActivity::class.java))

        // Transición con fundido: la función cambió en Android 14.
        if (Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(
                OVERRIDE_TRANSITION_OPEN,
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
        } else {
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        finish()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun dp(valor: Int): Int = Ui.dp(this, valor)
}
