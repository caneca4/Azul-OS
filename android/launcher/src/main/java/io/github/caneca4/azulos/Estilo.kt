package io.github.caneca4.azulos

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Visual moderno desenhado em código: superfícies lisas e bem arredondadas, vidro fosco translúcido
 * sobre o papel de parede, degradês suaves e o toque com "ripple" do Android.
 */
object Estilo {
    const val AZUL = 0xFF0A77FB.toInt()

    fun dp(ctx: Context, v: Number): Int = (v.toFloat() * ctx.resources.displayMetrics.density + 0.5f).toInt()

    private fun ripple(conteudo: Drawable?, mascara: Drawable?, cor: Int = 0x40FFFFFF) =
        RippleDrawable(ColorStateList.valueOf(cor), conteudo, mascara)

    private fun arredondado(cor: Int, raio: Float) = GradientDrawable().apply { setColor(cor); cornerRadius = raio }

    /** Fundo de ícone ao tocar: ripple claro em cantos arredondados. */
    fun realceToque(ctx: Context): Drawable =
        ripple(null, arredondado(Color.WHITE, dp(ctx, 18).toFloat()))

    /** Superfície em degradê diagonal liso (botões coloridos, aba escolhida). */
    fun ladrilho(ctx: Context, claro: Int, escuro: Int, raio: Float = dp(ctx, 20).toFloat()): Drawable =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(claro, escuro)).apply { cornerRadius = raio }

    /** O mesmo, com ripple ao tocar. */
    fun ladrilhoToque(ctx: Context, claro: Int, escuro: Int, raio: Float = dp(ctx, 20).toFloat()): Drawable =
        ripple(ladrilho(ctx, claro, escuro, raio), null)

    /** Botão arredondado com texto branco (calculadora, relógio, alarme). */
    fun botaoLadrilho(ctx: Context, texto: String, claro: Int, escuro: Int, acao: () -> Unit): TextView =
        TextView(ctx).apply {
            text = texto
            contentDescription = texto
            gravity = Gravity.CENTER
            textSize = 19f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            background = ladrilhoToque(ctx, claro, escuro)
            isClickable = true
            setOnClickListener { acao() }
        }

    /** Vidro fosco: branco translúcido liso sobre o papel de parede (dock, painéis, abas do relógio). */
    fun vidroEscuro(ctx: Context, raio: Float = dp(ctx, 24).toFloat()): Drawable =
        arredondado(0x33FFFFFF, raio)

    /** Barra de pesquisa em pílula, vidro fosco. */
    fun barraBusca(ctx: Context): Drawable = arredondado(0x40FFFFFF, dp(ctx, 26).toFloat())

    /** Painel branco quase opaco (roletas do temporizador, avisos). */
    fun painelClaro(ctx: Context): Drawable = arredondado(0xF2FFFFFF.toInt(), dp(ctx, 24).toFloat())

    /** Texto branco com sombra suave, legível sobre o papel de parede. */
    fun rotulo(tv: TextView) {
        tv.setTextColor(Color.WHITE)
        tv.setShadowLayer(8f, 0f, 1.5f, 0xB0000000.toInt())
    }

    /** Barras do sistema transparentes: o papel de parede aparece atrás delas. */
    @Suppress("DEPRECATION")
    fun telaCheia(act: Activity) {
        act.window.statusBarColor = Color.TRANSPARENT
        act.window.navigationBarColor = Color.TRANSPARENT
        act.window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
    }

    /** Título dos apps do Azul OS (ícone + nome em branco). */
    fun tituloApp(ctx: Context, icone: Int, nome: String): View = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(ctx, 48)
        addView(ImageView(ctx).apply { setImageResource(icone) }, LinearLayout.LayoutParams(dp(ctx, 30), dp(ctx, 30)))
        addView(TextView(ctx).apply {
            text = nome; textSize = 22f; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); rotulo(this)
            setPadding(dp(ctx, 12), 0, 0, 0)
        })
    }
}
