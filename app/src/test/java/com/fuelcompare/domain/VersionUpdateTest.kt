package com.fuelcompare.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionUpdateTest {

    // FC-039: detecta versiones más recientes con comparación numérica y prefijo v opcional.
    @Test
    fun `compara versiones semanticas correctamente`() {
        assertTrue(isNewerVersion("1.1.1", "1.1.2"))
        assertTrue(isNewerVersion("1.1.1", "1.2"))
        assertTrue(isNewerVersion("1.1.1", "v1.2.0"))
        assertTrue(isNewerVersion("1.9.9", "1.10.0"))
        assertTrue(isNewerVersion("1.1.1", "1.2.0-beta"))
        assertFalse(isNewerVersion("1.1.1", "1.1.1"))
        assertFalse(isNewerVersion("1.2.0", "v1.1.9"))
        assertFalse(isNewerVersion("1.1", "1.1.0"))
        assertFalse(isNewerVersion("1.1.1", ""))
    }

    private fun release(
        version: String,
        notes: List<String> = listOf("Novedad de $version."),
        apkUrl: String? = "https://github.com/apcontremo/FuelCompare/releases/download/v$version/fuelcompare-$version.apk"
    ) = ReleaseNote(
        version = version,
        apkUrl = apkUrl,
        localizedNotes = mapOf("es" to notes)
    )

    // FC-039: reúne las novedades de todas las releases posteriores a la instalada.
    @Test
    fun `agrega las novedades de todas las versiones intermedias`() {
        val releases = listOf(
            release("1.1.1", listOf("Corrección de Hoy.")),
            release("1.1", listOf("Bluetooth móvil a móvil.")),
            release("1.0", listOf("Transferencia por Wi-Fi."))
        )

        val notice = buildUpdateNotice("1.0", releases)

        assertEquals("1.0", notice?.currentVersion)
        assertEquals("1.1.1", notice?.latestVersion)
        assertEquals(true, notice?.hasUpdate)
        assertEquals(
            listOf(
                UpdateSection("1.1.1", listOf("Corrección de Hoy.")),
                UpdateSection("1.1", listOf("Bluetooth móvil a móvil."))
            ),
            notice?.sections
        )
        assertEquals(
            "https://github.com/apcontremo/FuelCompare/releases/download/v1.1.1/fuelcompare-1.1.1.apk",
            notice?.apkUrl
        )
    }

    @Test
    fun `si hay actualizacion solo incluye versiones posteriores`() {
        val releases = listOf(
            release("1.1.1", listOf("Corrección.")),
            release("1.1", listOf("Bluetooth."))
        )

        val notice = buildUpdateNotice("1.1", releases)

        assertEquals("1.1.1", notice?.latestVersion)
        assertEquals(true, notice?.hasUpdate)
        assertEquals(listOf(UpdateSection("1.1.1", listOf("Corrección."))), notice?.sections)
    }

    @Test
    fun `muestra todas las versiones intermedias hasta la ultima`() {
        val releases = listOf(
            release("1.2", listOf("Novedad 1.2.")),
            release("1.1.1", listOf("Novedad 1.1.1.")),
            release("1.1", listOf("Novedad 1.1.")),
            release("1.0", listOf("Novedad 1.0."))
        )

        val notice = buildUpdateNotice("1.0", releases)

        assertEquals("1.2", notice?.latestVersion)
        assertEquals(true, notice?.hasUpdate)
        assertEquals(
            listOf(
                UpdateSection("1.2", listOf("Novedad 1.2.")),
                UpdateSection("1.1.1", listOf("Novedad 1.1.1.")),
                UpdateSection("1.1", listOf("Novedad 1.1."))
            ),
            notice?.sections
        )
    }

    @Test
    fun `si esta actualizado solo muestra las novedades de su version`() {
        val releases = listOf(
            release("1.1.1", listOf("Corrección.")),
            release("1.1", listOf("Bluetooth.")),
            release("1.0", listOf("Wi-Fi."))
        )

        val notice = buildUpdateNotice("1.1.1", releases)

        assertEquals("1.1.1", notice?.latestVersion)
        assertEquals(false, notice?.hasUpdate)
        assertEquals(
            listOf(UpdateSection("1.1.1", listOf("Corrección."))),
            notice?.sections
        )
        assertNull(buildUpdateNotice("1.1.1", emptyList()))
    }

    @Test
    fun `ignora versiones sin novedades y normaliza prefijos v`() {
        val releases = listOf(
            release("v1.2.0", emptyList()),
            release("v1.1.1", listOf("Nueva función."))
        )

        val notice = buildUpdateNotice("v1.1.0", releases)

        assertEquals("1.1.0", notice?.currentVersion)
        assertEquals("1.2.0", notice?.latestVersion)
        assertEquals(listOf(UpdateSection("1.1.1", listOf("Nueva función."))), notice?.sections)
        assertEquals(
            emptyList<UpdateSection>(),
            buildUpdateNotice("1.0", listOf(release("1.1", emptyList())))?.sections
        )
    }

    // FC-039: las novedades de usuario mandan y se eligen en el idioma de la app.
    @Test
    fun `prioriza las notas de usuario en el idioma de la app y cae a es`() {
        val releases = listOf(
            ReleaseNote(
                version = "1.2",
                localizedNotes = mapOf(
                    "es" to listOf("Novedad en español."),
                    "en" to listOf("News in English.")
                )
            )
        )

        assertEquals(
            listOf("Novedad en español."),
            buildUpdateNotice("1.1", releases, "es")?.sections?.single()?.highlights
        )
        assertEquals(
            listOf("News in English."),
            buildUpdateNotice("1.1", releases, "en-US")?.sections?.single()?.highlights
        )
        assertEquals(
            listOf("Novedad en español."),
            buildUpdateNotice("1.1", releases, "fr")?.sections?.single()?.highlights
        )
    }

    @Test
    fun `sin notas de usuario no inventa novedades tecnicas`() {
        val notice = buildUpdateNotice("1.0", listOf(ReleaseNote(version = "1.1")), "es")

        assertEquals("1.1", notice?.latestVersion)
        assertEquals(emptyList<UpdateSection>(), notice?.sections)
    }
}
