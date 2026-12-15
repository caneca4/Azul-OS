package io.github.caneca4.azulos

import android.app.Activity
import android.os.Bundle
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Conta com precedência (× e ÷ antes de + e −), vírgula decimal, porcentagem (50% = 0,5) e
 * números negativos. Feita com BigDecimal: 0,1 + 0,2 dá 0,3 (e não 0,30000000000000004).
 */
object Conta {
    private val MC = MathContext(16, RoundingMode.HALF_EVEN)
    const val OPERADORES = "+−×÷"

    fun calcular(expr: String): BigDecimal {
        val p = Leitor(expr.trimEnd { it in OPERADORES || it == ',' })
        val v = p.soma()
        if (p.i != p.s.length) throw ArithmeticException("conta incompleta")
        return v
    }

    private class Leitor(val s: String) {
        var i = 0
        fun soma(): BigDecimal {
            var v = produto()
            while (i < s.length && (s[i] == '+' || s[i] == '−')) {
                val op = s[i++]; val b = produto()
                v = if (op == '+') v.add(b, MC) else v.subtract(b, MC)
            }
            return v
        }
        fun produto(): BigDecimal {
            var v = fator()
            while (i < s.length && (s[i] == '×' || s[i] == '÷')) {
                val op = s[i++]; val b = fator()
                v = if (op == '×') v.multiply(b, MC) else {
                    if (b.signum() == 0) throw ArithmeticException("divisão por zero")
                    v.divide(b, MC)
                }
            }
            return v
        }
        fun fator(): BigDecimal {
            if (i < s.length && s[i] == '−') { i++; return fator().negate() }
            val ini = i
            while (i < s.length && (s[i].isDigit() || s[i] == ',')) i++
            if (ini == i) throw ArithmeticException("número esperado")
            var v = BigDecimal(s.substring(ini, i).replace(',', '.').let { if (it.endsWith('.')) it + "0" else it })
            while (i < s.length && s[i] == '%') { i++; v = v.divide(BigDecimal(100), MC) }
            return v
        }
    }

    private val SIMBOLOS = DecimalFormatSymbols(Locale("pt", "BR"))

    /** Para mostrar: 1.234.567,89 (ou notação científica para números enormes/minúsculos). */
    fun mostrar(v: BigDecimal): String {
        val a = v.abs()
        if (a.signum() != 0 && (a >= BigDecimal("1e15") || a < BigDecimal("1e-9")))
            return DecimalFormat("0.#########E0", SIMBOLOS).format(v).replace("-", "−")
        return DecimalFormat("#,##0.##########", SIMBOLOS).format(v.setScale(10, RoundingMode.HALF_EVEN)).replace("-", "−")
    }

    /** Para continuar a conta a partir do resultado: sem separador de milhar. */
    fun cru(v: BigDecimal): String {
        val t = v.round(MathContext(15)).stripTrailingZeros().toPlainString().replace('.', ',')
        return if (t.startsWith("-")) "−" + t.substring(1) else t
    }
}

class CalculadoraActivity : Activity() {
    private val expr = StringBuilder()
    private var acabouDeCalcular = false
    private lateinit var visor: TextView
    private lateinit var previa: TextView

    private fun dp(v: Number) = Estilo.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Estilo.telaCheia(this)
        // fundo preto liso (sem o papel de parede)
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.BLACK))
        val raiz = FrameLayout(this).apply { setBackgroundColor(android.graphics.Color.BLACK) }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; fitsSystemWindows = true; setPadding(dp(12), dp(6), dp(12), dp(12))
        }
        raiz.addView(col, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        col.addView(Estilo.tituloApp(this, R.drawable.ic_calculadora, "Calculadora"))

        val painel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.END or Gravity.BOTTOM
            setPadding(dp(16), dp(10), dp(16), dp(12))
        }
        visor = TextView(this).apply {
            gravity = Gravity.END or Gravity.BOTTOM; maxLines = 2; Estilo.rotulo(this)
            setAutoSizeTextTypeUniformWithConfiguration(22, 54, 2, TypedValue.COMPLEX_UNIT_SP)
            contentDescription = "Visor"
        }
        previa = TextView(this).apply {
            gravity = Gravity.END; textSize = 20f; maxLines = 1; ellipsize = TextUtils.TruncateAt.START
            setTextColor(0xCCFFFFFF.toInt()); contentDescription = "Resultado"
        }
        painel.addView(visor, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        painel.addView(previa, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        col.addView(painel, LinearLayout.LayoutParams(MATCH_PARENT, 0, 0.32f).apply { topMargin = dp(8) })

        // vidro fosco nos números; cores lisas nas operações
        val numero = 0x40FFFFFF to 0x2EFFFFFF
        val funcao = 0x73FFFFFF to 0x59FFFFFF
        val operador = 0xFFFFA24C.toInt() to 0xFFFF6A00.toInt()
        val limpar = 0xFFFF6B6B.toInt() to 0xFFE8364A.toInt()
        val igual = 0xFF3D9BFF.toInt() to 0xFF0A5FE0.toInt()
        val linhas = listOf(
            listOf("C" to limpar, "⌫" to funcao, "%" to funcao, "÷" to operador),
            listOf("7" to numero, "8" to numero, "9" to numero, "×" to operador),
            listOf("4" to numero, "5" to numero, "6" to numero, "−" to operador),
            listOf("1" to numero, "2" to numero, "3" to numero, "+" to operador),
            listOf("±" to funcao, "0" to numero, "," to numero, "=" to igual),
        )
        val teclas = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        for (l in linhas) {
            val linha = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for ((t, cor) in l) {
                val b = Estilo.botaoLadrilho(this, t, cor.first, cor.second) { tecla(t) }.apply {
                    textSize = if (t[0].isDigit()) 28f else 26f
                    background = Estilo.ladrilhoToque(context, cor.first, cor.second, dp(40).toFloat())
                    if (t == "⌫") contentDescription = "Apagar"
                }
                linha.addView(b, LinearLayout.LayoutParams(0, MATCH_PARENT, 1f).apply { setMargins(dp(5), dp(5), dp(5), dp(5)) })
            }
            teclas.addView(linha, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        }
        col.addView(teclas, LinearLayout.LayoutParams(MATCH_PARENT, 0, 0.68f).apply { topMargin = dp(8) })
        setContentView(raiz)
        savedInstanceState?.getString("expr")?.let { expr.append(it) }
        atualizar()
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out); out.putString("expr", expr.toString())
    }

    private val ultimo get() = expr.lastOrNull()

    /** Início do último número da expressão. */
    private fun inicioDoNumero(): Int {
        var i = expr.length
        while (i > 0 && (expr[i - 1].isDigit() || expr[i - 1] == ',')) i--
        return i
    }

    private fun tecla(t: String) {
        val c = t[0]
        val u = ultimo
        val uOperador = u != null && u in Conta.OPERADORES
        when {
            t == "C" -> expr.clear()
            t == "⌫" -> if (acabouDeCalcular) expr.clear() else if (expr.isNotEmpty()) expr.deleteCharAt(expr.length - 1)
            t == "=" -> {
                if (expr.isEmpty()) return
                try {
                    val v = Conta.calcular(expr.toString())
                    expr.clear(); expr.append(Conta.cru(v))
                    acabouDeCalcular = true
                    visor.text = Conta.mostrar(v); previa.text = ""
                } catch (e: ArithmeticException) {
                    previa.text = if (e.message == "divisão por zero") "Não dá para dividir por zero" else "Conta incompleta"
                }
                return
            }
            c.isDigit() -> {
                if (acabouDeCalcular) expr.clear()
                val n = expr.substring(inicioDoNumero())
                if (n == "0") expr.deleteCharAt(expr.length - 1)
                if (ultimo != '%') expr.append(c)
            }
            c == ',' -> {
                if (acabouDeCalcular) expr.clear()
                val n = expr.substring(inicioDoNumero())
                if (',' !in n && ultimo != '%') expr.append(if (n.isEmpty()) "0," else ",")
            }
            c == '%' -> if (ultimo?.isDigit() == true || ultimo == '%') expr.append('%')
            c == '±' -> {
                val i = inicioDoNumero()
                if (i == expr.length && u != '%') { if (u == null || uOperador) expr.append('−') }
                else if (i > 0 && expr[i - 1] == '−' && (i == 1 || expr[i - 2] in Conta.OPERADORES)) expr.deleteCharAt(i - 1)
                else if (i < expr.length) expr.insert(i, '−')
            }
            c in Conta.OPERADORES -> {
                when {
                    expr.isEmpty() -> if (c == '−') expr.append(c)
                    u == '−' && expr.length >= 2 && expr[expr.length - 2] in Conta.OPERADORES -> { }
                    uOperador -> {
                        // "×−" e "÷−" permitem multiplicar/dividir por negativo; senão troca o operador
                        if (c == '−' && (u == '×' || u == '÷')) expr.append(c)
                        else if (expr.length > 1) expr.setCharAt(expr.length - 1, c)
                    }
                    u == ',' -> { expr.deleteCharAt(expr.length - 1); expr.append(c) }
                    else -> expr.append(c)
                }
            }
        }
        acabouDeCalcular = false
        atualizar()
    }

    private fun atualizar() {
        visor.text = if (expr.isEmpty()) "0" else expr
        previa.text = try {
            if (expr.any { it in "+×÷%" } || expr.lastIndexOf('−') > 0) "= " + Conta.mostrar(Conta.calcular(expr.toString())) else ""
        } catch (e: ArithmeticException) { "" }
        previa.visibility = View.VISIBLE
    }
}
