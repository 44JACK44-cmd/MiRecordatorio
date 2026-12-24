# Mi Recordatorio — App Android nativa (Kotlin + Jetpack Compose)

Aplicación de recordatorios de medicamentos y tareas diarias para adultos
mayores, construida **siguiendo el prototipo v4** (`docs/revision/prototipo-v4.html`):
4 pestañas, lista con filtros e historial, formulario paso a paso, ajustes,
alarma a pantalla completa y creación por voz. La única diferencia visual con
el prototipo web es la paleta: **premium marino/dorado**, sin que predomine el
verde oscuro.

## Abrir y ejecutar

1. Abra esta carpeta (`android-app/`) en Android Studio (*Open*).
2. Espere la sincronización de Gradle (AGP 8.5.2, Kotlin 2.0.21, Compose BOM
   2024.12.01). Use JDK 17 y SDK Platform 35.
3. Ejecute en emulador o teléfono (**mínimo Android 8.0 / API 26**), o instale
   el APK ya compilado: `MiRecordatorio-debug.apk`.

## Flujo de prueba (2 minutos)

1. Al abrir aparece la **bienvenida** (solo la primera vez). Toque «Comenzar».
2. Queda creado el ejemplo del prototipo: pastilla 08:00 (importante), agua,
   almuerzo, cita con el doctor y caminata. En **Inicio** se ven el hero del
   próximo recordatorio, las estadísticas del día y la línea «Hoy».
3. En **Ajustes → Permisos y prueba**, conceda notificaciones y **alarmas
   exactas** («Alarmas y recordatorios», Android 12+). Sin ese acceso Android
   puede atrasar el aviso y la propia pantalla lo advierte.
4. **Lista**: buscador + filtros Hoy / Pendientes / Todos / Historial. Cada
   tarjeta muestra estado (Pendiente, Atrasado, Pospuesto, Pausado) y acciones
   según el momento: «Ya lo hice», «Posponer», «Editar», «Borrar» (con
   confirmación), «Activar» si está pausado; en Historial, «Deshacer».
5. **Nuevo**: formulario en 6 pasos (qué recordar, detalle, tipo con 7
   categorías, cuándo con Hoy/Mañana + fecha/hora y horas frecuentes, cada
   cuándo: una vez / todos los días / lunes a viernes / cada semana, e
   importancia + activo). También sirve para **editar** y **duplicar**.
6. **Voz** (Inicio o «Usar voz» en Nuevo): diga «Recuérdame tomar la pastilla a
   las 8 de la mañana». Se propone un borrador revisable (Guardar / Cambiar);
   la hora estimada se marca para que se revise. Si el teléfono no tiene
   reconocimiento de voz, se puede escribir y tocar «Entender».
7. **Ajustes → Probar una alarma**: abre la pantalla grande de alarma sin
   tocar datos. En una alarma real, además, suena la voz en español.

## A la hora exacta

- `AlarmManager.setExactAndAllowWhileIdle(RTC_WAKEUP, …)` despierta el equipo
  aunque esté bloqueado o dormido; el **aviso previo** (Avisos → Avisar antes)
  es una segunda alarma silenciosa, sin voz.
- El receptor publica una notificación de **alta prioridad** (visible en
  pantalla bloqueada, con «Ya lo hice» y «Posponer») y, si «Aviso en pantalla»
  está activado, abre la **pantalla completa** con la hora en grande, el
  recordatorio y los tres botones del prototipo.
- En paralelo, un servicio en primer plano suena **en bucle**: música de fondo
  de campana suave (`res/raw/recordatorio_tone.wav`, respeta «Sonido») con la
  **voz es-PE a 0.85 encima leída dos veces**. La música no para tras la frase:
  sigue hasta tocar «Ya lo hice», «Posponer» u «Omitir» (tope de seguridad:
  3 minutos). Si la voz es-Pe no existe, baja a español genérico.
- **Horario de silencio** (No molestar, por defecto 22:00–07:00): de noche no
  hay pantalla completa ni voz, salvo recordatorios **importantes**.
- Tras reiniciar, actualizar o cambiar la hora, `BootReceiver` reprograma
  todo; una hora vencida mientras el teléfono estaba apagado avisa al encender
  en vez de perderse en silencio. **Posponer** guarda el tiempo aparte y nunca
  sobrescribe la hora de la pauta diaria.

## Mapa de archivos

| Archivo | Qué hace |
|---|---|
| `AndroidManifest.xml` | Permisos (notificaciones, alarmas exactas, arranque, vibración, WAKE_LOCK, pantalla completa, micrófono) y componentes. |
| `ui/ReminderApp.kt` | Raíz: 4 pestañas, navegación, bienvenida, hojas de voz/ayuda. |
| `ui/HomeScreen.kt` | Inicio: hero, estadísticas, Hoy (máx. 3), consejo de voz. |
| `ui/ListScreen.kt` | Lista: buscador, filtros, estados vacíos. |
| `ui/ReminderCard.kt` / `HistoryCard` | Tarjetas con acciones por estado y confirmación de borrado en la tarjeta. |
| `ui/ReminderFormScreen.kt` | Nuevo/Editar en 6 pasos, duplicar, borrar desde el formulario. |
| `ui/VoiceSheet.kt` | Dictado es-PE: micrófono grande, texto editable, «Entender», borrador Guardar/Cambiar, ejemplo usable sin voz. |
| `ui/SettingsScreen.kt` | Avisos, Pantalla (letra/apariencia), Permisos y prueba, Datos (exportar/importar/borrar/reiniciar demo), Ayuda. |
| `ui/HelpSheets.kt` | Una sola hoja de ayuda (guía + preguntas + privacidad + acerca de) y la bienvenida: menos ventanas. |
| `ui/AnimatedIcon.kt` + `res/drawable-nodpi/ic_anim_*.webp` | Los 31 iconos animados del prototipo (Flaticon), recoloreados a azul marino; versión estática si las animaciones del sistema están desactivadas. |
| `ui/theme/` | Paleta premium (claro/oscuro/alto contraste) y tipografía ≥18sp. |
| `data/ReminderEntity.kt` (+ historial) | Modelo v4: título, detalle, categoría, recurrencia, importante, activo, pospuesto aparte. |
| `data/ReminderManager.kt` | Crear/actualizar/completar/omitir/posponer/deshacer/borrar, ejemplos semilla, exportar/importar JSON. |
| `data/SettingsRepository.kt` | Ajustes persistidos (SharedPreferences) con Flow para Compose. |
| `core/ReminderTimeUtils.kt` | Recurrencia diaria/semanal/lunes-viernes y formatos en español; con pruebas unitarias. |
| `alarm/AlarmScheduler.kt` | Alarmas exactas principal + previa + posponer, con requestCodes separados. |
| `alarm/AlarmReceiver.kt` | Al sonar: notificación + voz; respeta horario de silencio y aviso previo. |
| `alarm/AlarmActivity.kt` | Pantalla grande de alarma (y modo prueba). |
| `alarm/ReminderSpeechService.kt` | Música de alarma en bucle + TTS es-PE 0.85× (dos lecturas) en primer plano hasta atender el aviso. |
| `alarm/BootReceiver.kt` / `ExactAlarmPermissionReceiver.kt` | Reprogramación tras reinicio y al conceder el permiso exacto. |

## Tonos de alarma (seleccionables en Ajustes → Avisos)

Incluidos en el APK (5): Campana suave (generada), Campana de latón,
Alarma alegre, Tono de atención y Sirena fuerte. Los cuatro últimos son de
**Pixabay Sound Effects** (licencia Pixabay): «SFX - Ringing of a Large Brass
Bell» de Fronbondi_Skegs, «funny Alarm» de 3DAbrar, «attention_tone_sm30» y
«Facility Siren (Loopable)» de freesound_community. En Ajustes hay botones
para **escuchar el tono** y para **probar la voz** (con instalación de voz en
español si el teléfono no la trae).

## Paleta premium (sin verde oscuro predominante)

Tema **Claro**: fondo marfil `#FAF7F1`, tarjetas blancas con borde `#E2DCD0`,
azul marino `#1E3A5F` como acción principal, dorado apagado `#9A7420` como
acento, carbón `#1B1E24` como texto (15.6:1 sobre el fondo) y terracota
`#C24A21` solo para urgente/atrasado. El botón «Ya lo hice» es azul marino
sólido; el verde queda solo como toque oliva apagado en la categoría
Movimiento. Hay además tema **Oscuro** (carbón azulado + dorado, nunca verde)
y **Alto contraste** (blanco/negro), elegibles en Ajustes → Apariencia.

Tipografía: ningún estilo baja de 18sp (cuerpo 20sp, títulos 24–32sp, hora de
la alarma 62sp) y todos los botones miden 56dp o más. El color nunca es la
única señal: lo importante, lo diario y el estado siempre se escriben.

## Verificación

- `./gradlew testDebugUnitTest assembleDebug` — 7 pruebas unitarias de recurrencia.
- `./gradlew lintDebug` — 0 errores.
- Probado en emulador Android 14: bienvenida, Inicio con datos semilla, Lista,
  formulario (creación guardada en Room), Ajustes y alarma de prueba; y, en la
  versión anterior del mismo motor de alarmas, disparo exacto a la hora con el
  teléfono bloqueado (notificación + servicio de voz autorizados).

Nota para teléfonos reales: algunos fabricantes (Xiaomi, Huawei, Samsung)
matan procesos en segundo plano; excluya la app de la optimización de batería
para la prueba. La locución requiere un motor de voz en español instalado.
