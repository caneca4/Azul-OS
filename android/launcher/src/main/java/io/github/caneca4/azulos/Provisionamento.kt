package io.github.caneca4.azulos

import android.app.Activity
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.os.Bundle

/** Receptor do Device Owner. */
class AdminReceiver : DeviceAdminReceiver() {
    // "adb shell dpm set-device-owner" chega aqui
    override fun onEnabled(context: Context, intent: Intent) {
        configurar(context)
    }

    // fim da instalação por QR Code
    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
        configurar(context)
    }

    companion object {
        fun configurar(ctx: Context) {
            if (!Politicas.ehDono(ctx)) return
            Politicas.aplicar(ctx)
            InstaladorYgara.iniciar(ctx)
        }
    }
}

/** QR Code (Android 10+): o sistema pergunta o modo; o Azul OS pede "dispositivo totalmente gerenciado". */
class ProvisionamentoActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val r = Intent().putExtra(DevicePolicyManager.EXTRA_PROVISIONING_MODE,
            DevicePolicyManager.PROVISIONING_MODE_FULLY_MANAGED_DEVICE)
        setResult(RESULT_OK, r)
        finish()
    }
}

/** Última etapa do QR Code: aplica as políticas e começa a baixar o Ygara. */
class ConformidadeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AdminReceiver.configurar(this)
        setResult(RESULT_OK)
        finish()
    }
}
