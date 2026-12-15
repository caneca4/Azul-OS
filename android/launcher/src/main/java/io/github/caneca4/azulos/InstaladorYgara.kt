package io.github.caneca4.azulos

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Depois de virar Device Owner, o launcher baixa o Ygara do GitHub Releases e o instala sozinho
 * (Device Owner instala sem perguntar). Só instala se o APK tiver a mesma assinatura do launcher.
 */
object InstaladorYgara {
    private const val TAG = "AzulOS"
    private val rodando = AtomicBoolean(false)

    /** Texto de situação mostrado na tela inicial (null = nada a mostrar). */
    @Volatile var situacao: String? = null
    var aoMudar: (() -> Unit)? = null

    private fun avisar(s: String?) {
        situacao = s
        Handler(Looper.getMainLooper()).post { aoMudar?.invoke() }
    }

    /** APKs do Ygara publicados na release, um por arquitetura. */
    private val ABIS = listOf("arm64-v8a", "armeabi-v7a", "x86_64")

    /** Primeira arquitetura do celular (em ordem de preferência dele) que tem APK do Ygara.
     *  Ex.: A32 (64 bits) -> arm64-v8a; Android 32 bits em ARM -> armeabi-v7a; emulador -> x86_64. */
    fun abi(): String = Build.SUPPORTED_ABIS.firstOrNull { it in ABIS } ?: "armeabi-v7a"

    fun iniciar(ctx: Context) {
        val app = ctx.applicationContext
        if (!Politicas.ehDono(app) || Politicas.ygaraInstalado(app)) return
        if (!rodando.compareAndSet(false, true)) return
        Thread {
            try {
                avisar("Baixando o Ygara…")
                val apk = Rede.baixar(BuildConfig.ENDERECO_RELEASE + "ygara-${abi()}.apk", File(app.cacheDir, "ygara.apk"))
                Rede.confere(app, apk, Apps.YGARA) ?: throw SecurityException("assinatura do Ygara não confere")
                avisar("Instalando o Ygara…")
                Rede.instalar(app, apk, Apps.YGARA)
            } catch (e: Exception) {
                Log.w(TAG, "Ygara não instalado", e)
                avisar("Não foi possível instalar o Ygara agora. Verifique a internet.")
                rodando.set(false)
            }
        }.start()
    }

    fun terminou(ctx: Context, ok: Boolean, msg: String?) {
        rodando.set(false)
        if (ok) {
            avisar(null)
            // em segundo plano: no Android 8.x reaplicar percorre todos os apps e pode travar o recebedor
            val app = ctx.applicationContext
            Thread { try { Politicas.aplicar(app) } catch (e: Exception) { Log.w(TAG, "aplicar políticas", e) } }.start()
        } else {
            avisar("Não foi possível instalar o Ygara: ${msg ?: "erro"}")
        }
    }
}
