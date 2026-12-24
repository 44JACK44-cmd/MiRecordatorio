# Mi Recordatorio — reglas ProGuard/R8 (release sin minify por defecto)
# Si activas isMinifyEnabled, conserva Room y las clases de alarma.
-keep class com.mirecordatorio.app.data.ReminderDatabase_Impl { *; }
-keep class com.mirecordatorio.app.alarm.** { *; }
