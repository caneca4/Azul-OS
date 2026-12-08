package io.github.caneca4.azulos

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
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
                val apk = baixar(app, BuildConfig.ENDERECO_RELEASE + "ygara-${abi()}.apk")
                if (!mesmaAssinatura(app, apk)) throw SecurityException("assinatura do Ygara não confere")
                avisar("Instalando o Ygara…")
                instalar(app, apk)
            } catch (e: Exception) {
                Log.w(TAG, "Ygara não instalado", e)
                avisar("Não foi possível instalar o Ygara agora. Verifique a internet.")
                rodando.set(false)
            }
        }.start()
    }

    private fun baixar(ctx: Context, endereco: String): File {
        val destino = File(ctx.cacheDir, "ygara.apk")
        var url = URL(endereco)
        repeat(6) {
            val c = url.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 20000; c.readTimeout = 60000
            when (c.responseCode) {
                in 300..399 -> { url = URL(url, c.getHeaderField("Location")); c.disconnect() }
                200 -> {
                    c.inputStream.use { i -> destino.outputStream().use { o -> i.copyTo(o) } }
                    return destino
                }
                else -> throw java.io.IOException("HTTP ${c.responseCode} em $url")
            }
        }
        throw java.io.IOException("redirecionamentos demais")
    }

    @Suppress("DEPRECATION")
    private fun assinaturas(info: PackageInfo?): Set<String> {
        if (info == null) return emptySet()
        val lista = if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else info.signatures
        return lista?.map { it.toCharsString() }?.toSet() ?: emptySet()
    }

    @Suppress("DEPRECATION")
    private fun mesmaAssinatura(ctx: Context, apk: File): Boolean {
        val pm = ctx.packageManager
        val flag = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val dele = pm.getPackageArchiveInfo(apk.path, flag)
        if (dele?.packageName != Apps.YGARA) return false
        val meu = assinaturas(pm.getPackageInfo(ctx.packageName, flag))
        val delas = assinaturas(dele)
        return meu.isNotEmpty() && meu == delas
    }

    private fun instalar(ctx: Context, apk: File) {
        val pi = ctx.packageManager.packageInstaller
        val p = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        p.setAppPackageName(Apps.YGARA)
        val id = pi.createSession(p)
        pi.openSession(id).use { s ->
            s.openWrite("ygara.apk", 0, apk.length()).use { o -> apk.inputStream().use { it.copyTo(o) }; s.fsync(o) }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val pend = PendingIntent.getBroadcast(ctx, id, Intent(ctx, ResultadoInstalacao::class.java), flags)
            s.commit(pend.intentSender)
        }
    }

    fun terminou(ctx: Context, ok: Boolean, msg: String?) {
        rodando.set(false)
        if (ok) {
            avisar(null)
            Politicas.aplicar(ctx)
        } else {
            avisar("Não foi possível instalar o Ygara: ${msg ?: "erro"}")
        }
    }
}

class ResultadoInstalacao : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (val st = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_SUCCESS -> InstaladorYgara.terminou(context, true, null)
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val i = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                i?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let { context.startActivity(it) }
            }
            else -> InstaladorYgara.terminou(context, false,
                intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "código $st")
        }
    }
}
