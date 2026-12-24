package com.mirecordatorio.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mirecordatorio.app.data.ReminderManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Las alarmas programadas no sobreviven a un reinicio: Android las borra.
 * Este receptor las vuelve a poner todas tras encender el teléfono,
 * actualizar la app o cambiar la hora/zona horaria. Sin esto, un apagón
 * nocturno deja al medicamento sin aviso para siempre.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val handledActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
        if (intent.action !in handledActions) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                ReminderManager(context).rescheduleAllAfterBoot()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
