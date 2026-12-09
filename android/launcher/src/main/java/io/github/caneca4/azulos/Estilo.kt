package io.github.caneca4.azulos

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.graphics.Typeface
import android.view.Gravity
import android.widget.TextView

/** Visual desenhado em código: ladrilhos coloridos com brilho de vidro, vidro translúcido, prata
 *  nos diálogos e azul #0A77FB. Sem animações (só troca de estado ao tocar). */
object Estilo {
    const val AZUL = 0xFF0A77FB.toInt()
    const val AMARELO = 0xFFFECE01.toInt()

    fun dp(ctx: Context, v: Number): Int = (v.toFloat() * ctx.resources.displayMetrics.density + 0.5f).toInt()

    private fun grad(vararg cores: Int, raio: Float = 0f) =
        GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, cores).apply { cornerRadius = raio }

    /** Barra prateada (barra superior do launcher e das janelas). */
    fun barraPrata(ctx: Context): Drawable {
        val fundo = grad(0xFFF6F6F6.toInt(), 0xFFE2E2E2.toInt(), 0xFFCBCBCB.toInt())
        val borda = GradientDrawable().apply { setColor(0xFF8E8E8E.toInt()) }
        val brilho = GradientDrawable().apply { setColor(0xFFFFFFFF.toInt()) }
        return LayerDrawable(arrayOf(borda, fundo, brilho)).apply {
            setLayerInset(1, 0, 0, 0, dp(ctx, 1))                 // linha escura embaixo
            setLayerInset(2, 0, 0, 0, 0); setLayerHeight(2, dp(ctx, 1)) // filete claro em cima
        }
    }

    /** Prateleira de vidro do dock (translúcida, com reflexo e borda clara). */
    fun dockVidro(ctx: Context): Drawable {
        val r = dp(ctx, 14).toFloat()
        val corpo = grad(0x88FFFFFF.toInt(), 0x55DDE8F5.toInt(), 0x66A9BCD6.toInt(), raio = r).apply {
            setStroke(dp(ctx, 1), 0xCCFFFFFF.toInt())
        }
        val reflexo = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(0x66FFFFFF, 0x10FFFFFF)).apply {
            cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
        }
        val sombra = GradientDrawable().apply { cornerRadius = r; setColor(0x33000000) }
        return LayerDrawable(arrayOf(sombra, corpo, reflexo)).apply {
            setLayerInset(0, 0, dp(ctx, 2), 0, 0)
            setLayerInset(1, 0, 0, 0, dp(ctx, 2))
            setLayerInset(2, dp(ctx, 1), dp(ctx, 1), dp(ctx, 1), dp(ctx, 30))
        }
    }

    /** Fundo de ícone ao tocar: realce de vidro azul (sem animação, só troca de estado). */
    fun realceToque(ctx: Context): Drawable {
        val toque = grad(0x663D9BFF, 0x330A77FB, raio = dp(ctx, 10).toFloat()).apply {
            setStroke(dp(ctx, 1), 0x99FFFFFF.toInt())
        }
        return StateListDrawable().apply {
            setExitFadeDuration(0); setEnterFadeDuration(0)
            addState(intArrayOf(android.R.attr.state_pressed), toque)
            addState(intArrayOf(android.R.attr.state_focused), toque)
            addState(intArrayOf(), GradientDrawable().apply { setColor(Color.TRANSPARENT) })
        }
    }

    /** Botão prateado de vidro (diálogos). */
    fun botaoPrata(ctx: Context): Drawable {
        val r = dp(ctx, 6).toFloat()
        val normal = grad(0xFFFFFFFF.toInt(), 0xFFE6E6E6.toInt(), 0xFFC9C9C9.toInt(), raio = r).apply {
            setStroke(dp(ctx, 1), 0xFF8A8A8A.toInt())
        }
        val apertado = grad(0xFFBFD9FF.toInt(), 0xFF6FB0FF.toInt(), 0xFF0A77FB.toInt(), raio = r).apply {
            setStroke(dp(ctx, 1), 0xFF04449A.toInt())
        }
        return StateListDrawable().apply {
            setExitFadeDuration(0); setEnterFadeDuration(0)
            addState(intArrayOf(android.R.attr.state_pressed), apertado)
            addState(intArrayOf(), normal)
        }
    }

    /** Rótulo branco com sombra, legível sobre o papel de parede. */
    fun rotulo(tv: TextView) {
        tv.setTextColor(Color.WHITE)
        tv.setShadowLayer(3f, 0f, 1.5f, 0xE0000000.toInt())
    }

    /** Ladrilho brilhante (degradê vivo + reflexo de vidro na metade de cima). */
    fun ladrilho(ctx: Context, claro: Int, escuro: Int, raio: Float = dp(ctx, 16).toFloat()): Drawable {
        val corpo = grad(claro, escuro, raio = raio).apply { setStroke(dp(ctx, 1), escurecer(escuro)) }
        val reflexo = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0x88FFFFFF.toInt(), 0x14FFFFFF))
            .apply { cornerRadii = floatArrayOf(raio, raio, raio, raio, 0f, 0f, 0f, 0f) }
        return LayerDrawable(arrayOf(corpo, reflexo)).apply {
            setLayerInset(1, dp(ctx, 1), dp(ctx, 1), dp(ctx, 1), 0)
            setLayerGravity(1, Gravity.TOP or Gravity.FILL_HORIZONTAL)
            setLayerHeight(1, dp(ctx, 22))
        }
    }

    private fun escurecer(c: Int): Int {
        val f = 0.72f
        return Color.argb(255, (Color.red(c) * f).toInt(), (Color.green(c) * f).toInt(), (Color.blue(c) * f).toInt())
    }

    /** Ladrilho que muda ao tocar (cores mais escuras), sem animação. */
    fun ladrilhoToque(ctx: Context, claro: Int, escuro: Int, raio: Float = dp(ctx, 16).toFloat()): Drawable =
        StateListDrawable().apply {
            setExitFadeDuration(0); setEnterFadeDuration(0)
            addState(intArrayOf(android.R.attr.state_pressed), ladrilho(ctx, escurecer(claro), escurecer(escuro), raio))
            addState(intArrayOf(), ladrilho(ctx, claro, escuro, raio))
        }

    /** Botão grande em ladrilho com texto branco (calculadora, relógio, alarme). */
    fun botaoLadrilho(ctx: Context, texto: String, claro: Int, escuro: Int, acao: () -> Unit): TextView =
        TextView(ctx).apply {
            text = texto
            contentDescription = texto
            gravity = Gravity.CENTER
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setShadowLayer(2f, 0f, 1.5f, 0x80000000.toInt())
            background = ladrilhoToque(ctx, claro, escuro)
            isClickable = true
            setOnClickListener { acao() }
        }

    /** Vidro escuro translúcido (dock, painéis do relógio e da calculadora). */
    fun vidroEscuro(ctx: Context, raio: Float = dp(ctx, 18).toFloat()): Drawable {
        val corpo = grad(0x55FFFFFF, 0x30000000, 0x55000000, raio = raio).apply { setStroke(dp(ctx, 1), 0x66FFFFFF) }
        val reflexo = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0x40FFFFFF, 0x00FFFFFF))
            .apply { cornerRadii = floatArrayOf(raio, raio, raio, raio, 0f, 0f, 0f, 0f) }
        return LayerDrawable(arrayOf(corpo, reflexo)).apply {
            setLayerInset(1, dp(ctx, 1), dp(ctx, 1), dp(ctx, 1), 0)
            setLayerGravity(1, Gravity.TOP or Gravity.FILL_HORIZONTAL)
            setLayerHeight(1, dp(ctx, 16))
        }
    }

    /** Barra de pesquisa branca, arredondada, com brilho. */
    fun barraBusca(ctx: Context): Drawable {
        val r = dp(ctx, 22).toFloat()
        return grad(0xF2FFFFFF.toInt(), 0xE6E9EEF5.toInt(), raio = r).apply { setStroke(dp(ctx, 1), 0xAAFFFFFF.toInt()) }
    }

    /** Barras do sistema transparentes: o papel de parede aparece atrás da barra de status. */
    @Suppress("DEPRECATION")
    fun telaCheia(act: android.app.Activity) {
        act.window.statusBarColor = Color.TRANSPARENT
        act.window.navigationBarColor = 0x66000000
        act.window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
    }

    /** Título dos apps do Azul OS (ícone + nome em branco). */
    fun tituloApp(ctx: Context, icone: Int, nome: String): android.view.View = android.widget.LinearLayout(ctx).apply {
        orientation = android.widget.LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(ctx, 44)
        addView(android.widget.ImageView(ctx).apply { setImageResource(icone) },
            android.widget.LinearLayout.LayoutParams(dp(ctx, 32), dp(ctx, 32)))
        addView(TextView(ctx).apply {
            text = nome; textSize = 20f; typeface = Typeface.DEFAULT_BOLD; rotulo(this)
            setPadding(dp(ctx, 10), 0, 0, 0)
        })
    }
}
