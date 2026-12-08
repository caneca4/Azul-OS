package io.github.caneca4.azulos

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.UserManager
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
        // Lista de apps do modo travado e o que fica na barra do sistema
        tente("lock task") {
            d.setLockTaskPackages(a, Apps.pacotesPermitidos(ctx))
            if (Build.VERSION.SDK_INT >= 28) {
                d.setLockTaskFeatures(a,
                    DevicePolicyManager.LOCK_TASK_FEATURE_SYSTEM_INFO or
                        DevicePolicyManager.LOCK_TASK_FEATURE_HOME or
                        DevicePolicyManager.LOCK_TASK_FEATURE_OVERVIEW or
                        DevicePolicyManager.LOCK_TASK_FEATURE_NOTIFICATIONS or
                        DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS or
                        DevicePolicyManager.LOCK_TASK_FEATURE_KEYGUARD)
            }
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

    /** Entra no modo travado (sem aviso de "app fixado": o pacote está na lista do Device Owner). */
    fun entrarNoModoTravado(act: Activity) {
        if (!ehDono(act) || !travado(act)) return
        if (!dpm(act).isLockTaskPermitted(act.packageName)) return
        val am = act.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        if (am.lockTaskModeState == android.app.ActivityManager.LOCK_TASK_MODE_NONE) {
            tente("startLockTask") { act.startLockTask() }
        }
    }

    fun sairDoModoTravado(act: Activity) {
        definirTravado(act, false)
        tente("stopLockTask") { act.stopLockTask() }
    }

    /** Desfaz tudo e devolve o celular ao normal (tira o Azul OS de Device Owner). */
    fun remover(act: Activity) {
        val d = dpm(act)
        val a = admin(act)
        tente("stopLockTask") { act.stopLockTask() }
        if (!ehDono(act)) return
        tente("restrições") { RESTRICOES.forEach { d.clearUserRestriction(a, it) } }
        tente("mostrar navegadores") {
            (Apps.NAVEGADORES_CONHECIDOS + listOf("com.android.chrome")).forEach { d.setApplicationHidden(a, it, false) }
        }
        tente("preferências") { d.clearPackagePersistentPreferredActivities(a, act.packageName) }
        tente("lock task") { d.setLockTaskPackages(a, arrayOf()) }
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
