package com.mirecordatorio.app.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mirecordatorio.app.data.ReminderManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Android avisa cuando la persona concede (o concede de nuevo) el acceso
 * "Alarmas y recordatorios". Ahí reprogramamos todo lo guardado para que no
 * tenga que borrar y volver a crear cada recordatorio.
 */
class ExactAlarmPermissionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED) {
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val manager = ReminderManager(context)
                // Aunque Android nos avisa, se vuelve a consultar el estado real
                // (el permiso puede revocarse casi al instante).
                if (manager.canScheduleExactAlarms()) {
                    manager.rescheduleAllAfterBoot()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
