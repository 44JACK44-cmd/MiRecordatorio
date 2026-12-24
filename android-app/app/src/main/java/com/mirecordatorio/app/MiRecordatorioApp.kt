package com.mirecordatorio.app

import android.app.Application
import com.mirecordatorio.app.alarm.NotificationHelper

/**
 * Arranque de la app: deja creado el canal de notificaciones de alta prioridad
 * para que la primera alarma no dependa de crearlo en ese momento.
 */
class MiRecordatorioApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
    }
}
