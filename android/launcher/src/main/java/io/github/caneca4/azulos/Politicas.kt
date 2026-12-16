package io.github.caneca4.azulos

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.UserManager
import android.content.pm.PackageManager
import android.view.inputmethod.InputMethodManager
import android.util.Log

/** Modo travado do Azul OS Mobile (Device Owner). */
object Politicas {
    private const val TAG = "AzulOS"

    fun dpm(ctx: Context) = ctx.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    fun admin(ctx: Context) = ComponentName(ctx, AdminReceiver::class.java)
    fun ehDono(ctx: Context) = dpm(ctx).isDeviceOwnerApp(ctx.packageName)

    private fun prefs(ctx: Context) = Senha.prefs(ctx)

    /** Modo travado ligado? (padrão: sim). O administrador desliga com a senha. */
    fun travado(ctx: Context) = prefs(ctx).getBoolean("travado", true)
    fun definirTravado(ctx: Context, v: Boolean) { prefs(ctx).edit().putBoolean("travado", v).apply() }

    private val RESTRICOES = buildList {
        add(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES)        // instalar APK de fora
        if (Build.VERSION.SDK_INT >= 29) add(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES_GLOBALLY)
        add(UserManager.DISALLOW_FACTORY_RESET)                  // restaurar pelo menu
        add(UserManager.DISALLOW_SAFE_BOOT)                      // modo de segurança pula o launcher
        add(UserManager.DISALLOW_ADD_USER)
    }

    /** Aplica tudo. Pode ser chamado várias vezes (no provisionamento e a cada volta à tela inicial). */
    fun aplicar(ctx: Context) {
        if (!ehDono(ctx)) return
        val d = dpm(ctx)
        val a = admin(ctx)
        tente("restrições") { RESTRICOES.forEach { d.addUserRestriction(a, it) } }

        // Azul OS é a tela inicial
        tente("tela inicial") {
            val f = IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME); addCategory(Intent.CATEGORY_DEFAULT)
            }
            d.addPersistentPreferredActivity(a, f, ComponentName(ctx, MainActivity::class.java))
        }
        // Ygara é o navegador padrão
        tente("navegador padrão") {
            val f = IntentFilter(Intent.ACTION_VIEW).apply {
                addCategory(Intent.CATEGORY_DEFAULT); addCategory(Intent.CATEGORY_BROWSABLE)
                addDataScheme("http"); addDataScheme("https")
            }
            d.addPersistentPreferredActivity(a, f, ComponentName(Apps.YGARA, Apps.YGARA_ATIVIDADE))
        }
        // Lista de apps do modo travado e o que fica na barra do sistema: Home, notificações, relógio/bateria
        // e menu de desligar. SEM o botão de apps recentes (janelas abertas) e SEM tela de bloqueio
        // (sem LOCK_TASK_FEATURE_OVERVIEW e LOCK_TASK_FEATURE_KEYGUARD).
        tente("lock task") {
            // fora do modo travado (administrador) as Configurações do Android também ficam liberadas
            d.setLockTaskPackages(a, if (travado(ctx)) Apps.pacotesPermitidos(ctx) else Apps.pacotesPermitidos(ctx) + pacotesConfiguracoes(ctx))
            if (Build.VERSION.SDK_INT >= 28) {
                d.setLockTaskFeatures(a,
                    DevicePolicyManager.LOCK_TASK_FEATURE_SYSTEM_INFO or
                        DevicePolicyManager.LOCK_TASK_FEATURE_HOME or
                        DevicePolicyManager.LOCK_TASK_FEATURE_NOTIFICATIONS or
                        DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS)
            }
        }
        // Sem tela de bloqueio também fora do modo travado (vale enquanto o celular não tiver PIN/senha/padrão)
        tente("tela de bloqueio") {
            if (!d.setKeyguardDisabled(a, true)) Log.w(TAG, "tela de bloqueio: o celular tem PIN/senha; não dá para tirar")
        }
        // Relógio: alarmes e temporizador avisam por notificação (Android 13+ pede permissão)
        if (Build.VERSION.SDK_INT >= 33) tente("notificações") {
            d.setPermissionGrantState(a, ctx.packageName, android.Manifest.permission.POST_NOTIFICATIONS,
                DevicePolicyManager.PERMISSION_GRANT_STATE_GRANTED)
        }
        // Temperatura na tela inicial: localização aproximada (só a cidade)
        tente("localização") {
            d.setPermissionGrantState(a, ctx.packageName, android.Manifest.permission.ACCESS_COARSE_LOCATION,
                DevicePolicyManager.PERMISSION_GRANT_STATE_GRANTED)
        }
        tente("desinstalação") {
            d.setUninstallBlocked(a, ctx.packageName, true)
            if (ygaraInstalado(ctx)) d.setUninstallBlocked(a, Apps.YGARA, true)
        }
        esconderNavegadores(ctx)
    }

    /** Esconde (desativa) todo navegador que não seja o Ygara. */
    fun esconderNavegadores(ctx: Context) {
        if (!ehDono(ctx)) return
        val d = dpm(ctx)
        val a = admin(ctx)
        val nunca = setOf(ctx.packageName, Apps.YGARA, "android", "com.android.settings")
        (Apps.NAVEGADORES_CONHECIDOS + Apps.navegadoresInstalados(ctx)).toSet()
            .filter { it !in nunca }
            .forEach { p -> tente("esconder $p") { d.setApplicationHidden(a, p, true) } }
    }

    fun ygaraInstalado(ctx: Context) = try {
        ctx.packageManager.getPackageInfo(Apps.YGARA, 0); true
    } catch (e: Exception) { false }

    /**
     * Android 9+ usa o Lock Task Mode com Home, notificações e menu de desligar liberados
     * (setLockTaskFeatures). No Android 8.x essa função não existe e o Lock Task desliga a barra de
     * notificações e o botão Home; por isso lá o modo travado esconde (setApplicationHidden) todo app
     * com ícone que não está na lista de permitidos, inclusive as Configurações do Android.
     */
    val lockTaskCompleto get() = Build.VERSION.SDK_INT >= 28

    /** Entra no modo travado (sem aviso de "app fixado": o pacote está na lista do Device Owner). */
    fun entrarNoModoTravado(act: Activity) {
        if (!ehDono(act) || !travado(act)) return
        if (!lockTaskCompleto) { ocultarNaoPermitidos(act); return }
        if (!dpm(act).isLockTaskPermitted(act.packageName)) return
        val am = act.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        if (am.lockTaskModeState == android.app.ActivityManager.LOCK_TASK_MODE_NONE) {
            tente("startLockTask") { act.startLockTask() }
        }
    }

    /** Pacotes das Configurações do Android (AOSP, Samsung e a tela do Google) neste celular. */
    fun pacotesConfiguracoes(ctx: Context): Array<String> {
        val s = linkedSetOf("com.android.settings", "com.samsung.android.settings", "com.google.android.gms",
            "com.android.vending", "com.google.android.permissioncontroller", "com.android.permissioncontroller")
        try {
            @Suppress("DEPRECATION")
            ctx.packageManager.resolveActivity(Intent(android.provider.Settings.ACTION_SETTINGS), 0)
                ?.activityInfo?.packageName?.let { s.add(it) }
        } catch (e: Exception) { }
        return s.toTypedArray()
    }

    /**
     * Abre as Configurações do Android para o administrador: sai do modo travado, libera as Configurações
     * na lista do Lock Task (se o Android ainda não tiver saído dele) e abre um instante depois.
     */
    fun abrirConfiguracoesDoAndroid(act: Activity) {
        definirTravado(act, false)
        if (ehDono(act)) tente("liberar configurações") {
            dpm(act).setLockTaskPackages(admin(act), Apps.pacotesPermitidos(act) + pacotesConfiguracoes(act))
        }
        if (lockTaskCompleto) tente("stopLockTask") { act.stopLockTask() } else mostrarOcultos(act)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            try {
                act.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: Exception) {
                Log.w(TAG, "abrir configurações", e)
                android.widget.Toast.makeText(act, "Não foi possível abrir as Configurações: ${e.message}",
                    android.widget.Toast.LENGTH_LONG).show()
            }
        }, 600)
    }

    fun sairDoModoTravado(act: Activity) {
        definirTravado(act, false)
        if (lockTaskCompleto) tente("stopLockTask") { act.stopLockTask() } else mostrarOcultos(act)
    }

    /** Pacotes que nunca podem ser escondidos: apps permitidos, telas iniciais, teclados e serviços. */
    private fun protegidos(ctx: Context): Set<String> {
        val pm = ctx.packageManager
        val s = Apps.pacotesPermitidos(ctx).toMutableSet()
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_ALL)
            .map { it.activityInfo.packageName }
            // As Configurações do Android têm uma tela inicial reserva (FallbackHome) usada só durante o
            // boot; elas continuam escondidas no modo travado (é o que bloqueia as Configurações no 8.x).
            .filter { it != "com.android.settings" }
            .forEach { s.add(it) }
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.inputMethodList.forEach { s.add(it.packageName) }
        s.addAll(listOf("android", "com.android.systemui", "com.android.phone", "com.google.android.gms",
            "com.google.android.gsf", "com.android.packageinstaller", "com.google.android.packageinstaller",
            "com.android.providers.downloads", "com.android.providers.downloads.ui", "com.android.emergency",
            "com.samsung.android.emergency", "com.android.stk", "com.samsung.android.app.telephonyui"))
        return s
    }

    /** Android 8.x: esconde os apps com ícone que não são permitidos e guarda a lista para desfazer. */
    private fun ocultarNaoPermitidos(ctx: Context) {
        val d = dpm(ctx); val a = admin(ctx)
        val pm = ctx.packageManager
        val nunca = protegidos(ctx)
        @Suppress("DEPRECATION")
        val comIcone = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName }.toSet()
        val ocultos = prefs(ctx).getStringSet("ocultos", emptySet())!!.toMutableSet()
        for (p in comIcone - nunca) {
            tente("ocultar $p") { if (d.setApplicationHidden(a, p, true)) ocultos.add(p) }
        }
        prefs(ctx).edit().putStringSet("ocultos", ocultos).apply()
    }

    /** Mostra de novo o que o modo travado do Android 8.x escondeu. */
    private fun mostrarOcultos(ctx: Context) {
        if (!ehDono(ctx)) return
        val d = dpm(ctx); val a = admin(ctx)
        prefs(ctx).getStringSet("ocultos", emptySet())!!.forEach { p ->
            tente("mostrar $p") { d.setApplicationHidden(a, p, false) }
        }
        prefs(ctx).edit().remove("ocultos").apply()
    }

    /** Desfaz tudo e devolve o celular ao normal (tira o Azul OS de Device Owner). */
    fun remover(act: Activity) {
        val d = dpm(act)
        val a = admin(act)
        tente("stopLockTask") { act.stopLockTask() }
        if (!ehDono(act)) return
        mostrarOcultos(act)
        tente("restrições") { RESTRICOES.forEach { d.clearUserRestriction(a, it) } }
        tente("mostrar navegadores") {
            (Apps.NAVEGADORES_CONHECIDOS + listOf("com.android.chrome")).forEach { d.setApplicationHidden(a, it, false) }
        }
        tente("preferências") { d.clearPackagePersistentPreferredActivities(a, act.packageName) }
        tente("lock task") { d.setLockTaskPackages(a, arrayOf()) }
        tente("tela de bloqueio") { d.setKeyguardDisabled(a, false) }
        tente("desinstalação") {
            d.setUninstallBlocked(a, act.packageName, false)
            d.setUninstallBlocked(a, Apps.YGARA, false)
        }
        @Suppress("DEPRECATION")
        tente("clearDeviceOwnerApp") { d.clearDeviceOwnerApp(act.packageName) }
    }

    private inline fun tente(o_que: String, bloco: () -> Unit) {
        try { bloco() } catch (e: Exception) { Log.w(TAG, "falhou: $o_que", e) }
    }
}
