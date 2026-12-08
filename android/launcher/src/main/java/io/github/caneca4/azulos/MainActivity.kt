package io.github.caneca4.azulos

import android.app.Activity
import android.app.ActivityOptions
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Tela inicial do Azul OS Mobile: barra prateada com a logo à esquerda, grade de apps e dock de vidro. */
class MainActivity : Activity() {
    private lateinit var grade: GridLayout
    private lateinit var dock: LinearLayout
    private lateinit var aviso: TextView
    private lateinit var estado: TextView
    private var politicasAplicadas = false

    private fun dp(v: Number) = Estilo.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val raiz = FrameLayout(this)
        raiz.addView(ImageView(this).apply {
            setImageResource(R.drawable.papel_de_parede)
            scaleType = ImageView.ScaleType.CENTER_CROP
        }, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))

        val coluna = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; fitsSystemWindows = true }
        raiz.addView(coluna, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))

        coluna.addView(barraSuperior(), LinearLayout.LayoutParams(MATCH_PARENT, dp(44)))

        aviso = TextView(this).apply {
            setPadding(dp(14), dp(8), dp(14), dp(8))
            textSize = 13f
            setTextColor(0xFF2B2B2B.toInt())
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFFFFF6C8.toInt(), 0xFFFECE01.toInt())).apply {
                cornerRadius = dp(8).toFloat(); setStroke(dp(1), 0xFFB38E00.toInt())
            }
            visibility = View.GONE
        }
        coluna.addView(aviso, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            setMargins(dp(12), dp(10), dp(12), 0)
        })

        grade = GridLayout(this).apply { columnCount = 4; setPadding(dp(6), dp(16), dp(6), dp(8)) }
        coluna.addView(ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(grade, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))

        dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = Estilo.dockVidro(this@MainActivity)
            setPadding(dp(6), dp(8), dp(6), dp(10))
        }
        coluna.addView(dock, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            setMargins(dp(8), 0, dp(8), dp(10))
        })

        setContentView(raiz)
        InstaladorYgara.aoMudar = { montar() }
    }

    private fun barraSuperior(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = Estilo.barraPrata(this@MainActivity)
        setPadding(dp(10), 0, dp(12), 0)
        // logo do Azul OS: só aqui, no canto superior esquerdo
        addView(ImageView(context).apply {
            setImageResource(R.drawable.logo_azul)
            contentDescription = "Azul OS"
        }, LinearLayout.LayoutParams(dp(30), dp(30)))
        addView(TextView(context).apply {
            text = "Azul OS"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF2B3138.toInt())
            setShadowLayer(1f, 0f, 1f, Color.WHITE) // letra "gravada" no metal
            setPadding(dp(8), 0, 0, 0)
        })
        addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        estado = TextView(context).apply {
            textSize = 12f
            setTextColor(0xFF4A4F55.toInt())
            setShadowLayer(1f, 0f, 1f, Color.WHITE)
        }
        addView(estado)
    }

    override fun onResume() {
        super.onResume()
        if (!politicasAplicadas) { Politicas.aplicar(this); politicasAplicadas = true }
        else Politicas.esconderNavegadores(this)
        Politicas.entrarNoModoTravado(this)
        InstaladorYgara.iniciar(this)
        montar()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { /* a tela inicial não fecha */ }

    private fun montar() {
        estado.text = when {
            !Politicas.ehDono(this) -> ""
            Politicas.travado(this) -> "Modo travado"
            else -> "Modo administrador"
        }
        val s = InstaladorYgara.situacao
        aviso.text = s ?: ""
        aviso.visibility = if (s == null || Politicas.ygaraInstalado(this)) View.GONE else View.VISIBLE

        grade.removeAllViews()
        // Tamanhos pela tela: em telas baixas (ex.: 1080x1920 a 480 dpi = 360x640 dp) ícones menores
        val dm = resources.displayMetrics
        val compacta = dm.heightPixels / dm.density < 700
        val largura = dm.widthPixels - dp(12)
        val iconeGrade = dp(if (compacta) 50 else 58)
        val vaga = (dm.widthPixels - dp(16) - dp(12)) / Apps.dock.size
        val iconeDock = minOf(dp(44), vaga - dp(6))
        grade.setPadding(dp(6), dp(if (compacta) 8 else 16), dp(6), dp(8))
        for (app in Apps.grade) {
            if (!disponivel(app)) continue
            grade.addView(icone(app, iconeGrade, comRotulo = true), GridLayout.LayoutParams().apply {
                width = largura / 4; height = WRAP_CONTENT
                setMargins(0, dp(if (compacta) 4 else 6), 0, dp(if (compacta) 6 else 10))
            })
        }
        dock.removeAllViews()
        for (app in Apps.dock) {
            dock.addView(icone(app, iconeDock, comRotulo = false), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        }
    }

    private fun disponivel(app: Apps.App) =
        app.especial != Apps.Especial.NENHUM || app === Apps.ygara || Apps.pacote(this, app) != null

    private fun icone(app: Apps.App, tamanho: Int, comRotulo: Boolean): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(2), dp(4), dp(2), dp(4))
        background = Estilo.realceToque(this@MainActivity)
        isClickable = true
        contentDescription = app.rotulo
        addView(ImageView(context).apply { setImageResource(app.icone) }, LinearLayout.LayoutParams(tamanho, tamanho))
        if (comRotulo) addView(TextView(context).apply {
            text = app.rotulo
            textSize = 12f
            gravity = Gravity.CENTER
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            Estilo.rotulo(this)
            setPadding(0, dp(4), 0, 0)
        })
        if (app === Apps.ygara && !Politicas.ygaraInstalado(this@MainActivity)) alpha = 0.45f
        setOnClickListener { abrir(app) }
    }

    /** Diálogo no estilo Holo claro (2011), sem animação de abrir/fechar. */
    @Suppress("DEPRECATION")
    private fun dialogo() = AlertDialog.Builder(this, AlertDialog.THEME_HOLO_LIGHT)
    private fun AlertDialog.parado() { window?.setWindowAnimations(0) }

    private fun semAnimacao() = ActivityOptions.makeCustomAnimation(this, 0, 0).toBundle()

    private fun abrir(app: Apps.App) {
        when (app.especial) {
            Apps.Especial.CONFIGURACOES -> configuracoes()
            Apps.Especial.SOBRE -> sobre()
            Apps.Especial.NENHUM -> {
                if (app === Apps.ygara && !Politicas.ygaraInstalado(this)) {
                    Toast.makeText(this, InstaladorYgara.situacao ?: "O Ygara ainda está sendo instalado.", Toast.LENGTH_LONG).show()
                    InstaladorYgara.iniciar(this)
                    return
                }
                val i = app.intencao(this) ?: return
                try {
                    startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), semAnimacao())
                } catch (e: Exception) {
                    Toast.makeText(this, "${app.rotulo} não está disponível neste celular.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // ------------------------------------------------------------ Configurações (protegidas por senha)
    private fun configuracoes() {
        when {
            !Politicas.ehDono(this) -> startActivity(Intent(Settings.ACTION_SETTINGS), semAnimacao())
            Politicas.travado(this) -> pedirSenha { menuAdministrador() }
            else -> menuAdministrador()
        }
    }

    private fun campoSenha(dica: String) = EditText(this).apply {
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        hint = dica
        isSingleLine = true
    }

    private fun caixa(vararg vs: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(22), dp(8), dp(22), 0)
        vs.forEach { addView(it) }
    }

    private fun pedirSenha(depois: () -> Unit) {
        val campo = campoSenha("Senha de administrador")
        dialogo()
            .setIcon(R.drawable.ic_configuracoes)
            .setTitle("Configurações bloqueadas")
            .setMessage("O Azul OS está no modo travado. Para mexer nas configurações, digite a senha de administrador.")
            .setView(caixa(campo))
            .setPositiveButton("Entrar") { _, _ ->
                if (Senha.confere(this, campo.text.toString())) depois()
                else Toast.makeText(this, "Senha incorreta.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show().parado()
    }

    private fun menuAdministrador() {
        val travado = Politicas.travado(this)
        val opcoes = mutableListOf<Pair<String, () -> Unit>>()
        opcoes += (if (travado) "Abrir Configurações do Android (sai do modo travado)" else "Abrir Configurações do Android") to {
            Politicas.sairDoModoTravado(this)
            startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), semAnimacao())
        }
        if (travado) opcoes += "Sair do modo travado" to { Politicas.sairDoModoTravado(this); montar() }
        else opcoes += "Voltar ao modo travado" to {
            Politicas.definirTravado(this, true); Politicas.entrarNoModoTravado(this); montar()
        }
        opcoes += "Trocar a senha de administrador" to { trocarSenha() }
        opcoes += "Remover o Azul OS deste celular" to { confirmarRemocao() }
        dialogo()
            .setIcon(R.drawable.ic_configuracoes)
            .setTitle("Administrador")
            .setItems(opcoes.map { it.first }.toTypedArray()) { _, i -> opcoes[i].second() }
            .setNegativeButton("Fechar", null)
            .show().parado()
    }

    private fun trocarSenha() {
        val nova = campoSenha("Nova senha")
        val repete = campoSenha("Repita a nova senha")
        dialogo()
            .setTitle("Trocar a senha de administrador")
            .setView(caixa(nova, repete))
            .setPositiveButton("Trocar") { _, _ ->
                val s = nova.text.toString()
                when {
                    s.length < 4 -> Toast.makeText(this, "A senha precisa de pelo menos 4 caracteres.", Toast.LENGTH_LONG).show()
                    s != repete.text.toString() -> Toast.makeText(this, "As senhas não são iguais.", Toast.LENGTH_LONG).show()
                    else -> { Senha.trocar(this, s); Toast.makeText(this, "Senha trocada.", Toast.LENGTH_SHORT).show() }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show().parado()
    }

    private fun confirmarRemocao() {
        dialogo()
            .setTitle("Remover o Azul OS?")
            .setMessage("O celular sai do modo travado, os outros navegadores voltam e o Azul OS deixa de administrar o aparelho. " +
                "Depois disso, o Azul OS e o Ygara podem ser desinstalados normalmente.")
            .setPositiveButton("Remover") { _, _ ->
                Politicas.remover(this)
                Toast.makeText(this, "O Azul OS não administra mais este celular.", Toast.LENGTH_LONG).show()
                montar()
            }
            .setNegativeButton("Cancelar", null)
            .show().parado()
    }

    private fun sobre() {
        val msg = buildString {
            append("Azul OS Mobile ${BuildConfig.VERSION_NAME}\n\n")
            append("Navegador: Ygara\n")
            append(if (Politicas.ehDono(this@MainActivity)) "Celular administrado pelo Azul OS" else "Azul OS como tela inicial comum")
            if (Senha.ehPadrao(this@MainActivity) && Politicas.ehDono(this@MainActivity))
                append("\n\nA senha de administrador ainda é a padrão.")
        }
        dialogo()
            .setIcon(R.drawable.logo_azul)
            .setTitle("Sobre o Azul OS")
            .setMessage(msg)
            .setPositiveButton("OK", null)
            .show().parado()
    }
}
