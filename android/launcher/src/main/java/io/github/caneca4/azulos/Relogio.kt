package io.github.caneca4.azulos

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Cronômetro: guardado fora da tela, continua contando se o Relógio for fechado. */
object Cronometro {
    var rodando = false
    var inicio = 0L
    var acumulado = 0L
    val voltas = mutableListOf<Long>()
    fun agora() = acumulado + if (rodando) SystemClock.elapsedRealtime() - inicio else 0L

    fun texto(ms: Long): String {
        val cs = (ms / 10) % 100; val s = (ms / 1000) % 60; val m = (ms / 60000) % 60; val h = ms / 3600000
        return if (h > 0) "%d:%02d:%02d,%02d".format(h, m, s, cs) else "%02d:%02d,%02d".format(m, s, cs)
    }
}

/** Relógio de ponteiros desenhado em código (mostrador branco, aro violeta, ponteiro de segundos vermelho). */
class RelogioAnalogico(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val numeros = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF2B1A78.toInt(); textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
    }

    override fun onDraw(c: Canvas) {
        val cx = width / 2f; val cy = height / 2f
        val r = min(cx, cy) - 6f
        // aro
        p.style = Paint.Style.FILL
        p.shader = RadialGradient(cx - r * .3f, cy - r * .3f, r * 1.4f, 0xFFC9B8FF.toInt(), 0xFF3F23A8.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, p)
        // mostrador
        p.shader = RadialGradient(cx, cy - r * .3f, r, Color.WHITE, 0xFFE3E8EE.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r * .88f, p)
        p.shader = null
        // marcas
        p.color = 0xFF3A3F55.toInt()
        for (i in 0 until 60) {
            val a = Math.toRadians(i * 6.0)
            val grossa = i % 5 == 0
            p.strokeWidth = if (grossa) r * .03f else r * .012f
            val r1 = r * .84f; val r2 = if (grossa) r * .74f else r * .79f
            c.drawLine(cx + (r1 * sin(a)).toFloat(), cy - (r1 * cos(a)).toFloat(),
                cx + (r2 * sin(a)).toFloat(), cy - (r2 * cos(a)).toFloat(), p)
        }
        numeros.textSize = r * .15f
        for (h in 1..12) {
            val a = Math.toRadians(h * 30.0)
            c.drawText("$h", cx + (r * .6f * sin(a)).toFloat(), cy - (r * .6f * cos(a)).toFloat() + numeros.textSize * .36f, numeros)
        }
        // ponteiros
        val agora = Calendar.getInstance()
        val s = agora.get(Calendar.SECOND); val m = agora.get(Calendar.MINUTE) + s / 60f
        val h = agora.get(Calendar.HOUR) + m / 60f
        p.strokeCap = Paint.Cap.ROUND
        fun ponteiro(graus: Float, comp: Float, larg: Float, cor: Int) {
            val a = Math.toRadians(graus.toDouble())
            p.color = cor; p.strokeWidth = larg
            c.drawLine(cx - (comp * .15f * sin(a)).toFloat(), cy + (comp * .15f * cos(a)).toFloat(),
                cx + (comp * sin(a)).toFloat(), cy - (comp * cos(a)).toFloat(), p)
        }
        ponteiro(h * 30f, r * .45f, r * .06f, 0xFF1E1650.toInt())
        ponteiro(m * 6f, r * .68f, r * .04f, 0xFF1E1650.toInt())
        ponteiro(s * 6f, r * .74f, r * .015f, 0xFFE0243F.toInt())
        p.color = 0xFFE0243F.toInt(); c.drawCircle(cx, cy, r * .045f, p)
        // reflexo de vidro
        p.color = 0x30FFFFFF; c.drawOval(cx - r * .7f, cy - r * .85f, cx + r * .7f, cy - r * .05f, p)
        postInvalidateDelayed(1000L - System.currentTimeMillis() % 1000L)
    }
}

class RelogioActivity : Activity() {
    private val abas = listOf("Relógio", "Alarme", "Cronômetro", "Temporizador")
    private var aba = 0
    private lateinit var conteudo: FrameLayout
    private lateinit var faixa: LinearLayout
    private val h = Handler(Looper.getMainLooper())
    private var tique: (() -> Unit)? = null

    private fun dp(v: Number) = Estilo.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Estilo.telaCheia(this)
        val raiz = FrameLayout(this)
        raiz.addView(ImageView(this).apply {
            setImageResource(R.drawable.papel_de_parede); scaleType = ImageView.ScaleType.CENTER_CROP
        }, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; fitsSystemWindows = true; setPadding(dp(12), dp(6), dp(12), dp(12))
        }
        raiz.addView(col, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        col.addView(Estilo.tituloApp(this, R.drawable.ic_relogio, "Relógio"))
        faixa = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; background = Estilo.vidroEscuro(this@RelogioActivity, dp(14).toFloat())
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        col.addView(faixa, LinearLayout.LayoutParams(MATCH_PARENT, dp(48)).apply { topMargin = dp(8) })
        conteudo = FrameLayout(this)
        col.addView(conteudo, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f).apply { topMargin = dp(12) })
        setContentView(raiz)
        aba = savedInstanceState?.getInt("aba") ?: intent.getIntExtra("aba", 0)
        mostrar(aba)
    }

    override fun onSaveInstanceState(out: Bundle) { super.onSaveInstanceState(out); out.putInt("aba", aba) }

    override fun onResume() { super.onResume(); tiquetaque() }
    override fun onPause() { super.onPause(); h.removeCallbacksAndMessages(null) }

    private fun tiquetaque() {
        h.removeCallbacksAndMessages(null)
        val r = object : Runnable {
            override fun run() { tique?.invoke(); h.postDelayed(this, if (aba == 2 && Cronometro.rodando) 47 else 250) }
        }
        h.post(r)
    }

    private fun mostrar(n: Int) {
        aba = n
        faixa.removeAllViews()
        abas.forEachIndexed { i, nome ->
            faixa.addView(TextView(this).apply {
                text = nome; contentDescription = nome; gravity = Gravity.CENTER; textSize = 13f
                typeface = Typeface.DEFAULT_BOLD; isClickable = true; Estilo.rotulo(this)
                if (i == n) background = Estilo.ladrilho(this@RelogioActivity, 0xFF66C2FF.toInt(), 0xFF0A4FC8.toInt(), dp(11).toFloat())
                setOnClickListener { mostrar(i) }
            }, LinearLayout.LayoutParams(0, MATCH_PARENT, 1f))
        }
        conteudo.removeAllViews()
        tique = null
        conteudo.addView(when (n) { 1 -> alarmes(); 2 -> cronometro(); 3 -> temporizador(); else -> relogio() })
        tiquetaque()
    }

    private fun coluna() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }

    private fun grande(tam: Float) = TextView(this).apply {
        textSize = tam; gravity = Gravity.CENTER; typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL); Estilo.rotulo(this)
    }

    // ------------------------------------------------------------ Relógio
    private fun relogio(): View = coluna().apply {
        val lado = min(resources.displayMetrics.widthPixels - dp(64), dp(300))
        // Ponteiros e segundos mudam o tempo todo: ficam fora da árvore de acessibilidade, senão leitores
        // de tela (e o uiautomator do teste) nunca veem a tela "parada"
        addView(RelogioAnalogico(context).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO; contentDescription = "Relógio de ponteiros"
        }, LinearLayout.LayoutParams(lado, lado).apply { topMargin = dp(12) })
        addView(TextClock(context).apply {
            format24Hour = "HH:mm"; format12Hour = "HH:mm"; textSize = 52f; gravity = Gravity.CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL); Estilo.rotulo(this)
        }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = dp(16) })
        addView(TextClock(context).apply {
            format24Hour = "EEEE, d 'de' MMMM 'de' yyyy"; format12Hour = format24Hour; textSize = 16f; Estilo.rotulo(this)
            gravity = Gravity.CENTER
        })
    }

    // ------------------------------------------------------------ Alarmes
    private fun alarmes(): View {
        val col = coluna()
        val lista = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun montar() {
            lista.removeAllViews()
            val l = Despertador.lista(this)
            if (l.isEmpty()) lista.addView(TextView(this).apply {
                text = "Nenhum alarme.\nToque em “Novo alarme” para criar um."; gravity = Gravity.CENTER; textSize = 16f
                Estilo.rotulo(this); setPadding(0, dp(40), 0, dp(40))
            })
            for (a in l) {
                val linha = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    background = Estilo.vidroEscuro(this@RelogioActivity, dp(14).toFloat())
                    setPadding(dp(16), dp(8), dp(10), dp(8))
                    if (!a.ativo) alpha = 0.6f
                }
                val textos = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                textos.addView(grande(40f).apply { text = a.texto; gravity = Gravity.START })
                textos.addView(TextView(this).apply {
                    text = if (a.diario) "Todo dia (toque para mudar)" else "Uma vez (toque para mudar)"
                    textSize = 13f; Estilo.rotulo(this)
                    setOnClickListener { val n = Despertador.lista(context); n.first { it.id == a.id }.diario = !a.diario
                        Despertador.salvar(context, n); montar() }
                })
                linha.addView(textos, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
                linha.addView(Switch(this).apply {
                    isChecked = a.ativo; contentDescription = "Ligar alarme ${a.texto}"
                    setOnCheckedChangeListener { _, v ->
                        val n = Despertador.lista(context); n.first { it.id == a.id }.ativo = v
                        Despertador.salvar(context, n); montar()
                    }
                })
                linha.addView(TextView(this).apply {
                    text = "✕"; textSize = 22f; contentDescription = "Excluir alarme ${a.texto}"; Estilo.rotulo(this)
                    setPadding(dp(14), dp(6), dp(6), dp(6))
                    setOnClickListener { Despertador.remover(context, a.id); montar() }
                })
                lista.addView(linha, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = dp(10) })
            }
        }
        montar()
        col.addView(ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(lista) },
            LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        col.addView(Estilo.botaoLadrilho(this, "＋ Novo alarme", 0xFF8BEA6F.toInt(), 0xFF1E9A2C.toInt()) { novoAlarme { montar() } }
            .apply { contentDescription = "Novo alarme" },
            LinearLayout.LayoutParams(MATCH_PARENT, dp(56)).apply { topMargin = dp(8) })
        return col
    }

    private fun pedirNotificacoes() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    @Suppress("DEPRECATION")
    private fun novoAlarme(depois: () -> Unit) {
        pedirNotificacoes()
        val daquiAUmMinuto = Calendar.getInstance().apply { add(Calendar.MINUTE, 1) }
        // Roletas de hora e minuto (iguais às do temporizador): cabem em qualquer tela, do 8.1 ao 14
        fun roleta(max: Int, inicial: Int, nome: String) = NumberPicker(this).apply {
            minValue = 0; maxValue = max; value = inicial; setFormatter { "%02d".format(it) }
            descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS; contentDescription = nome
        }
        val hora = roleta(23, daquiAUmMinuto.get(Calendar.HOUR_OF_DAY), "hora")
        val minuto = roleta(59, daquiAUmMinuto.get(Calendar.MINUTE), "minuto")
        val roletas = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            addView(hora)
            addView(TextView(context).apply { text = ":"; textSize = 32f; setPadding(dp(12), 0, dp(12), 0) })
            addView(minuto)
        }
        val diario = CheckBox(this).apply { text = "Repetir todo dia" }
        val caixa = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(16), dp(8), dp(16), 0)
            addView(roletas); addView(diario)
        }
        AlertDialog.Builder(this, AlertDialog.THEME_HOLO_LIGHT)
            .setIcon(R.drawable.ic_relogio)
            .setTitle("Novo alarme")
            .setView(caixa)
            .setPositiveButton("Salvar") { _, _ ->
                val l = Despertador.lista(this)
                val a = Despertador.Alarme(Despertador.novoId(this), hora.value, minuto.value, true, diario.isChecked)
                l.add(a); Despertador.salvar(this, l)
                val falta = (a.proximo() - System.currentTimeMillis() + 59_999) / 60_000
                Toast.makeText(this, "Alarme para daqui a ${if (falta >= 60) "${falta / 60} h ${falta % 60} min" else "$falta min"}.",
                    Toast.LENGTH_SHORT).show()
                if (Build.VERSION.SDK_INT >= 31 && !getSystemService(AlarmManager::class.java).canScheduleExactAlarms())
                    Toast.makeText(this, "Atenção: o Android pode atrasar o alarme alguns minutos.", Toast.LENGTH_LONG).show()
                depois()
            }
            .setNegativeButton("Cancelar", null)
            .show().window?.setWindowAnimations(0)
    }

    // ------------------------------------------------------------ Cronômetro
    private fun cronometro(): View = coluna().apply {
        val visor = grande(60f).apply {
            text = Cronometro.texto(Cronometro.agora()); importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        addView(visor, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(30); bottomMargin = dp(24) })
        val botoes = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val voltas = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        lateinit var principal: TextView
        lateinit var secundario: TextView
        fun redesenhar() {
            val r = Cronometro.rodando
            principal.text = if (r) "Parar" else if (Cronometro.acumulado > 0) "Continuar" else "Iniciar"
            principal.contentDescription = principal.text
            principal.background = if (r) Estilo.ladrilhoToque(context, 0xFFFF8A72.toInt(), 0xFFD11F3C.toInt())
                else Estilo.ladrilhoToque(context, 0xFF8BEA6F.toInt(), 0xFF1E9A2C.toInt())
            secundario.text = if (r) "Volta" else "Zerar"
            secundario.contentDescription = secundario.text
            voltas.removeAllViews()
            Cronometro.voltas.withIndex().reversed().forEach { (i, t) ->
                voltas.addView(TextView(context).apply {
                    text = "Volta ${i + 1}      ${Cronometro.texto(t)}"; textSize = 18f; gravity = Gravity.CENTER
                    Estilo.rotulo(this); setPadding(0, dp(4), 0, dp(4))
                })
            }
        }
        principal = Estilo.botaoLadrilho(context, "", 0, 0) {
            if (Cronometro.rodando) { Cronometro.acumulado = Cronometro.agora(); Cronometro.rodando = false }
            else { Cronometro.inicio = SystemClock.elapsedRealtime(); Cronometro.rodando = true }
            redesenhar(); tiquetaque()
        }
        secundario = Estilo.botaoLadrilho(context, "", 0xFFA88BFF.toInt(), 0xFF3F23A8.toInt()) {
            if (Cronometro.rodando) Cronometro.voltas.add(Cronometro.agora())
            else { Cronometro.acumulado = 0; Cronometro.voltas.clear(); visor.text = Cronometro.texto(0) }
            redesenhar()
        }
        botoes.addView(secundario, LinearLayout.LayoutParams(0, dp(60), 1f).apply { marginEnd = dp(8) })
        botoes.addView(principal, LinearLayout.LayoutParams(0, dp(60), 1f).apply { marginStart = dp(8) })
        addView(botoes, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        addView(ScrollView(context).apply { isVerticalScrollBarEnabled = false; addView(voltas) },
            LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f).apply { topMargin = dp(16) })
        redesenhar()
        // só reescreve quando muda (parado, a tela fica quieta)
        tique = { val t = Cronometro.texto(Cronometro.agora()); if (visor.text.toString() != t) visor.text = t }
    }

    // ------------------------------------------------------------ Temporizador
    private fun temporizador(): View = coluna().apply {
        val fim = Despertador.fimTemporizador(context)
        if (fim > System.currentTimeMillis()) {
            val visor = grande(64f).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
            addView(visor, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(40); bottomMargin = dp(30) })
            addView(Estilo.botaoLadrilho(context, "Cancelar", 0xFFFF8A72.toInt(), 0xFFD11F3C.toInt()) {
                Despertador.cancelarTemporizador(context); mostrar(3)
            }, LinearLayout.LayoutParams(MATCH_PARENT, dp(60)))
            tique = {
                val falta = Despertador.fimTemporizador(this@RelogioActivity) - System.currentTimeMillis()
                if (falta <= 0) mostrar(3) else {
                    val s = (falta + 999) / 1000
                    visor.text = "%02d:%02d:%02d".format(s / 3600, (s / 60) % 60, s % 60)
                }
            }
            return@apply
        }
        val painel = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = Estilo.barraBusca(context); setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        fun seletor(max: Int, inicial: Int, nome: String): NumberPicker {
            val np = NumberPicker(context).apply {
                minValue = 0; maxValue = max; value = inicial; setFormatter { "%02d".format(it) }
                descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS; contentDescription = nome
            }
            painel.addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                addView(np)
                addView(TextView(context).apply { text = nome; textSize = 13f; setTextColor(0xFF2B3138.toInt()) })
            }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            return np
        }
        val horas = seletor(23, 0, "horas")
        val minutos = seletor(59, 5, "minutos")
        val segundos = seletor(59, 0, "segundos")
        addView(painel, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(16); bottomMargin = dp(24) })
        addView(Estilo.botaoLadrilho(context, "Iniciar", 0xFF8BEA6F.toInt(), 0xFF1E9A2C.toInt()) {
            val ms = ((horas.value * 60L + minutos.value) * 60 + segundos.value) * 1000
            if (ms == 0L) return@botaoLadrilho
            pedirNotificacoes()
            Despertador.iniciarTemporizador(context, ms); mostrar(3)
        }, LinearLayout.LayoutParams(MATCH_PARENT, dp(60)))
    }
}
