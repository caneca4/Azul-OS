package io.github.caneca4.azulos

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Atualização automática pelo GitHub Releases.
 *
 * A cada envio para a branch main o GitHub Actions publica na release "mobile" os APKs novos e o
 * arquivo atualizacao.json (número da versão + SHA-256 de cada APK). O celular confere esse arquivo
 * a cada 3 horas (JobScheduler, com internet) e toda vez que volta à tela inicial (no máximo a cada
 * 30 min). Havendo versão nova, baixa, confere SHA-256 e assinatura (tem de ser a mesma chave do
 * * launcher instalado) e instala sem perguntar: primeiro o próprio launcher, depois o Ygara.
 */
object Atualizador {
    private const val TAG = "AzulOS"
    private const val JOB = 2010
    private const val INTERVALO_TELA_INICIAL = 30 * 60 * 1000L
    private val rodando = AtomicBoolean(false)

    @Volatile var situacao: String? = null

    private fun prefs(ctx: Context) = Senha.prefs(ctx)

    /** Agenda a verificação periódica (sobrevive a reinícios). */
    fun agendar(ctx: Context) {
        val js = ctx.getSystemService(JobScheduler::class.java) ?: return
        if (js.getPendingJob(JOB) != null) return
        val info = JobInfo.Builder(JOB, ComponentName(ctx, AtualizacaoJob::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(3 * 60 * 60 * 1000L)
            .setPersisted(true)
            .build()
        try { js.schedule(info) } catch (e: Exception) { Log.w(TAG, "agendar atualização", e) }
    }

    /** Chamado ao voltar à tela inicial: é um bom momento para atualizar (ninguém está usando um app). */
    fun naTelaInicial(ctx: Context) {
        val ultima = prefs(ctx).getLong("ultima_verificacao", 0)
        if (System.currentTimeMillis() - ultima > INTERVALO_TELA_INICIAL) verificar(ctx)
    }

    fun verificar(ctx: Context, forcar: Boolean = false, fim: (() -> Unit)? = null) {
        val app = ctx.applicationContext
        if (!Politicas.ehDono(app)) { fim?.invoke(); return }
        if (!rodando.compareAndSet(false, true)) { fim?.invoke(); return }
        Thread {
            try {
                prefs(app).edit().putLong("ultima_verificacao", System.currentTimeMillis()).apply()
                atualizar(app)
            } catch (e: Exception) {
                Log.w(TAG, "verificação de atualização", e)
                situacao = "Não foi possível atualizar: ${e.message}"
                prefs(app).edit().putString("erro_atualizacao", situacao).apply()
            } finally {
                rodando.set(false)
                fim?.invoke()
            }
        }.start()
    }

    private fun atualizar(ctx: Context) {
        val base = BuildConfig.ENDERECO_RELEASE
        val j = JSONObject(Rede.texto(base + "atualizacao.json"))
        val nova = j.getLong("versionCode")
        Log.i(TAG, "atualização: publicada $nova, instalada ${BuildConfig.VERSION_CODE}")

        // 1) Primeiro o próprio launcher: é ele que traz as correções do atualizador. O processo reinicia e
        //    PacoteAtualizado chama verificar() de novo para seguir com o Ygara.
        if (nova > BuildConfig.VERSION_CODE) {
            val l = j.getJSONObject("launcher")
            situacao = "Atualizando o Azul OS…"
            baixarEInstalar(ctx, base + l.getString("arquivo"), l.getString("sha256"), ctx.packageName, "azul-os-novo.apk")
            return
        }
        // 2) Depois o Ygara (se já estiver instalado e houver versão nova para a arquitetura do celular)
        val yg = j.optJSONObject("ygara")
        val instaladaYgara = Rede.versaoInstalada(ctx, Apps.YGARA)
        val abi = yg?.optJSONObject(InstaladorYgara.abi())
        if (yg != null && abi != null && instaladaYgara in 0 until yg.getLong("versionCode")) {
            situacao = "Atualizando o Ygara…"
            baixarEInstalar(ctx, base + abi.getString("arquivo"), abi.getString("sha256"), Apps.YGARA, "ygara-novo.apk")
            return
        }
        situacao = null
        prefs(ctx).edit().remove("erro_atualizacao").apply()
    }

    private fun baixarEInstalar(ctx: Context, url: String, sha: String, pacote: String, nome: String) {
        val apk = Rede.baixar(url, File(ctx.cacheDir, nome))
        if (!Rede.sha256(apk).equals(sha, ignoreCase = true)) throw SecurityException("SHA-256 de $nome não confere")
        // Só aceita APK assinado com a mesma chave: protege contra um APK trocado e impede misturar
        // versões assinadas com chaves diferentes (ex.: chave temporária do GitHub Actions)
        Rede.confere(ctx, apk, pacote) ?: throw SecurityException("assinatura de $nome não é a do Azul OS")
        Rede.instalar(ctx, apk, pacote)
    }

    fun falhou(ctx: Context, msg: String) {
        Log.w(TAG, "atualização falhou: $msg")
        situacao = null
        prefs(ctx).edit().putString("erro_atualizacao", "A última atualização falhou: $msg").apply()
    }

    /** Último erro de atualização (para o administrador ver em "Procurar atualização agora"). */
    fun ultimoErro(ctx: Context): String? = prefs(ctx).getString("erro_atualizacao", null)
}

/** Verificação periódica. Com a tela ligada (alguém usando o celular) só confere quando voltar à tela inicial. */
class AtualizacaoJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        val pm = getSystemService(PowerManager::class.java)
        if (pm?.isInteractive == true) return false
        Atualizador.verificar(this, forcar = true) { jobFinished(params, false) }
        return true
    }

    override fun onStopJob(params: JobParameters) = false
}

/**
 * Depois de o launcher ser atualizado (ou o celular ligar, ou a hora mudar): reaplica as políticas,
 * reagenda alarmes e a verificação de atualização e volta para a tela inicial.
 */
class PacoteAtualizado : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Despertador.agendarTodos(context)
        when (intent.action) {
            Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_BOOT_COMPLETED -> {
                Politicas.aplicar(context)
                Atualizador.agendar(context)
                // launcher novo: segue com o Ygara, se também tiver versão nova
                if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) Atualizador.verificar(context, forcar = true)
                if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED && Politicas.ehDono(context)) {
                    try {
                        context.startActivity(Intent(context, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (e: Exception) { Log.w("AzulOS", "voltar à tela inicial", e) }
                }
            }
        }
    }
}
