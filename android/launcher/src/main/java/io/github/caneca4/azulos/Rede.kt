package io.github.caneca4.azulos

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Download do GitHub Releases e instalação silenciosa (Device Owner instala sem perguntar). */
object Rede {
    /** Abre a conexão seguindo os redirecionamentos do GitHub (github.com -> objects.githubusercontent.com). */
    private fun abrir(endereco: String): HttpURLConnection {
        var url = URL(endereco)
        repeat(6) {
            val c = url.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 20000; c.readTimeout = 60000
            c.setRequestProperty("Cache-Control", "no-cache")
            when (c.responseCode) {
                in 300..399 -> { url = URL(url, c.getHeaderField("Location")); c.disconnect() }
                200 -> return c
                else -> { val r = c.responseCode; c.disconnect(); throw IOException("HTTP $r em $url") }
            }
        }
        throw IOException("redirecionamentos demais")
    }

    fun texto(endereco: String): String = abrir(endereco).let { c ->
        try { c.inputStream.bufferedReader().readText() } finally { c.disconnect() }
    }

    fun baixar(endereco: String, destino: File): File {
        val c = abrir(endereco)
        try { c.inputStream.use { i -> destino.outputStream().use { o -> i.copyTo(o) } } } finally { c.disconnect() }
        return destino
    }

    fun sha256(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { i ->
            val buf = ByteArray(64 * 1024)
            while (true) { val n = i.read(buf); if (n < 0) break; md.update(buf, 0, n) }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    @Suppress("DEPRECATION")
    private fun assinaturas(info: PackageInfo?): Set<String> {
        if (info == null) return emptySet()
        val lista = if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else info.signatures
        return lista?.map { it.toCharsString() }?.toSet() ?: emptySet()
    }

    private val FLAG_ASSINATURA = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES
        else @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES

    /** O APK é do pacote esperado e foi assinado com a mesma chave do launcher instalado? */
    fun confere(ctx: Context, apk: File, pacote: String): PackageInfo? {
        val pm = ctx.packageManager
        val dele = pm.getPackageArchiveInfo(apk.path, FLAG_ASSINATURA) ?: return null
        if (dele.packageName != pacote) return null
        val meu = assinaturas(pm.getPackageInfo(ctx.packageName, FLAG_ASSINATURA))
        return if (meu.isNotEmpty() && meu == assinaturas(dele)) dele else null
    }

    /** Instala (ou atualiza) sem perguntar; o resultado chega em [ResultadoInstalacao]. */
    fun instalar(ctx: Context, apk: File, pacote: String) {
        val pi = ctx.packageManager.packageInstaller
        val p = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        p.setAppPackageName(pacote)
        if (Build.VERSION.SDK_INT >= 31) p.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        val id = pi.createSession(p)
        pi.openSession(id).use { s ->
            s.openWrite("app.apk", 0, apk.length()).use { o -> apk.inputStream().use { it.copyTo(o) }; s.fsync(o) }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val i = Intent(ctx, ResultadoInstalacao::class.java).putExtra("pacote", pacote)
            s.commit(PendingIntent.getBroadcast(ctx, id, i, flags).intentSender)
        }
    }

    fun versaoInstalada(ctx: Context, pacote: String): Long = try {
        val i = ctx.packageManager.getPackageInfo(pacote, 0)
        if (Build.VERSION.SDK_INT >= 28) i.longVersionCode else @Suppress("DEPRECATION") i.versionCode.toLong()
    } catch (e: PackageManager.NameNotFoundException) { -1 }
}

class ResultadoInstalacao : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pacote = intent.getStringExtra("pacote") ?: Apps.YGARA
        when (val st = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_SUCCESS -> {
                // primeiro vê se ainda falta algo (antes de reaplicar as políticas, que pode demorar)
                Atualizador.verificar(context, forcar = true)
                if (pacote == Apps.YGARA) InstaladorYgara.terminou(context, true, null)
            }
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val i = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                i?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let { context.startActivity(it) }
            }
            else -> {
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "código $st"
                if (pacote == Apps.YGARA) InstaladorYgara.terminou(context, false, msg)
                Atualizador.falhou(context, "$pacote: $msg")
            }
        }
    }
}
