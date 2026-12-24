# Análisis del prototipo «Mi Recordatorio» v3

**Documento de análisis — no es implementación**
**Fecha:** 07/12/2026
**Artefactos revisados:**
- `Mi Recordatorio — Prototipo v3.html` (23 680 bytes)
- `Plantilla Riqchary_ESP.docx` (plantilla IEEE/Riqchary, estructura IMRDC)
- Repositorio local: `android/`, `backend/`, `docs/`
- Enlace de referencia: https://drive.google.com/file/d/1Ahj-fDIAEEY1Kf0tNNE29KCSQLVsqo7r/view (normas de autor Riqchary)

---

## 1. Veredicto ejecutivo

El prototipo es **una buena semilla visual y de experiencia de usuario**, con una idea clara y adecuada para adultos mayores: tipografía grande, acciones principales evidentes, alto contraste, voz y pocos pasos. Como **maqueta navegable** cumple para enseñar la idea y para una prueba heurística.

Pero **no es un aplicativo funcional ni está cerca de serlo**. Hoy es una simulación en memoria:

- Al recargar la página se pierde todo lo que el usuario creó.
- Los recordatorios recurrentes no vuelven a aparecer: «Todos los días» y «De lunes a viernes» se guardan como texto, pero no existe motor de recurrencia.
- «Posponer» cambia la hora original del recordatorio de forma permanente.
- Las alarmas solo existen mientras la pestaña está abierta; no hay alarma real de Android, notificación programada, reinicio, batería ni pantalla apagada.
- El asistente de voz falla en frases normales y solo funciona en navegadores compatibles.
- La interfaz se rompe con el tamaño de letra «Muy grande» y en la pantalla de alarma.

**Conclusión:** sirve como **prototipo de alta fidelidad y como figura del informe**, no como producto final. Para cumplir el requisito de «100 % funcional con información» hace falta una fase de implementación y una fase de validación con evidencia real. El informe, tal como exige la plantilla, necesita resultados medidos; no se pueden inventar.

**Cobertura funcional estimada de un MVP:** 20–30 %. Están implementados parcialmente crear, listar, marcar hecho, borrar, voz y ajustes; faltan persistencia, edición, recurrencia, fechas, alarmas reales, historial, accesibilidad avanzada, contenido de ayuda y sincronización.

---

## 2. Estado real del proyecto (evidencia)

| Componente | Estado encontrado | Implicancia |
|---|---|---|
| Prototipo HTML | Funcional como demo visual, estado en memoria | No persiste; no sirve como app real |
| `android/domain/model/Reminder.kt` | Modelo de dominio definido | Buena base conceptual, pero acoplado a recursos Android (`R.drawable`, `R.color`) |
| `android/domain/repository/ReminderRepository.kt` | Interfaz sin implementación | No hay Room, API ni base de datos |
| `android/domain/usecase/GetTodaysRemindersUseCase.kt` | Caso de uso incompleto | Falta `import kotlinx.coroutines.flow.map`; `isSkippedToday()` siempre retorna `false`; no compila tal cual |
| `android/build.gradle.kts` | Vacío | No hay módulo `app`, ni manifiesto, ni recursos, ni Gradle wrapper |
| `backend/pom.xml`, `application.yml` | Vacíos | No hay backend |
| `docs/*.md` | Archivos vacíos | No hay arquitectura, API, base de datos ni roadmap documentados |
| Pruebas | No existen | No hay evidencia de calidad ni de regresión |

**Lectura:** el proyecto está en etapa de **concepto + dominio inicial**. El único artefacto ejecutable es el HTML. Cualquier informe que afirme implementación, pruebas o validación debe esperar a que exista el APK y las mediciones.

---

## 3. Lo que ya funciona y conviene conservar

1. **Modelo mental simple:** Inicio → Recordatorios → Nuevo → Ajustes. Es fácil de explicar.
2. **Tipografía base grande (20 px)** y tres tamaños; alto contraste; objetivos táctiles de 62 px en botones principales. Es la dirección correcta para baja visión.
3. **Acción principal única** por pantalla: «Ya lo hice», «Guardar recordatorio», «Entender».
4. **Categorías con icono y color** (medicina, agua, comida, ejercicio, llamar, cita): ayudan al reconocimiento y reducen la carga cognitiva.
5. **Alarma a pantalla completa** con tres salidas claras: hecho, posponer, omitir.
6. **Ajustes útiles y bien elegidos:** aviso en pantalla, sonido, vibración, avisar antes, posponer, no molestar, permiso de notificaciones, prueba, tamaño de letra y alto contraste.
7. **Voz con alternativa escrita.** El texto de respaldo es imprescindible; se debe mantener.
8. **Buenas prácticas ya presentes:** `focus-visible` de 4 px, `role="status"` para el toast, `role="switch"`/`aria-checked`, `prefers-reduced-motion`, etiquetas textuales en botones.
9. **Auditoría automática:** Lighthouse dio **100 en accesibilidad** y **100 en buenas prácticas** en la revisión realizada. Es un dato positivo, pero **no cubre** foco, lectores de pantalla, desbordes con texto grande ni la semántica de la alarma.

---

## 4. Hallazgos críticos (P0): impiden decir «100 % funcional»

### 4.1 No hay persistencia
**Evidencia:** se agregó un recordatorio, se recargó la página y desapareció; volvieron los 5 datos semilla. Todo vive en `S.rem`, un objeto JavaScript en memoria.

**Impacto:** el usuario pierde sus datos al cerrar, recargar, actualizar o reiniciar el teléfono. Es el fallo más grave para una app de recordatorios.

**Solución:** Room + DataStore en Android; `localStorage`/IndexedDB si se insiste en la demo web. Migraciones y respaldo.

### 4.2 La recurrencia no existe
**Evidencia:** `rep` se guarda como cadena (`"Todos los días"`, `"De lunes a viernes"`) pero nunca se usa para calcular la siguiente ocurrencia. Al marcar «hecho», el recordatorio queda `done=true` para siempre. Además, la clave de alarma es `id + hora` sin fecha (`S.fired[r.id+hm]`), por lo que un recordatorio diario **no vuelve a sonar al día siguiente** ni aunque no se marque hecho.

**Impacto:** el corazón del producto no funciona. Un medicamento diario desaparece después del primer día.

**Solución:** modelo de recurrencia (RRULE o equivalente), cálculo de próxima ocurrencia, historial por ocurrencia, separar «recordatorio» de «evento/ocurrencia», reprogramar tras cada acción.

### 4.3 «Posponer» corrompe la hora original
**Evidencia:** `snooze` hace `r.tm = plusMin(S.n.snooze)`. La hora base se sobrescribe.

**Impacto:** un recordatorio de las 08:00 pospuesto a las 08:10 queda para siempre a las 08:10. Se pierde la pauta médica.

**Solución:** guardar `snoozedUntil` separado de `scheduledTime`; la recurrencia se calcula desde la hora original.

### 4.4 Las alarmas no son reales
**Evidencia:** `setInterval(..., 15000)` solo corre con la página abierta. `new Notification(...)` es una notificación web, no una alarma de Android. No hay `AlarmManager`, canales, `FullScreenIntent`, `WakeLock`, receptor de reinicio ni resolución de batería.

**Impacto:** si el teléfono está bloqueado, la app está en segundo plano o se reinició, **no hay aviso**. Para un adulto mayor con medicación crítica es inaceptable.

**Solución Android:** `AlarmManager.setExactAndAllowWhileIdle`, canal de notificación de alta importancia, `fullScreenIntent`, `BroadcastReceiver` de `BOOT_COMPLETED`, `WorkManager` para recuperación, permiso `SCHEDULE_EXACT_ALARM`, guía de optimización de batería y prueba en fabricantes (Xiaomi, Huawei, Samsung).

### 4.5 No hay recuperación de avisos perdidos
**Evidencia:** `fire` solo dispara si `x.tm === hm` en el minuto exacto. Si la app estuvo cerrada o el teléfono suspendido, el aviso se pierde para siempre.

**Impacto:** el usuario no sabe que olvidó una toma.

**Solución:** al abrir, comparar ocurrencias vencidas no atendidas y mostrar «tienes 2 avisos atrasados»; registrar estado `MISSED`, `TAKEN`, `SKIPPED`, `SNOOZED`.

### 4.6 El asistente de voz es frágil
**Evidencia de pruebas:**
- «Recuérdame comprar 2 kilos de arroz» → hora **02:00** (toma el primer número).
- «Recuérdame a las 8 tomar la pastilla» → título **«Recordatorio»** (borra el texto posterior a la hora).
- «…todos los días…» → no detecta recurrencia; deja «todos los días» dentro del título.
- Solo funciona con `SpeechRecognition`/`webkitSpeechRecognition` (Chrome/Edge; no Firefox; depende de red y del servicio del navegador).

**Impacto:** la función estrella para baja alfabetización digital falla justo en las frases naturales.

**Solución:** gramática controlada + confirmación + edición; expresiones「a las…」,「en 20 minutos」,「todos los días」; no interpretar números que no sean horas; fallback manual siempre visible; en Android, `SpeechRecognizer` o modelo local; aviso de privacidad (el audio puede ir a la nube).

### 4.7 El diseño se rompe con texto grande
**Evidencia visual (capturas del prototipo):**
- En Inicio, el stat «Próximo» muestra «8:00 a. m.» partido en tres líneas y **cortado**.
- En Recordatorios, el título ocupa 4–5 líneas, la hora 2 líneas y «Todos los días» 2 líneas, mientras «Hecho» y «Borrar» ocupan la derecha.
- En Ajustes, con «Muy grande», la etiqueta «Ajustes» de la barra inferior se **corta**.
- En la alarma, con el tamaño normal, el icono superior y el botón «Omitir por hoy» quedan **fuera de la pantalla**; el contenedor no tiene scroll.

**Impacto:** el usuario que más necesita el tamaño grande es el que pierde contenido y acciones. Es un fallo de accesibilidad de severidad alta.

**Solución:** layout adaptable (acciones debajo del texto, no al costado), `minmax`, `clamp`, evitar 3 columnas fijas, alarma con `overflow-y:auto`, barra inferior con etiquetas que no se corten, pruebas a 320 px de ancho y 200 % de zoom.

### 4.8 La alarma no gestiona el foco ni el lector de pantalla
**Evidencia:** el overlay es un `div` con `role="alertdialog"` y `aria-label`, pero sin `aria-modal`, sin foco inicial, sin trampa de foco y sin devolución del foco. Cada acción vuelve a renderizar todo el `innerHTML`, por lo que el foco se pierde.

**Impacto:** con TalkBack o teclado, el usuario puede quedar navegando en el fondo sin saber que hay una alarma.

**Solución:** diálogo modal real, foco en «Ya lo hice», trampa de foco, `Escape`/botón atrás controlado, anuncio con `aria-live`, conservar foco tras cada render.

### 4.9 El botón de prueba puede alterar datos reales
**Evidencia:** `A.test` usa `pend()[0]` o un recordatorio ficticio. Si hay uno pendiente, dispara el aviso real; si no, usa `id: 0`.

**Impacto:** una prueba puede confundir al usuario o marcar/posponer un recordatorio real.

**Solución:** modo de prueba aislado, sin tocar datos; indicar claramente «Esto es una prueba».

### 4.10 No se puede editar un recordatorio existente
**Evidencia:** no hay acción de edición en la lista; solo el flujo de voz permite «Cambiar antes de guardar» y lleva al formulario, pero no edita un registro existente.

**Impacto:** si el usuario se equivoca de hora o de texto, debe borrar y crear de nuevo.

**Solución:** editar, duplicar, pausar/reactivar, deshacer borrado.

### 4.11 «Omitir por hoy» se guarda como «hecho»
**Evidencia:** `skip` hace `r.done = true`.

**Impacto:** se pierde la diferencia entre «no lo hice», «no pude» y «lo omití». No sirve para adherencia ni para el informe.

**Solución:** estados separados (`TAKEN`, `SKIPPED`, `MISSED`, `SNOOZED`) y motivo opcional.

### 4.12 No hay fecha, solo hora
**Evidencia:** el formulario solo tiene `type="time"`. No hay fecha, zona horaria, «hoy/mañana», vencimiento ni rango.

**Impacto:** no se puede programar una cita del jueves, una vacuna o un trámite. «Solo una vez» no significa nada sin fecha.

**Solución:** fecha + hora, selector «Hoy/Mañana/Elegir fecha», zona horaria y validación de fechas pasadas.

### 4.13 El modelo del prototipo no coincide con el dominio Kotlin
| Prototipo | Dominio (`Reminder.kt`) |
|---|---|
| 6 categorías: Medicina, Agua, Comida, Ejercicio, Llamar, Cita | 7 categorías: Salud, Hogar, Trabajo, Estudio, Personal, Familia, Eventos |
| Sin prioridad | `Priority`: NORMAL, IMPORTANTE, URGENTE |
| Sin descripción | `description` (dosis, indicaciones) |
| Sin fecha | `scheduledAt: LocalDateTime` |
| `rep` como texto | `recurrenceRule` (RRULE) |
| Sin criticidad | `isCritical` |
| Sin `voiceLabel` | `voiceLabel` |
| Sin sync | `syncStatus` |

**Impacto:** el prototipo y el código no hablan el mismo idioma; se duplicará trabajo y se perderán requisitos.

**Solución:** una sola taxonomía y un solo contrato de datos; mapear categorías del dominio a iconos/colores en la capa UI.

### 4.14 Problemas de calidad del código de dominio
- `Reminder` (dominio) depende de `R.drawable` y `R.color`: acopla el dominio a Android y rompe la arquitectura limpia.
- `GetTodaysRemindersUseCase` usa `.map` sin importar `kotlinx.coroutines.flow.map`; no compila.
- `isSkippedToday()` retorna siempre `false`; la regla de negocio no existe.
- `getTodaysReminders()` no recibe fecha ni zona horaria.
- `syncWithServer()` no tiene contrato de API, reintentos ni resolución de conflictos.
- No hay pruebas unitarias de recurrencia, parser ni repositorio.

Estos puntos deben aparecer en el informe como **trabajo de ingeniería pendiente**, no ocultarse.

---

## 5. Hallazgos de UX/UI y accesibilidad (no bloqueantes, pero importantes)

| Hallazgo | Severidad | Recomendación |
|---|---|---|
| Duplicidad de accesos: «Asistente de voz» en cabecera y en acciones rápidas; «Ver todos» y pestaña Recordatorios; «Nuevo» en acciones y pestaña | Media | Dejar un solo camino por tarea |
| «Próximo» repite el héroe y se corta | Media | Eliminarlo o mostrar «Omitidos hoy» |
| «Hechos» es acumulado y no se reinicia por día | Media | Cambiar a «Hechos hoy» y separar historial |
| El switch mide 58×34 px: el área táctil real es menor a 48 px de alto | Media | Hacer clicable toda la fila o aumentar el hitbox |
| El texto de ayuda de los ajustes es denso y se parte en varias líneas | Baja | Frases cortas, iconos, ayuda contextual |
| No hay estados vacíos guiados ni «deshacer» al borrar | Media | Empty state con acción y snackbar «Deshacer» |
| No hay modo oscuro; solo alto contraste | Baja | Añadir tema oscuro real |
| No hay navegación atrás ni conservación del estado al rotar/recrear | Media | Back handler y `rememberSaveable`/persistencia |
| La hora se muestra en 12 h pero el input es 24 h | Baja | Unificar formato o hacerlo configurable |
| No se anuncia el cambio de pantalla a lectores de pantalla | Media | `aria-live`/focus al título |
| El icono de la alarma se corta y no hay scroll | Alta | Layout flexible + scroll |
| La barra inferior se corta con texto grande | Alta | Etiquetas adaptativas, quizá 3 pestañas + «Más» |
| No hay contenido de ayuda, privacidad, «acerca de» ni contacto | Media | Añadir centro de ayuda y política de privacidad |
| El aviso de voz no explica que el audio puede enviarse a la nube | Media | Consentimiento y aviso claro |
| Los datos semilla no están marcados como demo | Baja | Etiquetar «datos de ejemplo» y permitir limpiarlos |

**Nota:** Lighthouse 100 no equivale a accesibilidad real. Hay que hacer revisión manual con TalkBack, teclado, zoom 200 %, texto al 200 % y contraste de componentes.

---

## 6. Qué se puede quitar (simplificar)

### Del aplicativo
1. **Duplicados de navegación**
   - Quitar «Asistente de voz» de las acciones rápidas si ya está en la cabecera (o al revés).
   - Quitar «Ver todos» de acciones rápidas: ya existe la pestaña «Recordatorios».
   - Quitar «Nuevo recordatorio» de acciones rápidas: ya existe la pestaña «Nuevo».
   - Si se mantienen las 4 pestañas, las acciones rápidas deben ser solo 1–2 y no repetir.
2. **El stat «Próximo»** del Inicio: el héroe ya muestra la próxima hora. Reemplazarlo por «Omitidos hoy» o «Cumplidos hoy».
3. **La lista «Después»** del Inicio: duplica la pantalla de Recordatorios. Dejar como máximo 1 ítem o eliminarla.
4. **Categorías redundantes:** «Llamar» y «Cita» se solapan; «Agua» y «Comida» pueden unirse en «Comida y agua» si se busca simplicidad. Recomendación: 4–5 categorías alineadas al dominio, no 6 + 7.
5. **«Avisar antes» con 0/5/10/15** si no se va a implementar de verdad; hoy es solo un toast y puede prometer algo que no cumple. Si se implementa, conservarlo solo para recordatorios importantes.
6. **El botón «Probar un aviso»** de la pantalla principal de ajustes: moverlo a «Ayuda/Diagnóstico» para no confundirlo con una acción normal.
7. **El texto instructivo largo** de los ajustes: resumir; el adulto mayor no lee párrafos dentro de un switch.
8. **«Omitir por hoy»** si no se va a registrar como estado distinto; si se queda, renombrarlo «No podré hacerlo» y no marcarlo como hecho.
9. **Datos semilla sin aviso:** no eliminarlos, pero marcarlos como «ejemplo» y ofrecer «Empezar de cero».
10. **La promesa de «notificaciones del teléfono»** si la demo es web y no hay service worker: quitar el botón o explicar que es una demo.

### Del informe (plantilla)
1. **Todo el texto instructivo de la plantilla** («Función», «Componentes clave», ejemplos de acero AISI 1045, etc.). La plantilla se usa como formato, no como contenido.
2. **El «Opcional: Resumen en imágenes»** solo si no se va a diseñar una infografía; si se incluye, debe ser una figura útil, no un adorno.
3. **El «AGRADECIMIENTO»** si no hay financiamiento o apoyo que declarar (es opcional).
4. **El «APÉNDICE»** si el artículo queda en 10 páginas; solo incluir si aporta (instrumentos, consentimiento, matriz de pruebas).
5. **Tablas/figuras de ejemplo** de la plantilla; reemplazarlas por las del proyecto.
6. **Citas de ejemplo**; reemplazarlas por referencias reales IEEE, en orden de aparición.

---

## 7. Qué se debe agregar (priorizado)

### P0 — Sin esto no se puede llamar «100 % funcional»

**Datos y lógica**
- Persistencia local (Room + DataStore) con migraciones.
- Fecha + hora + zona horaria; «Hoy/Mañana/Elegir fecha».
- CRUD completo: crear, leer, **editar**, duplicar, borrar con deshacer, pausar/reactivar.
- Modelo de ocurrencias: `scheduledAt`, `nextOccurrence`, `completedAt`, `status` (`PENDING`, `TAKEN`, `SKIPPED`, `MISSED`, `SNOOZED`), `snoozedUntil`.
- Motor de recurrencia: una vez, diario, lunes–viernes, semanal, intervalo personalizado; cálculo de próxima ocurrencia y reprogramación.
- Historial y estadísticas: adherencia por día/semana, omitidos, atrasados.
- Descripción/dosis/instrucciones; prioridad; crítico; etiqueta de voz.
- Validaciones: título obligatorio, hora válida, fecha no pasada, duración, límite de texto.

**Alarmas y notificaciones**
- `AlarmManager` exacto + `FullScreenIntent` + canal de alta importancia.
- Reprogramación tras reinicio (`BOOT_COMPLETED`), cambio de hora/zona y actualización de la app.
- Permisos: notificaciones, alarmas exactas, batería; guía paso a paso si se deniegan.
- Acciones en la notificación: Hecho, Posponer, Omitir.
- Recuperación de avisos perdidos al abrir.
- Prueba de alarma aislada.
- Sonido con volumen/crecendo, vibración y respeto de «No molestar» con excepción para críticos.

**Accesibilidad**
- Layout que soporte texto al 200 % y pantallas de 320 px sin cortes.
- Foco inicial/trampa/devolución en alarma y hojas modales; `aria-modal`.
- Etiquetas TalkBack/VoiceOver; orden de lectura; anuncios de cambio de pantalla.
- Objetivos táctiles ≥ 48×48 dp (revisar switches y botones pequeños).
- Contraste WCAG 2.2 AA en todos los estados; no depender solo del color.
- Modo oscuro y alto contraste persistentes.
- Pruebas con TalkBack, teclado, zoom y reducción de movimiento.

**Contenido e información**
- Onboarding de 3 pasos: qué hace, permisos, cómo crear el primero.
- Centro de ayuda: «cómo crear», «por qué no suena», «permisos», «privacidad», «qué hacer si me equivoqué».
- «Acerca de»: versión, licencias, contacto, política de privacidad, aviso médico («no sustituye consejo médico»).
- Estados vacíos, de carga, sin conexión y de error con acciones.
- Exportar/importar datos y «borrar todos mis datos».
- Datos de ejemplo claramente etiquetados.

**Voz**
- Parseo con gramática: «a las 8», «8:30 de la mañana», «en 20 minutos», «todos los días», «de lunes a viernes».
- Confirmación antes de guardar; edición del texto y de la hora.
- Fallback manual siempre visible; detección de navegador no compatible.
- Aviso de privacidad del audio; opción de dictado local si es posible.

### P1 — Para un producto sólido
- Modo cuidador/familiar: compartir recordatorios, ver cumplimiento, alerta si no confirma.
- Contacto de emergencia y botón de llamada.
- Inventario de medicamentos y aviso de recompra.
- Calendario semanal/mensual y búsqueda.
- Widget de pantalla de inicio y accesos rápidos.
- Notas de voz, TTS para leer el recordatorio en voz alta.
- Multiperfil (abuelo, abuela, cuidador).
- Idiomas: español/quechua; formatos locales.
- Sincronización offline-first con backend y resolución de conflictos.
- PIN opcional para datos sensibles.
- Modo oscuro automático.

### P2 — Futuro
- Wear OS, Google Assistant, geocercas («al llegar a casa»).
- Integración con FHIR/historia clínica.
- Analítica de adherencia para el cuidador.
- Estudio longitudinal con grupo control.
- Publicación en Play Store y piloto comunitario.

---

## 8. Definición operativa de «100 % funcional»

No usar «100 %» como eslogan. Definirlo como **cobertura verificable de criterios de aceptación**, con evidencia. Propuesta:

| Área | Criterio de aceptación | Evidencia |
|---|---|---|
| CRUD | Crear, ver, editar, duplicar, borrar y deshacer funcionan y persisten tras reiniciar | Matriz de pruebas + video |
| Recurrencia | 30 días simulados: 100 % de ocurrencias correctas para diario, L–V y semanal | Pruebas unitarias + tabla |
| Alarmas | 50 alarmas programadas: 100 % disparan a ±5 s con pantalla apagada, batería y reinicio | Registro de pruebas por dispositivo |
| Avisos perdidos | Al abrir tras 24 h, se muestran los avisos vencidos y su estado | Prueba E2E |
| Voz | 20 comandos: ≥ 90 % de intención correcta; 100 % de posibilidad de corregir | Set de frases + resultados |
| Accesibilidad | 0 hallazgos críticos/serious en axe + revisión manual WCAG 2.2 AA | Informe de auditoría |
| Texto grande | 200 % de texto y 320 px de ancho: 0 cortes, 0 acciones inaccesibles | Capturas y checklist |
| Datos | Exportar/importar y borrar todo funcionan; no se pierde información | Prueba E2E |
| Estabilidad | ≥ 99 % de sesiones sin crash en el piloto | Firebase Crashlytics/ACRA |
| Usabilidad | SUS ≥ 80; éxito de tarea ≥ 90 %; tiempo de creación < 60 s la primera vez | Datos del estudio |

Mientras no existan esas evidencias, el estado es **prototipo**, no aplicación terminada.

---

## 9. Informe según la plantilla Riqchary/IEEE (IMRDC)

### 9.1 Lo que pide la plantilla
La plantilla es un artículo IEEE/Riqchary de **1 a 10 páginas**, con:

- Título en español e inglés.
- Autores, afiliación, ORCID, correo (bloque de 4 autores).
- **RESUMEN** de 150–250 palabras + **máximo 4 palabras clave**.
- **ABSTRACT** en inglés + keywords.
- **INTRODUCCIÓN** (10–15 % del texto): contexto, antecedentes, problema/vacío, justificación, hipótesis y objetivos.
- **MÉTODOS** (15–25 %): diseño, población y muestra, materiales y equipos, procedimiento, análisis de datos.
- **RESULTADOS** (20–30 %): análisis de datos, verificación de supuestos, resultados descriptivos/inferenciales, tablas y figuras.
- **DISCUSIONES** (20–30 %): interpretación, comparación con estudios previos, implicaciones, limitaciones, trabajo futuro.
- **CONCLUSIONES**: síntesis, respuesta a objetivos, aportes, trabajo futuro.
- **AGRADECIMIENTO** (opcional), **BIOGRAFÍAS** (máx. 90 palabras por autor), **Referencias** IEEE, **APÉNDICE** (opcional).
- Tablas con título arriba; figuras con leyenda abajo; «Fig.» abreviado; referencias numeradas en orden de aparición.

### 9.2 Título propuesto
**Español:** «Mi Recordatorio: aplicación Android accesible para la gestión de recordatorios en adultos mayores de Apurímac»

**Inglés:** «Mi Recordatorio: An Accessible Android Application for Reminder Management in Older Adults»

### 9.3 Estructura narrativa recomendada

| Sección | Qué escribir para este proyecto | Evidencia que se debe generar |
|---|---|---|
| Resumen | Objetivo, metodología, resultados principales (SUS, éxito de tarea, alarmas), conclusión. 150–250 palabras. | Datos finales del estudio |
| Introducción | Envejecimiento poblacional en Perú; enfermedades crónicas y adherencia; uso de smartphones en adultos mayores; barreras visuales, auditivas, cognitivas y de alfabetización digital; apps existentes no accesibles/localizadas; vacío de una app offline, en español, con voz y alarmas confiables; objetivos e hipótesis. | Estadísticas INEI/OMS, revisión de literatura, antecedentes |
| Métodos | Investigación aplicada, enfoque mixto, diseño pre-experimental pre/post; población de adultos mayores y cuidadores; muestreo no probabilístico por conveniencia; materiales (Android Studio, Kotlin, Compose, Room, AlarmManager, Spring Boot, MySQL, Figma, TalkBack, axe); procedimiento en 5 fases; instrumentos (SUS, UEQ-S, éxito/tiempo/errores, entrevistas, heurística, WCAG 2.2 AA); análisis descriptivo, Shapiro-Wilk, Wilcoxon, chi-cuadrado, análisis temático; α = 0.05. | Protocolo, consentimiento, guion, instrumentos |
| Resultados | Requisitos priorizados; arquitectura; pantallas; cobertura funcional; resultados de usabilidad; accesibilidad; confiabilidad de alarmas; adopción/adherencia. | Tablas y figuras reales |
| Discusión | Interpretar SUS/tiempos; comparar con estudios de apps de recordatorios y accesibilidad; implicaciones clínicas/sociales/técnicas; limitaciones (muestra pequeña, corta duración, una región, prototipo, auto-reporte); trabajo futuro. | Literatura comparada |
| Conclusiones | Responder objetivos uno por uno; aportes; siguiente paso (piloto longitudinal, cuidador, quechua, Play Store). | Síntesis |
| Biografías | Formación, trayectoria, membresías, logros, publicaciones, intereses. Máx. 90 palabras. | Datos de autores |
| Referencias | 20–30 referencias IEEE, actuales y verificables. | Gestor bibliográfico |
| Apéndice | Instrumentos, consentimiento, matriz de pruebas, capturas. | Anexos |

### 9.4 Tablas y figuras mínimas
1. **Tabla 1.** Requisitos funcionales y no funcionales priorizados (con trazabilidad).
2. **Tabla 2.** Matriz de pruebas de aceptación (ID, caso, resultado esperado, estado).
3. **Tabla 3.** Resultados de usabilidad (tarea, éxito, tiempo, errores, SUS/UEQ).
4. **Tabla 4.** Hallazgos de accesibilidad por severidad y criterio WCAG.
5. **Tabla 5.** Confiabilidad de alarmas (dispositivo, condición, alarmas, disparadas, perdidas).
6. **Fig. 1.** Arquitectura (Android + Room + alarmas + backend).
7. **Fig. 2.** Flujo de usuario (crear → programar → avisar → registrar).
8. **Fig. 3.** Pantallas principales (Inicio, Nuevo, Recordatorios, Alarma, Ayuda).
9. **Fig. 4.** Resultados (SUS por participante o adherencia semanal).
10. **Fig. 5.** Resumen gráfico opcional.

### 9.5 Distribución de páginas sugerida (10 páginas)
| Parte | Páginas |
|---|---|
| Título, autores, resumen, abstract | 0.8 |
| Introducción | 1.5 |
| Métodos | 2.2 |
| Resultados | 2.8 |
| Discusión | 1.6 |
| Conclusiones | 0.5 |
| Agradecimiento/biografías | 0.4 |
| Referencias | 1.2 |

### 9.6 Referencias: estrategia
No inventar citas. Construir 20–30 referencias reales en IEEE, priorizando 2020–2026, con esta mezcla:

- Envejecimiento y salud en Perú/Latinoamérica (INEI, OMS/OPS, artículos de salud pública).
- Adherencia a medicamentos y recordatorios.
- Accesibilidad móvil y adultos mayores (WCAG 2.2, estudios de usabilidad).
- Diseño de apps para baja alfabetización digital.
- Alarmas confiables en Android (documentación oficial y estudios de fabricantes).
- Voz y procesamiento de lenguaje natural en español.
- Metodología: SUS (Brooke, 1996), ISO 9241-11, ISO/IEC 25010, IEEE 29148.
- Protección de datos: Ley N.° 29733 (Perú).

### 9.7 Ética y datos
- Consentimiento informado (adulto mayor y/o cuidador).
- Anonimización de datos; no incluir nombres, medicamentos ni diagnósticos en el artículo.
- Aprobación de comité de ética si la institución lo exige.
- Declaración de conflicto de interés y financiamiento.
- Aviso de que la app no reemplaza la indicación médica.
- Política de privacidad para voz y datos.

---

## 10. Cronograma sugerido (sin desarrollar todavía)

| Semana | Entregable |
|---|---|
| 1 | Cierre de requisitos, modelo de datos, criterios de aceptación, protocolo de ética |
| 2–3 | MVP Android: persistencia, CRUD, fecha/hora, recurrence engine |
| 4 | Alarmas reales, permisos, reinicio, batería, notificaciones |
| 5 | Accesibilidad, texto grande, foco, TalkBack, modo oscuro, ayuda/contenido |
| 6 | Voz + pruebas internas + matriz de pruebas + auditoría axe/WCAG |
| 7 | Estudio con 15 adultos mayores y 5 expertos; SUS/UEQ; entrevistas |
| 8 | Análisis de datos, figuras, redacción del artículo, revisión y envío |

Ajustar según la fecha real de entrega. Si la entrega es inmediata, el informe solo puede presentar el **prototipo y una evaluación heurística experta**, y debe declarar esa limitación.

---

## 11. Riesgos del proyecto

| Riesgo | Probabilidad | Impacto | Mitigación |
|---|---|---|---|
| Confundir prototipo con producto terminado | Alta | Alto | Definir «100 % funcional» con criterios y evidencia |
| No conseguir adultos mayores para el estudio | Media | Alto | Reclutar por centros de adulto mayor, cuidadores y contactos; plan B con expertos |
| Alarmas bloqueadas por fabricantes | Alta | Alto | Probar en Xiaomi/Huawei/Samsung; guía de batería; canales alternativos |
| Voz depende de red/servicio | Alta | Medio | Fallback manual; prueba offline; modelo local si es viable |
| Layout se rompe con texto grande | Alta | Alto | Diseño responsive y pruebas a 200 % |
| Pérdida de datos | Alta | Alto | Room + respaldo/exportación |
| Sesgo de auto-reporte en adherencia | Media | Medio | Registrar acciones en la app; no solo preguntar |
| Muestra pequeña | Alta | Medio | Declarar limitación; complementar con expertos |
| Plazo insuficiente para implementar + validar + escribir | Alta | Alto | Reducir alcance P0; congelar funciones P2 |

---

## 12. Decisiones que faltan (para la siguiente fase)

1. **Plataforma objetivo:** ¿Android nativo con Kotlin/Compose (recomendado para alarmas reales) o PWA web? La PWA no garantiza alarmas con la app cerrada.
2. **Alcance del MVP:** ¿solo recordatorios personales o también modo cuidador, medicamentos y sincronización?
3. **Validación:** ¿habrá adultos mayores reales o solo expertos? ¿Cuántos y dónde?
4. **Entrega:** ¿fecha límite? ¿Se entrega APK, código, artículo o los tres?
5. **Idioma:** ¿solo español o también quechua?
6. **Datos:** ¿se usarán datos reales de salud? Si sí, consentimiento y Ley 29733.
7. **Marca/institución:** datos de autores, ORCID, afiliación y correo para la plantilla.

---

## Anexo A. Matriz de pruebas de aceptación (propuesta)

| ID | Caso | Resultado esperado |
|---|---|---|
| P-01 | Crear recordatorio con título, categoría, fecha y hora | Se guarda y aparece en la lista |
| P-02 | Cerrar y reabrir la app | El recordatorio sigue ahí |
| P-03 | Editar hora de un recordatorio | Se actualiza la programación |
| P-04 | Borrar y deshacer | Se borra y se recupera |
| P-05 | Recurrencia diaria durante 30 días | 30 ocurrencias, una por día |
| P-06 | Recurrencia L–V | Solo lunes a viernes |
| P-07 | Marcar hecho | Se registra `TAKEN` y se programa la siguiente |
| P-08 | Omitir | Se registra `SKIPPED`, no `TAKEN` |
| P-09 | Posponer 10 min | Suena a los 10 min y conserva la hora original |
| P-10 | Alarma con pantalla apagada | Suena a la hora ±5 s |
| P-11 | Reiniciar el teléfono | La alarma sigue programada |
| P-12 | Modo ahorro de batería | La alarma suena |
| P-13 | Permiso de notificaciones denegado | La app explica y ofrece alternativa |
| P-14 | Abrir tras 24 h | Muestra avisos vencidos |
| P-15 | Voz: «recuérdame tomar la pastilla a las 8 de la mañana» | Título, hora y categoría correctos |
| P-16 | Voz: «recuérdame comprar 2 kilos de arroz» | No interpreta «2» como hora |
| P-17 | Voz: «todos los días» | Recurrencia diaria |
| P-18 | Texto al 200 % | Sin cortes ni acciones ocultas |
| P-19 | TalkBack en alarma | Anuncia y enfoca «Ya lo hice» |
| P-20 | Exportar/importar | Datos íntegros |
| P-21 | Sin conexión | CRUD y alarmas funcionan |
| P-22 | Cambio de zona horaria | Recalcula correctamente |
| P-23 | Eliminar todos los datos | Confirmación y borrado completo |
| P-24 | Prueba de alarma | No altera recordatorios reales |
| P-25 | 50 alarmas consecutivas | 0 pérdidas |

---

## Anexo B. Checklist de accesibilidad (WCAG 2.2 AA + móvil)

- [ ] Texto ampliable al 200 % sin pérdida de contenido.
- [ ] Contraste ≥ 4.5:1 en texto y ≥ 3:1 en componentes.
- [ ] Objetivos táctiles ≥ 48×48 dp.
- [ ] Foco visible y orden lógico.
- [ ] Foco inicial/trampa/devolución en modales y alarma.
- [ ] Etiquetas accesibles en todos los controles; sin iconos sin nombre.
- [ ] Anuncios de cambio de pantalla y de errores (`aria-live`).
- [ ] No depender solo del color para estados.
- [ ] Soporte de TalkBack/VoiceOver.
- [ ] Respeto de `prefers-reduced-motion`.
- [ ] Sin parpadeos ni animaciones agresivas.
- [ ] Formularios con etiquetas, ayudas y errores claros.
- [ ] Navegación por teclado y botón atrás.
- [ ] Idioma declarado (`lang="es"`).
- [ ] Pruebas en pantalla pequeña, tablet y rotación.

---

## Anexo C. Esqueleto del artículo (para copiar en la plantilla)

1. Título (es/en).
2. Autores, afiliación, ORCID, correo.
3. RESUMEN (150–250 palabras) + 4 palabras clave.
4. ABSTRACT + 4 keywords.
5. INTRODUCCIÓN
   5.1 Contexto
   5.2 Antecedentes
   5.3 Problema y vacío
   5.4 Justificación
   5.5 Objetivos e hipótesis
6. MÉTODOS
   6.1 Diseño
   6.2 Población y muestra
   6.3 Materiales y equipos
   6.4 Procedimiento
   6.5 Análisis de datos
   6.6 Consideraciones éticas
7. RESULTADOS
   7.1 Requisitos y arquitectura
   7.2 Prototipo y pantallas
   7.3 Pruebas funcionales
   7.4 Usabilidad
   7.5 Accesibilidad
   7.6 Confiabilidad de alarmas
8. DISCUSIONES
   8.1 Interpretación
   8.2 Comparación con la literatura
   8.3 Implicaciones
   8.4 Limitaciones
   8.5 Trabajo futuro
9. CONCLUSIONES
10. AGRADECIMIENTO (opcional)
11. BIOGRAFÍAS
12. Referencias
13. APÉNDICE (opcional)

---

**Resumen final:** conservar la dirección visual y la simplicidad del prototipo; corregir primero persistencia, recurrencia, alarmas reales y accesibilidad con texto grande; eliminar duplicados y promesas que la demo no cumple; y no escribir el informe como si el sistema ya estuviera validado. Primero se construye y se mide; después se redacta con datos reales.
