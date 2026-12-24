package com.lucasrech.thebill.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Alarme diário; depois de reiniciar o celular ou atualizar o app, só reagenda. */
class AlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            AlertScheduler.ACTION_CHECK -> AlertScheduler.check(context)
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> AlertScheduler.schedule(context)
        }
    }
}
