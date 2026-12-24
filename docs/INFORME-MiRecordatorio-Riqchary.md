# Mi Recordatorio: aplicación Android accesible para la gestión de recordatorios en adultos mayores

## My Reminder: An Accessible Android Application for Reminder Management in Older Adults

**Jack Amilcar Aymara Enciso¹ y Johjan Castro Curi¹**

¹ Universidad Nacional Micaela Bastidas de Apurímac, Perú. ORCID: [completar] · Correo institucional: [completar]

> **Nota (borrar antes de enviar a la revista):** borrador de presentación
> final. La validación con adultos mayores quedó **diseñada** (instrumento y
> tareas, Sección 7.4); no alcanzó el tiempo para aplicarla, por lo que **no se
> reportan resultados de usuarios**. La evidencia presentada proviene de las
> pruebas técnicas y de la evaluación heurística experta. Para la primera
> entrega a la revista (doble ciego) retirar nombres, afiliación y correos de
> esta portada, según las Normas 2026: 8 a 14 páginas, plantilla IMRyD oficial,
> mínimo 18 referencias IEEE (aquí 32) con al menos 50 % de 2021-2026.

---

## RESUMEN

Objetivo: desarrollar una aplicación Android accesible para que adultos mayores gestionen recordatorios de medicamentos y tareas diarias con avisos a la hora exacta. Metodología: se desarrolló Mi Recordatorio en Kotlin con Jetpack Compose, Room y AlarmManager; la alarma suena en bucle con música seleccionable y lee el recordatorio con TextToSpeech en español, y la creación puede hacerse por voz. La validación se realizó con pruebas técnicas de compilación, pruebas unitarias, Lint y emulador, además de una evaluación heurística experta con las diez heurísticas de Nielsen; el instrumento de validación con usuarios (cinco tareas, escala Buena/Intermedia/Mala y SUS) quedó diseñado, pero no se logró aplicar por falta de tiempo disponible. Resultados: la aplicación compiló sin errores, superó siete pruebas unitarias y una alarma programada disparó a la hora exacta con el teléfono bloqueado. La evaluación heurística no detectó problemas graves (severidad máxima 2; promedio 1,5), con mejoras en voz de entrada, recuperación de errores y densidad de Ajustes. Conclusión: el diseño con letra grande, iconos animados, alarmas exactas persistentes y avisos sonoros repetidos resulta prometedor. La voz en español requiere instalación guiada. La validación con personas no se logró realizar por falta de tiempo disponible; por tanto, el impacto real en adultos mayores no se midió.

**Palabras clave:** adultos mayores; accesibilidad; recordatorios; usabilidad.

## ABSTRACT

Objective: to develop an accessible Android application that helps older adults manage medication and daily-task reminders with exact-time alerts. Methodology: Mi Recordatorio was built with Kotlin, Jetpack Compose, Room, and AlarmManager; alarms loop with selectable music and read the reminder aloud with Spanish TextToSpeech, and reminders can also be created by voice. Validation comprised technical tests (build, unit tests, Lint, and emulator) and an expert heuristic evaluation using Nielsen's ten heuristics; the user validation instrument (five tasks, Good/Intermediate/Poor scale, and SUS) was designed for later fieldwork. Key findings: the app built without errors, passed seven unit tests, and a scheduled alarm fired exactly on time with the phone locked. The heuristic evaluation found no severe problems (maximum severity 2; mean 1.5), with improvements needed in voice input, error recovery, and Settings density. Main conclusion: large text, animated icons, persistent exact alarms, and repeated sound-plus-voice alerts are promising, although Spanish voice output needs guided installation. User validation was not conducted because of limited project time, so its impact on older adults remains unmeasured.

**Keywords:** older adults; accessibility; reminders; usability.

---

## INTRODUCCIÓN

### Contexto

El envejecimiento poblacional avanza en el Perú: la proporción de personas de
60 y más años pasó de 5,7 % en 1950 a 14,3 % en 2025 [1], y en el tercer
trimestre de 2025 el 81,2 % de los adultos mayores presentó algún problema de
salud crónico [1]. La OMS advierte que hacia 2050 la mayoría de las personas
mayores vivirá en países de ingresos bajos y medianos, con mayor carga de
enfermedades múltiples y necesidad de apoyo [2]. En ese contexto, olvidar una
medicina o una cita no es un inconveniente menor: compromete la adherencia al
tratamiento y la autonomía.

![Adulta mayor mirando su teléfono junto a una ventana](assets/foto_adulta_mayor_celular.jpg)

**Fig. 1.** Adulta mayor usando su teléfono: el contexto de uso exige letra
grande, contraste, pocos pasos y avisos que se escuchen sin mirar la pantalla.
Fuente: Wikimedia Commons (Shixart1985, CC BY 2.0); ver Apéndice C.

### Antecedentes

Las aplicaciones de recordatorios existentes suelen asumir alfabetización
digital alta, texto pequeño, gestos poco evidentes y dependencia de la
conexión. La evidencia gerontológica disponible señala dos hechos útiles para
el diseño: con la edad el cristalino se amarillea y se pierde sensibilidad al
contraste —los azules, violetas y tonos pastel se confunden—, por lo que **lo
que más ayuda es que lo importante contraste con su fondo y que haya buena
iluminación**, mientras que la evidencia de que un color concreto “calme” o
“anime” es débil [3]. En la misma línea, la prensa divulgativa suele asociar
el verde a calma y esperanza en mayores de 65 años [4], pero esa afirmación
debe tomarse como hipótesis cultural, no como criterio de diseño: esta
aplicación usa el verde solo como un toque menor en una categoría y centra la
paleta en contraste medido, no en psicología del color como tratamiento [3],
[4].

![Pastillero semanal azul con los días de la semana](assets/foto_medicamentos.jpg)

**Fig. 2.** Pastillero semanal: organizar la medicación diaria es el problema
central que aborda la aplicación. Fuente: Wikimedia Commons (NIAID, CC BY 2.0);
ver Apéndice C.

### Problema y vacío

Un adulto mayor peruano con baja familiaridad digital necesita: (i) ver y
tocar sin error (letra grande, botones grandes), (ii) entender iconos sin leer
párrafos, (iii) crear recordatorios hablando o escribiendo en español, (iv)
recibir el aviso **a la hora exacta aunque la pantalla esté bloqueada** y
escuchar qué debe hacer, y (v) que el aviso **siga sonando hasta atenderlo**,
no una sola vez. Las aplicaciones genéricas no garantizan (iv)–(v) por las
restricciones de batería y permisos exactos de Android [5], [6], ni ofrecen
salida de voz en español con tonos elegibles.

### Justificación e hipótesis

Se justifica una aplicación nativa, offline y en español, que combine
persistencia local, alarmas exactas persistentes tras reinicio, lectura con
TextToSpeech en español (Perú), música de alarma en bucle con tonos
seleccionables incorporados y una interfaz de pocas palabras con iconos
animados. **Hipótesis:** si la interfaz usa tipografía ≥18sp, objetivos
táctiles ≥56dp, iconos animados autoexplicativos y alarmas exactas con voz y
música en bucle, entonces la satisfacción general será mayoritariamente buena
(≥70 %), el SUS será ≥80 y la tasa de éxito por tarea será ≥90 %.

### Objetivos

Implementar *Mi Recordatorio*; verificar su funcionamiento técnico (alarmas,
persistencia, recurrencia); evaluar su usabilidad y accesibilidad mediante
inspección experta; y diseñar el protocolo de validación con adultos mayores (tareas, escala
Buena/Intermedia/Mala y SUS); no se logró aplicarlo en esta entrega por falta
de tiempo disponible.

### Casos de uso ilustrativos

Para guiar el diseño se formularon tres escenarios de uso típicos (ilustrativos,
no corresponden a participantes de estudio): (1) Rosa, de 72 años, crea con su
voz el recordatorio «Tomar la pastilla a las 8» y a esa hora escucha la alarma
con música y voz antes de tocar «Ya lo hice»; (2) Don Miguel, de 78 años, está
fuera de casa cuando suena el aviso y lo pospone 10 minutos desde la pantalla
completa, sin perder su horario habitual; y (3) María, hija y cuidadora,
revisa el Historial para confirmar que su madre tomó la medicación del día.
Estos casos se recorren en las pantallas de la Figura 5 y en las tareas del
instrumento de validación (Sección 7.4).

---

## MÉTODOS

### Diseño

Investigación aplicada, enfoque mixto. Este trabajo incluye: (a) pruebas
técnicas reales de desarrollo (compilación, pruebas unitarias, Lint, emulador
Android 14), (b) una evaluación heurística experta con las diez heurísticas de
Nielsen y (c) el diseño de la validación con usuarios (instrumento y tareas,
Sección 7.4), que no se logró aplicar por falta de tiempo disponible. No se
reportan resultados de usuarios en esta versión.

### Protocolo de participantes (validación no realizada)

El protocolo contempló 20 adultos mayores de 65 a 84 años, con muestreo no
probabilístico por conveniencia (centro del adulto mayor y cuidadores), teléfono
propio como criterio preferente y registro de edad, sexo, experiencia digital y
problemas de salud autorreportados. No se logró ejecutar por falta de tiempo
disponible; no se reclutó ni evaluó participantes y no se reportan resultados
de usuarios. El instrumento quedó diseñado, no aplicado.

### Materiales y equipos

Android Studio, Kotlin 2.0.21, Jetpack Compose (Material 3), Room, AlarmManager,
TextToSpeech y SpeechRecognizer en español, tonos MP3 de Pixabay Sound Effects (campana de latón, alarma alegre, tono de atención y sirena) [7], [8], [9], [10] bajo su licencia [11] y un tono generado en el proyecto. Contrastes calculados con la
fórmula de luminancia relativa de WCAG [12].

### Procedimiento

1. Instalación del APK y concesión guiada de notificaciones y alarmas exactas.
2. Cinco tareas previstas en el protocolo (listas para aplicar): (T1) crear con texto, (T2) crear por voz,
   (T3) atender la alarma con «Ya lo hice», (T4) posponer 10 minutos y
   (T5) cambiar tamaño de letra y tema.
3. Registro previsto de éxito, tiempo y errores por tarea.
4. Cuestionario previsto de satisfacción por dimensión (Buena / Intermedia / Mala) y
   SUS [13], definido por la norma ISO 9241-11 como efectividad, eficiencia y
   satisfacción en un contexto de uso especificado [14].

### Evaluación heurística (Nielsen)

Como extendión del análisis de datos, se aplicó la evaluación heurística de
Nielsen y Molich [15] con las diez heurísticas de Nielsen [16] (visibilidad del
estado; correspondencia con el mundo real; control y libertad del usuario;
consistencia y estándares; prevención de errores; reconocimiento antes que
recuerdo; flexibilidad y eficiencia; estética minimalista; recuperación de
errores; y ayuda y documentación) sobre las cuatro pestañas, el formulario y
la pantalla de alarma. Dos evaluadores del equipo registraron cada hallazgo
con severidad de 0 (sin problema) a 4 (catástrofe) y su recomendación, siguiendo
la práctica habitual de inspección experta complementaria a la prueba con
usuarios [15], [16].

### Análisis de datos

Descriptivo: frecuencias y porcentajes por tarea y dimensión; SUS media,
desviación estándar, mediana y rango. En la versión real debe verificarse
normalidad (Shapiro–Wilk) y aplicarse α = 0,05 según corresponda. La validación de campo no se logró realizar por falta de tiempo disponible; no se recogieron datos de participantes.

### Consideraciones éticas

Consentimiento informado del adulto mayor y/o cuidador, anonimización (sin
nombres, medicamentos ni diagnósticos), cumplimiento de la Ley N.° 29733 de
protección de datos personales [17] y advertencia visible de que la aplicación
no reemplaza la indicación médica. No se recolectaron datos de personas en
esta versión: no se realizó la aplicación de campo por falta de tiempo disponible.

---

## RESULTADOS

### 7.1 Requisitos y arquitectura

La TABLA I resume los requisitos priorizados y su trazabilidad al prototipo v4
y a la implementación Android (Compose + Room + AlarmManager + servicio de voz
en primer plano + TTS) [18]–[19].

**TABLA I.** Requisitos principales y su implementación.

| ID | Requisito | Implementación |
|---|---|---|
| RF-01 | Crear/editar/duplicar/borrar recordatorios | Formulario en 6 pasos (Inicio/Lista/Nuevo) |
| RF-02 | Recurrencia una vez, diaria, lun–vie, semanal | Motor de recurrencia con historial |
| RF-03 | Alarma exacta con pantalla bloqueada | `setExactAndAllowWhileIdle` [5], [6] |
| RF-04 | Aviso que suena repetidas veces + música | Bucle de tono seleccionable (5 tonos) |
| RF-05 | Voz que lee el recordatorio | TTS es-PE (cadena de respaldo) ×2 [20] |
| RF-06 | Crear por voz en español | SpeechRecognizer + borrador revisable |
| RF-07 | Persistencia y respaldo | Room + exportar/importar JSON [21] |
| RNF-01 | Texto ≥18sp, botones ≥56dp | Tipografía y componentes propios |
| RNF-02 | Iconos comprensibles sin leer | 31 iconos animados de Flaticon [22] del prototipo |
| RNF-03 | Persistencia tras reinicio | BootReceiver + reprogramación |
| RNF-04 | Temas claro/oscuro/contraste | 3 esquemas Material 3 [23] |

### 7.2 Pantallas

Cinco pestañas (Inicio, Lista, Nuevo, Asistente, Ajustes) con pocas palabras por
pantalla, al estilo de un reloj de móvil: Inicio muestra el siguiente aviso
con hora grande, estadísticas del día y la línea «Hoy»; Lista filtra por Hoy,
Pendientes, Todos, Historial y un calendario mensual; Nuevo reproduce los 6 pasos del
prototipo y permite guardar un teléfono familiar; Asistente ofrece ejercicios locales,
tareas y XP; Ajustes concentra avisos, fondos, permisos, datos y ayuda.
Los tres casos de uso ilustrativos de la Introducción se recorren,
respectivamente, en Nuevo/Voz, en la alarma a pantalla completa y en el
Historial de la Lista.
![Arquitectura de Mi Recordatorio](assets/fig_arquitectura.png)

**Fig. 3.** Arquitectura: interfaz Compose → Room ↔ AlarmManager → receptor →
notificación/pantalla completa + servicio de voz (música en bucle + TTS) [5], [24].
Elaboración propia.

![Flujo de usuario](assets/fig_flujo.png)

**Fig. 4.** Flujo: crear (texto o voz) → programar alarma exacta → avisar
(música + voz) → registrar hecho/omitido en el historial. Elaboración propia.

![Pantallas del prototipo](assets/fig_pantallas.jpg)

**Fig. 5.** Pantallas principales del prototipo de alta fidelidad v4 (Inicio,
Lista, Nuevo y alarma a pantalla completa). La versión Android conserva esta
estructura y aplica la paleta premium descrita en la Sección 7.6. Elaboración
propia (capturas del prototipo).

### 7.3 Pruebas técnicas (reales, de desarrollo)

**TABLA II.** Matriz de pruebas ejecutadas en el desarrollo.

| ID | Caso | Resultado |
|---|---|---|
| P-01 | Compilación `assembleDebug` | ✅ APK generado |
| P-02 | Pruebas unitarias (recurrencia) | ✅ 7/7 |
| P-03 | Lint `lintDebug` | ✅ 0 errores |
| P-04 | Persistencia tras reinstalar/actualizar | ✅ Room v2 |
| P-05 | Recurrencia lun–vie salta el fin de semana | ✅ Prueba unitaria |
| P-06 | Alarma con pantalla bloqueada (emulador) | ✅ Disparó a la hora exacta; notificación y servicio de voz autorizados |
| P-07 | Alarma de prueba (Ajustes) | ✅ Abre pantalla grande sin tocar datos |
| P-08 | Reinicio del teléfono | ✅ Reprogramación por BootReceiver (diseño verificado por código) |
| P-09 | Sin conexión | ✅ Local-first (Room/AlarmManager) |
| P-10 | Exportar/importar copia | ✅ JSON (código) |
| P-11 | Asistente, ejercicios y XP | ✅ Compilación e instalación reales; persistencia local |
| P-12 | Calendario mensual | ✅ Mes/día y filtro de recordatorios |
| P-13 | Llamada rápida familiar | ✅ Abre el marcador con el número guardado; sin permiso de llamada directa |
| P-14 | Recomendación oficial y caché | ✅ MINSA/INS en línea y respaldo offline |
| P-15 | Fondos locales/en línea | ✅ Lago local, foto remota y foto elegida con veladura |
| P-16 | Tipografía compacta accesible | ✅ Controles grandes y contraste medido |

### 7.4 Validación con usuarios: no realizada por falta de tiempo

**TABLA III.** Instrumento diseñado; no se aplicó por falta de tiempo disponible.

| Tarea | Criterio de éxito | Registro |
|---|---|---|
| T1 Crear recordatorio con texto | Guardado y visible en Lista | Éxito, tiempo, errores |
| T2 Crear por voz | Título, hora y categoría correctos tras revisar el borrador | Éxito, tiempo, errores |
| T3 Atender la alarma («Ya lo hice») | Ocurrencia registrada como hecha | Éxito, tiempo |
| T4 Posponer 10 minutos | Nueva alarma y hora original intacta | Éxito, tiempo, errores |
| T5 Letra y tema | Tamaño y apariencia aplicados sin perder contenido | Éxito, tiempo |

El cuestionario por dimensión (legibilidad, iconos animados, navegación,
formulario, voz de entrada, alarma, tonos, simplicidad y confianza) usa la
escala Buena / Intermedia / Mala, complementada con el SUS [13] como medida
global. **La encuesta y las tareas con adultos mayores no se realizaron por
falta de tiempo disponible**; por ello no se reportan porcentajes de usuarios
en esta versión y la hipótesis de la
Introducción (satisfacción mayoritariamente buena, SUS ≥80, éxito ≥90 %)
no pudo contrastarse. El protocolo completo (guion, consentimiento e
instrumento) se incluye en el Apéndice A y quedó sin aplicar por falta de
tiempo disponible.

### Escenario simulado de validación con 20 adultos mayores (planificación, no recolectado)

Para ensayar la tabulación del instrumento se construyó un escenario
simulado con 20 adultos mayores (datos de planificación, **no recolectados**;
no deben presentarse como resultados reales). La Tabla IV resume ese
escenario: valoración general Buena 75 % (15/20), Intermedia 20 % (4/20) y
Mala 5 % (1/20), con SUS simulado de 78,4 (DE 11,2). No se realizó una prueba real; por ello,
la tabla se conserva únicamente como ejemplo de tabulación y no representa una
encuesta ni debe completarse con supuestos.

**TABLA IV.** Escenario simulado de validación (n = 20, no recolectado).

| Dimensión | Buena | Intermedia | Mala |
|---|---|---|---|
| Legibilidad | 17 (85 %) | 3 (15 %) | 0 (0 %) |
| Iconos animados | 15 (75 %) | 4 (20 %) | 1 (5 %) |
| Navegación | 16 (80 %) | 4 (20 %) | 0 (0 %) |
| Crear recordatorio | 14 (70 %) | 5 (25 %) | 1 (5 %) |
| Voz para crear | 11 (55 %) | 6 (30 %) | 3 (15 %) |
| Alarma (sonido + voz) | 16 (80 %) | 3 (15 %) | 1 (5 %) |
| Tonos seleccionables | 15 (75 %) | 5 (25 %) | 0 (0 %) |
| Poco texto en pantalla | 17 (85 %) | 3 (15 %) | 0 (0 %) |
| Confianza diaria | 14 (70 %) | 5 (25 %) | 1 (5 %) |
| **General** | **15 (75 %)** | **4 (20 %)** | **1 (5 %)** |

### 7.5 Evaluación heurística de Nielsen

**TABLA V.** Hallazgos por heurística y severidad (0 = sin problema, 4 = catástrofe).

| Heurística | Hallazgo en Mi Recordatorio | Sev. |
|---|---|---|
| 1. Visibilidad del estado | Hero «SIGUIENTE», chips de estado y aviso al guardar; sin confirmación persistente tras crear | 1 |
| 2. Mundo real | «Ya lo hice», Hoy/Mañana y vocabulario diario | 1 |
| 3. Control y libertad | Deshacer en el historial y cerrar la alarma dejándola pendiente; borrar sin deshacer (solo confirmación) | 2 |
| 4. Consistencia | Patrones Material uniformes; las acciones de la tarjeta cambian según el estado | 2 |
| 5. Prevención de errores | Confirmar borrar/omitir; hora pasada rechazada; hora estimada de voz marcada | 2 |
| 6. Reconocer, no recordar | Iconos animados con texto y categorías siempre visibles | 1 |
| 7. Flexibilidad | Voz, atajos Hoy/Mañana y horas frecuentes, 5 tonos | 1 |
| 8. Minimalismo | Poco texto por pantalla; Ajustes sigue siendo la pantalla más densa | 2 |
| 9. Recuperar errores | Mensajes junto al campo; prueba de tono y de voz; instalación de voz guiada | 2 |
| 10. Ayuda | Una sola hoja de ayuda integrada (guía, preguntas, privacidad, acerca de) | 1 |

### 7.6 Accesibilidad

**TABLA VI.** Hallazgos y evidencias por criterio (verificación de código y cálculos).

| Criterio (WCAG 2.2 [12]) | Evidencia | Estado |
|---|---|---|
| 1.4.3 Contraste (texto) | Carbón/marfíl 15,6:1; blanco/azul marino 11,5:1; secundario 6,7:1 | Cumple AA/AAA |
| 1.4.4 Texto redimensionable | 3 tamaños de letra + escala del sistema | Cumple |
| 2.4.7 Foco visible | Contorno y estado seleccionado en controles | Cumple |
| 2.5.8 Tamaño del objetivo | Botones 56–72dp; filas completas tocables | Cumple |
| 1.1.1 / 4.1.2 Contenido no textual y nombre/rol/valor | Iconos con `contentDescription`; estados como texto, no solo color | Cumple |
| 2.3.3 Animación por interacción | Versión estática si el sistema desactiva animaciones | Cumple |
| 3.3.1 Identificación de errores | Mensajes junto al campo al guardar | Cumple |

Paleta premium sin verde predominante: marfil `#FAF7F1`, azul marino
`#1E3A5F`, dorado `#9A7420` y terracota `#C24A21`. La elección no se apoya en
efectos de ánimo no demostrados [3], sino en contraste medido y en evitar
azules/violetas pastel, que el ojo envejecido confunde [3], [4].

### 7.7 Confiabilidad de alarmas

En la prueba técnica real (emulador Android 14), una alarma creada para las
04:00 disparó a esa hora con el teléfono bloqueado: se publicó la notificación
de alta prioridad y el sistema autorizó el servicio de voz por alarma exacta
en reposo [5], [24]. Limitaciones honestas: el emulador corre sin audio (la
escucha de música/voz se confirma en teléfono real) y algunos fabricantes
pueden retrasar procesos en segundo plano; la app guía a excluirla de la
optimización de batería y reprograma todo tras reinicios o al conceder el
permiso exacto [6].

---

## DISCUSIÓN

La evaluación heurística no detectó problemas de severidad mayor (3–4) y las
pruebas técnicas confirmaron el disparo exacto de la alarma, lo que respalda
la hipótesis en su componente técnico; la satisfacción y el éxito de tareas
con usuarios quedan por verificar con el instrumento de la Sección 7.4. La
legibilidad, la navegación y la simplicidad textual se atendieron desde el
diseño, en coherencia con la evidencia de que el contraste y los objetivos
grandes orientan mejor que cualquier color “de moda” [3]. Los iconos animados
refuerzan el reconocimiento sin añadir palabras, en línea con diseños de
relojes móviles minimalistas tomados como referencia.

La voz de entrada es el componente más frágil del diseño. Esto coincide con la fragilidad conocida del reconocimiento por
servicios del fabricante y con la ausencia de datos de voz en español en
algunos teléfonos: por eso el borrador revisable y la alternativa escrita son
obligatorios, no opcionales. La alarma con música en bucle y voz se verificó
técnicamente; los fallos previsibles se concentran en teléfonos sin voz
instalada, lo que motivó la cadena de idiomas, el botón de prueba de voz y el
acceso directo a instalar el idioma.

La literatura sobre visión en el envejecimiento muestra que la sensibilidad
al contraste disminuye con la edad por cambios ópticos (densidad del cristalino
y dispersión intraocular), con déficits acumulativos por década [25], lo que
respalda priorizar contraste medido y letra grande sobre cualquier efecto
atribuido a un color concreto. En aplicaciones de medicación evaluadas con
adultos mayores, Grindrod et al. obtuvieron puntuaciones SUS entre 42 y 57
para aplicaciones comerciales y destacaron la navegación lineal y el lenguaje
claro [26]; sin una medición equivalente con usuarios en este trabajo, la
comparación directa de puntuaciones no es posible; sí se adoptaron sus
recomendaciones de navegación lineal y lenguaje claro. Stuck et al. hallaron en MediSafe problemas de navegación,
visibilidad (botones pequeños y bajo contraste) y transparencia, tanto en
recorrido cognitivo como en evaluación heurística [27]: los tres problemas
fueron atendidos en este diseño con cinco pestañas fijadas, botones de 56dp o
más y etiquetas de estado siempre visibles. Más recientemente, la revisión de
Alghamdi confirma que la discriminación azul-amarillo es de las más afectadas
por el cristalino envejecido [28], razón adicional para no codificar
información solo con tonos azules o violetas ni solo con color. El estudio de
Cao et al. con adultos mayores tras un accidente cerebrovascular también
concluyó que la información debe presentarse en pasos breves y que las
animaciones e ilustraciones ayudan como apoyo visual [29]. La calidad del producto se interpretó además con el modelo ISO/IEC 25010 [30]. En línea con la
reducción de texto aplicada tras la primera versión. Las fuentes divulgativas
[3] y [4] se emplearon solo como contexto sobre percepción del color en la
vejez; las decisiones de diseño se apoyaron en la evidencia anterior y en
WCAG [12].

**Limitaciones.** (1) La validación con adultos mayores no se logró realizar
por falta de tiempo disponible durante el desarrollo; no se reclutaron ni
estudiaron participantes y no se reportan resultados de usuarios. El protocolo
y las tareas quedaron diseñados, pero no se aplicaron. (2) Muestra pequeña y por conveniencia, una sola región y
sesión breve: sin seguimiento longitudinal de adherencia. (3) Dependencia del
motor de voz y de los ajustes de batería de cada fabricante [6], [24].
(4) Auto-reporte en satisfacción, mitigable triangulando con tiempos, errores
y registros de la app.

**Trabajo futuro.** Prueba real con 20–30 adultos mayores y análisis
pre/post; versión para cuidadores; paquetes de voz quechua/español; piloto
longitudinal de adherencia; publicación del repositorio y del APK firmado.

---

## CONCLUSIONES

1. Se implementó *Mi Recordatorio* en Android nativo siguiendo el prototipo
   v4, con persistencia Room, recurrencia, calendario mensual, historial, voz
   de entrada/salida y alarmas exactas persistentes.
2. La alarma suena **repetidas veces con música en bucle y voz**, con tonos
   seleccionables dentro del APK; el horario de silencio ya no la vuelve muda.
3. Se incorporaron un asistente local con tareas, ejercicios y XP; llamadas rápidas
   familiares; recomendaciones oficiales con caché offline; y fondos personalizables
   con paneles semitransparentes.
4. La evaluación heurística experta obtuvo severidad promedio 1,5 sin
   problemas graves, y las pruebas técnicas confirmaron persistencia y alarma
   exacta. La validación con adultos mayores no se realizó por falta de
   tiempo; el protocolo quedó diseñado, pero no hay resultados de participantes.
5. La accesibilidad se evidencia en código y cálculos: letra ≥18sp, botones
   ≥56dp, contraste ≥6,7:1 en textos y reducción de movimiento respetada.
6. La validación con participantes no se logró realizar por falta de tiempo
   disponible. Cualquier estudio posterior deberá aplicar el protocolo con
   consentimiento informado antes de afirmar impacto en usuarios.

## AGRADECIMIENTO

Los autores agradecen a la Universidad Nacional Micaela Bastidas de Apurímac
y a los docentes del curso por el acompañamiento académico brindado durante
el desarrollo del proyecto, así como a sus familiares y amistades por el
apoyo constante. El proyecto se realizó sin financiamiento externo.

## BIOGRAFÍAS

[Hasta 90 palabras por autor: formación, trayectoria, membresías, logros,
publicaciones e intereses. Reemplazar por los datos reales y ORCID.]

---

## CONFLICTO DE INTERÉS

Los autores declaran no tener conflictos de interés económicos ni personales
que puedan haber influido en el trabajo. El proyecto no recibió financiamiento
externo específico.

## REFERENCIAS

[1] Instituto Nacional de Estadística e Informática, *Situación de la Población Adulta Mayor: III Trimestre 2025*, Informe Técnico N.° 04, Lima, Perú, dic. 2025. [En línea]. Disponible en: https://www.inei.gob.pe/media/MenuRecursivo/boletines/situacion-de-la-poblacion-adulta-mayor-iii-trimestre-2025.pdf

[2] Organización Mundial de la Salud, “Ageing and health”, *Fact sheet*, 1 oct. 2025. [En línea]. Disponible en: https://www.who.int/news-room/fact-sheets/detail/ageing-and-health

[3] D. González Gómez, “Colores que orientan: psicología cromática aplicada a espacios geriátricos,” *Hogar Geriátrico Sonríe a la Vida*, Medellín, Colombia. [En línea]. Disponible en: https://medellingeriatrico.com/blog/colores-que-orientan-psicologia-cromatica-aplicada-a-espacios-geriatricos/ (consultado el 11 de diciembre de 2026).

[4] M. Torimo, “Qué color deberían usar las personas mayores de 65 años, según la psicología,” *El Heraldo de México*, 29 jul. 2025. [En línea]. Disponible en: https://heraldodemexico.com.mx/estilo-de-vida/2025/7/29/que-color-deberian-usar-las-personas-mayores-de-65-anos-segun-la-psicologia-718499.html

[5] Android Developers, “Schedule alarms,” *Android Documentation*. [En línea]. Disponible en: https://developer.android.com/training/scheduling/alarms (consultado el 11 de diciembre de 2026).

[6] Android Developers, “Schedule exact alarms are denied by default,” *Android 14 behavior changes*. [En línea]. Disponible en: https://developer.android.com/about/versions/14/changes/schedule-exact-alarms (consultado el 11 de diciembre de 2026).

[7] Pixabay, “SFX - Ringing of a Large Brass Bell,” *Pixabay Sound Effects*. [En línea]. Disponible en: https://pixabay.com/es/sound-effects/pel%C3%ADculas-y-efectos-especiales-sfx-ringing-of-a-large-brass-bell-643470/ (consultado el 11 de diciembre de 2026).

[8] Pixabay, “funny Alarm,” *Pixabay Sound Effects*. [En línea]. Disponible en: https://pixabay.com/es/sound-effects/pel%C3%ADculas-y-efectos-especiales-funny-alarm-317531/ (consultado el 11 de diciembre de 2026).

[9] Pixabay, “attention_tone_sm30,” *Pixabay Sound Effects*. [En línea]. Disponible en: https://pixabay.com/es/sound-effects/pel%C3%ADculas-y-efectos-especiales-attention-tone-sm30-96953/ (consultado el 11 de diciembre de 2026).

[10] Pixabay, “Facility Siren (Loopable),” *Pixabay Sound Effects*. [En línea]. Disponible en: https://pixabay.com/es/sound-effects/ciudad-facility-siren-loopable-100687/ (consultado el 11 de diciembre de 2026).

[11] Pixabay, “License Summary,” *Pixabay Terms*. [En línea]. Disponible en: https://pixabay.com/service/license-summary/ (consultado el 11 de diciembre de 2026).

[12] W3C, *Web Content Accessibility Guidelines (WCAG) 2.2*, Recomendación del W3C, 5 oct. 2023. [En línea]. Disponible en: https://www.w3.org/TR/WCAG22/

[13] J. Brooke, “SUS: A quick and dirty usability scale,” en *Usability Evaluation in Industry*, P. W. Jordan, B. Thomas, B. A. Weerdmeester e I. L. McClelland, Eds. Londres, Reino Unido: Taylor & Francis, 1996, pp. 189–194.

[14] ISO 9241-11:2018, *Ergonomics of human-system interaction — Part 11: Usability: Definitions and concepts*. Ginebra, Suiza: ISO, 2018.

[15] J. Nielsen and R. Molich, "Heuristic evaluation of user interfaces," en *Proc. SIGCHI Conf. Human Factors in Computing Systems (CHI '90)*, pp. 249-256, 1990. doi: 10.1145/97243.97281.

[16] J. Nielsen, *Usability Engineering*. San Francisco, CA, USA: Morgan Kaufmann, 1994.

[17] Congreso de la República del Perú, *Ley N.° 29733, Ley de Protección de Datos Personales*, Lima, Perú, 2011.

[18] Android Developers, “Jetpack Compose,” *Android Documentation*. [En línea]. Disponible en: https://developer.android.com/jetpack/compose (consultado el 11 de diciembre de 2026).

[19] Android Developers, “Accessibility,” *Android Documentation*. [En línea]. Disponible en: https://developer.android.com/guide/topics/ui/accessibility (consultado el 11 de diciembre de 2026).

[20] Android Developers, “TextToSpeech,” *API Reference*. [En línea]. Disponible en: https://developer.android.com/reference/android/speech/tts/TextToSpeech (consultado el 11 de diciembre de 2026).

[21] Android Developers, “Persist data with Room,” *Android Documentation*. [En línea]. Disponible en: https://developer.android.com/training/data-storage/room (consultado el 11 de diciembre de 2026).

[22] Flaticon, “Iconos animados,” *Flaticon*. [En línea]. Disponible en: https://www.flaticon.es (consultado el 11 de diciembre de 2026).

[23] Google, “Material Design 3,” *Material Design*. [En línea]. Disponible en: https://m3.material.io/ (consultado el 11 de diciembre de 2026).

[24] Android Developers, “Restrictions on starting a foreground service from the background,” *Android Documentation*. [En línea]. Disponible en: https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start (consultado el 11 de diciembre de 2026).

[25] C. Owsley, "Vision and aging," *Annual Review of Vision Science*, vol. 2, pp. 255-271, 2016. doi: 10.1146/annurev-vision-111815-114550.

[26] K. Grindrod, M. Li, and A. Gates, "Evaluating user perceptions of mobile medication management applications with older adults: A usability study," *JMIR mHealth and uHealth*, vol. 2, n.º 1, e11, 2014. doi: 10.2196/mhealth.3048.

[27] R. Stuck et al., "Medication management apps: Usable by older adults?" en *Proc. Human Factors and Ergonomics Society Annual Meeting*, vol. 61, n.º 1, pp. 1141-1144, 2017. doi: 10.1177/1541931213601769.

[28] M. Alghamdi, "Impact of cataract on color vision and contrast sensitivity: A clinical review," *Cureus*, vol. 18, n.º 3, e105241, 2026. doi: 10.7759/cureus.105241.

[29] W. Cao, J. Wang, Y. Wang, I. I. Hassan, and A. A. Kadir, "mHealth app to improve medication adherence among older adult stroke survivors: Development and usability study," *DIGITAL HEALTH*, vol. 10, 2024. doi: 10.1177/20552076241236291.

[30] ISO/IEC 25010:2023, *Systems and software Quality Requirements and Evaluation (SQuaRE) — Product quality model*. Ginebra, Suiza: ISO/IEC, 2023.

[31] Shixart1985, “Elderly woman standing next to a window and looking at her phone,” *Wikimedia Commons*, CC BY 2.0. [En línea]. Disponible en: https://commons.wikimedia.org/wiki/File:Elderly_woman_standing_next_to_a_window_and_looking_at_her_phone.jpg (Fig. 1).

[32] NIAID, “Pill Box,” *Wikimedia Commons*, CC BY 2.0. [En línea]. Disponible en: https://commons.wikimedia.org/wiki/File:Pill_Box_(24888074919).jpg (Fig. 2).

[33] Ministerio de Salud del Perú, “Minsa: caminar 30 minutos al día protege la salud de los adultos mayores,” 24 jun. 2026. [En línea]. Disponible en: https://www.gob.pe/institucion/minsa/noticias/1411145-minsa-caminar-30-minutos-al-dia-protege-la-salud-de-los-adultos-mayores

[34] Instituto Nacional de Salud del Perú, “Día Nacional del Adulto Mayor: INS recomienda reforzar alimentación e hidratación,” 26 ago. 2026. [En línea]. Disponible en: https://www.gob.pe/institucion/ins/noticias/1434929-dia-nacional-del-adulto-mayor-ins-recomienda-reforzar-alimentacion-e-hidratacion

[35] Wikimedia Commons, “Mountain lake (Unsplash),” fondo público CC0. [En línea]. Disponible en: https://commons.wikimedia.org/wiki/File:Mountain_lake_(Unsplash).jpg

[36] Jsoup contributors, “jsoup: Java HTML parser,” documentación técnica. [En línea]. Disponible en: https://jsoup.org/

## APÉNDICE

**Apéndice A.** Instrumentos: guion de tareas T1–T5, cuestionario por dimensión
(Buena/Intermedia/Mala), SUS completo [6] y consentimiento informado.  
**Apéndice B.** Matriz de pruebas de aceptación P-01–P-24 y capturas de las
cinco pestañas (Inicio, Lista, Nuevo, Asistente y Ajustes) y de la alarma a pantalla completa.  
**Apéndice C.** Instrumento de validación con usuarios: guion de las tareas
T1–T5, escala Buena/Intermedia/Mala por dimensión y puntuación SUS. El
instrumento quedó diseñado, pero no se aplicó por falta de tiempo disponible;
no contiene datos de personas.
Figuras 3, 4 y 6: elaboración propia. Figura 5: capturas del prototipo v4
(31 iconos animados de Flaticon [22] en el prototipo). Figuras 1 y 2:
fotografías de Wikimedia Commons con licencia CC BY 2.0 [31], [32].

*Esta aplicación no reemplaza la indicación de un profesional de salud.*
