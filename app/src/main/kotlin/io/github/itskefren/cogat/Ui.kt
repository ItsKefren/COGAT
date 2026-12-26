package io.github.itskefren.cogat

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

object Ui {

    const val FONDO = "#100D1B"
    const val SUPERFICIE = "#1D192B"
    const val CHIP = "#352C55"
    const val MORADO = "#8B6CFF"
    const val ACENTO = "#B9A5FF"

    fun dp(context: Context, valor: Int): Int =
        (valor * context.resources.displayMetrics.density).toInt()

    fun fondoRedondeado(color: String, radio: Float): GradientDrawable =
        GradientDrawable().apply {
            setColor(Color.parseColor(color))
            cornerRadius = radio
        }

    /** Dibuja bajo las barras del sistema y deja márgenes para no tapar nada. */
    fun prepararVentana(activity: Activity) {
        WindowCompat.setDecorFitsSystemWindows(activity.window, false)

        val oscuro = Ajustes(activity).modoOscuro
        activity.window.decorView.setBackgroundColor(Color.parseColor(if (oscuro) FONDO else "#F4F2FA"))

        WindowInsetsControllerCompat(
            activity.window,
            activity.window.decorView
        ).apply {
            isAppearanceLightStatusBars = !oscuro
            isAppearanceLightNavigationBars = !oscuro
        }
    }

    fun ajustarEspacioDelSistema(activity: Activity) {
        val contenido = activity.findViewById<View>(android.R.id.content)

        val izquierda = contenido.paddingLeft
        val superior = contenido.paddingTop
        val derecha = contenido.paddingRight
        val inferior = contenido.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(contenido) { view, insets ->
            val barras = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            view.setPadding(
                izquierda + barras.left,
                superior + barras.top,
                derecha + barras.right,
                inferior + barras.bottom
            )

            insets
        }

        ViewCompat.requestApplyInsets(contenido)
    }
}
