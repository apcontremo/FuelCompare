package com.fuelcompare.domain

// FC-039: detecta una versión más reciente del APK y prepara el aviso de Info
// con las novedades de usuario de las releases posteriores a la instalada.
data class ReleaseNote(
    val version: String,
    val apkUrl: String? = null,
    /** Novedades redactadas para usuarios por idioma (clave ISO 639-1, p. ej. `es`, `en`). */
    val localizedNotes: Map<String, List<String>> = emptyMap()
)

data class UpdateSection(
    val version: String,
    val highlights: List<String>
)

data class UpdateNotice(
    val currentVersion: String,
    val latestVersion: String,
    val sections: List<UpdateSection>,
    val apkUrl: String?
) {
    val highlights: List<String> get() = sections.flatMap { it.highlights }
    val hasUpdate: Boolean get() = isNewerVersion(currentVersion, latestVersion)
}

/** Compara versiones semánticas numéricas; ignora el prefijo `v` y sufijos como `-beta`. */
fun isNewerVersion(currentVersion: String, latestVersion: String): Boolean {
    val current = versionParts(currentVersion)
    val latest = versionParts(latestVersion)
    if (latest.isEmpty()) return false
    val size = maxOf(current.size, latest.size)
    for (index in 0 until size) {
        val currentPart = current.getOrElse(index) { 0 }
        val latestPart = latest.getOrElse(index) { 0 }
        if (latestPart != currentPart) return latestPart > currentPart
    }
    return false
}

fun buildUpdateNotice(
    currentVersion: String,
    releases: List<ReleaseNote>,
    language: String = "es"
): UpdateNotice? {
    val current = cleanVersion(currentVersion) ?: return null
    val sorted = releases
        .mapNotNull { release ->
            val version = cleanVersion(release.version) ?: return@mapNotNull null
            release.copy(version = version)
        }
        .sortedWith { a, b ->
            when {
                a.version == b.version -> 0
                isNewerVersion(b.version, a.version) -> -1
                else -> 1
            }
        }
    if (sorted.isEmpty()) return null
    val newer = sorted.filter { isNewerVersion(current, it.version) }
    val hasUpdate = newer.isNotEmpty()
    // Si hay actualización se listan todas las releases posteriores hasta la
    // última; si ya estamos al día solo se muestran las novedades de la versión
    // instalada, no el historial completo.
    val selected = if (hasUpdate) {
        newer
    } else {
        sorted.filter { release ->
            !isNewerVersion(current, release.version) &&
                !isNewerVersion(release.version, current)
        }
    }
    if (selected.isEmpty()) return null
    val latestPublished = sorted.first()
    val lang = language.lowercase().substringBefore('-')
    val sections = selected.map { release ->
        UpdateSection(
            version = release.version,
            highlights = releaseHighlights(release, lang)
        )
    }.filter { it.highlights.isNotEmpty() }
    return UpdateNotice(
        currentVersion = current,
        latestVersion = if (hasUpdate) newer.first().version else current,
        sections = sections,
        apkUrl = latestPublished.apkUrl?.trim()?.takeIf { it.isNotEmpty() }
    )
}

private fun releaseHighlights(release: ReleaseNote, language: String): List<String> {
    val curated = release.localizedNotes[language]?.takeIf { it.isNotEmpty() }
        ?: release.localizedNotes["es"]?.takeIf { it.isNotEmpty() }
        ?: return emptyList()
    return curated.map { it.trim() }.filter { it.isNotEmpty() }
}

private fun cleanVersion(raw: String?): String? =
    raw?.trim()?.removePrefix("v")?.removePrefix("V")?.takeIf { it.isNotEmpty() }

private fun versionParts(version: String): List<Int> {
    val clean = cleanVersion(version) ?: return emptyList()
    val numeric = clean.substringBefore('-').substringBefore('+')
    return numeric.split('.').map { part ->
        part.takeWhile(Char::isDigit).toIntOrNull() ?: 0
    }
}
