package com.mirecordatorio.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.net.URI
import java.time.LocalDate

/** Una recomendación breve publicada por una fuente oficial, con respaldo offline. */
data class DailyRecommendation(
    val title: String,
    val text: String,
    val sourceName: String,
    val sourceUrl: String,
    val updatedAtMillis: Long,
    val fromInternet: Boolean
)

/**
 * Lee extractos acotados de páginas oficiales del MINSA/INS y conserva el
 * resultado localmente. Si no hay conexión (o la fuente falla), mantiene la
 * última recomendación descargada o presenta la guía local incluida.
 * Solo consulta URLs oficiales permitidas; no procesa texto de usuarios.
 */
class RecommendationRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _current = MutableStateFlow(loadCached() ?: localForToday())
    val current: StateFlow<DailyRecommendation> = _current.asStateFlow()

    suspend fun refreshIfNeeded(force: Boolean = false) {
        val cached = _current.value
        val feed = feedForToday()
        val age = System.currentTimeMillis() - cached.updatedAtMillis
        if (!force && cached.title == feed.title && cached.updatedAtMillis > 0L && age in 0..MAX_CACHE_AGE) return
        val online = withContext(Dispatchers.IO) {
            runCatching { fetch(feed) }.getOrNull()
        }
        if (online != null) {
            save(online)
            _current.value = online
        } else if (cached.updatedAtMillis > 0L || cached.title == feed.title) {
            // La recomendación local anterior es válida si la red está ausente.
            _current.value = cached
        } else {
            _current.value = localForToday()
        }
    }

    private suspend fun fetch(feed: Feed): DailyRecommendation {
        val document = Jsoup.connect(feed.url)
            .userAgent("MiRecordatorio/1.1 (educational accessibility app)")
            .timeout(8_000)
            .followRedirects(true)
            .get()
        val host = runCatching { URI(document.location()).host.orEmpty().lowercase() }.getOrDefault("")
        require(host == "gob.pe" || host.endsWith(".gob.pe")) { "Fuente no oficial" }

        val textNodes = document.select("main p, main li, article p, article li, #main p, #main li")
            .map { it.text().replace(Regex("\\s+"), " ").trim() }
            .filter { it.length >= 40 }
        val selected = feed.matcher(textNodes)
            ?: throw IllegalStateException("No se encontró una recomendación legible")
        val excerpt = selected
            .split(Regex("(?<=[.!?])\\s+"))
            .take(2)
            .joinToString(" ")
            .take(280)
            .trim()
        require(excerpt.length >= 35)

        return DailyRecommendation(
            title = feed.title,
            text = excerpt,
            sourceName = feed.source,
            sourceUrl = feed.url,
            updatedAtMillis = System.currentTimeMillis(),
            fromInternet = true
        )
    }

    private fun save(item: DailyRecommendation) {
        prefs.edit()
            .putString(KEY_TITLE, item.title)
            .putString(KEY_TEXT, item.text)
            .putString(KEY_SOURCE, item.sourceName)
            .putString(KEY_URL, item.sourceUrl)
            .putLong(KEY_UPDATED_AT, item.updatedAtMillis)
            .apply()
    }

    private fun loadCached(): DailyRecommendation? {
        val text = prefs.getString(KEY_TEXT, null)?.takeIf { it.isNotBlank() } ?: return null
        val title = prefs.getString(KEY_TITLE, null) ?: return null
        return DailyRecommendation(
            title = title,
            text = text,
            sourceName = prefs.getString(KEY_SOURCE, "MINSA / INS") ?: "MINSA / INS",
            sourceUrl = prefs.getString(KEY_URL, FEEDS.first().url) ?: FEEDS.first().url,
            updatedAtMillis = prefs.getLong(KEY_UPDATED_AT, 0L),
            fromInternet = false
        )
    }

    private fun localForToday(): DailyRecommendation {
        val feed = feedForToday()
        return DailyRecommendation(
            title = feed.title,
            text = feed.offlineText,
            sourceName = feed.source,
            sourceUrl = feed.url,
            updatedAtMillis = 0L,
            fromInternet = false
        )
    }

    private fun feedForToday(): Feed {
        val index = Math.floorMod(LocalDate.now().toEpochDay(), FEEDS.size.toLong()).toInt()
        return FEEDS[index]
    }

    private data class Feed(
        val title: String,
        val source: String,
        val url: String,
        val offlineText: String,
        val matcher: (List<String>) -> String?
    )

    companion object {
        private const val PREFS = "mi_recordatorio_recommendations"
        private const val KEY_TITLE = "title"
        private const val KEY_TEXT = "text"
        private const val KEY_SOURCE = "source"
        private const val KEY_URL = "url"
        private const val KEY_UPDATED_AT = "updated_at"
        private const val MAX_CACHE_AGE = 24 * 60 * 60 * 1000L

        private val FEEDS = listOf(
            Feed(
                title = "Alimentación e hidratación",
                source = "Instituto Nacional de Salud del Perú",
                url = "https://www.gob.pe/institucion/ins/noticias/1434929-dia-nacional-del-adulto-mayor-ins-recomienda-reforzar-alimentacion-e-hidratacion",
                offlineText = "El INS recomienda una alimentación variada con frutas, verduras y proteínas. Adapte los alimentos y líquidos a sus indicaciones de salud.",
                matcher = { paragraphs ->
                    paragraphs.firstOrNull {
                        it.contains("frutas, verduras, proteínas", ignoreCase = true) ||
                            it.contains("Mantener una adecuada alimentación e hidratación", ignoreCase = true)
                    }
                }
            ),
            Feed(
                title = "Movimiento a su ritmo",
                source = "Ministerio de Salud del Perú",
                url = "https://www.gob.pe/institucion/minsa/noticias/1411145-minsa-caminar-30-minutos-al-dia-protege-la-salud-de-los-adultos-mayores",
                offlineText = "El MINSA aconseja empezar con distancias cortas y avanzar poco a poco. Adapte el movimiento a su estado de salud y deténgase si siente malestar.",
                matcher = { paragraphs ->
                    paragraphs.firstOrNull {
                        it.contains("Iniciar con distancias cortas", ignoreCase = true) ||
                            it.contains("actividad física aproximadamente", ignoreCase = true)
                    }
                }
            )
        )
    }
}
