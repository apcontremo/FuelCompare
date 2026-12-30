package com.fuelcompare.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNotesClientTest {

    // FC-039: lectura del JSON con la lista de releases públicas de GitHub.
    @Test
    fun `parsea la lista de releases con tag body url y apk`() {
        val json = """
            [
              {
                "tag_name": "v1.1.1",
                "name": "FuelCompare 1.1.1",
                "body": "## Correcciones\n\n- **Aviso**: prueba.",
                "html_url": "https://github.com/apcontremo/FuelCompare/releases/tag/v1.1.1",
                "assets": [
                  {
                    "name": "fuelcompare-1.1.1.apk",
                    "browser_download_url": "https://github.com/apcontremo/FuelCompare/releases/download/v1.1.1/fuelcompare-1.1.1.apk"
                  }
                ]
              },
              {
                "tag_name": "v1.1",
                "name": "FuelCompare 1.1",
                "body": "- Bluetooth.",
                "html_url": "https://github.com/apcontremo/FuelCompare/releases/tag/v1.1",
                "assets": []
              }
            ]
        """.trimIndent()

        val releases = parseReleases(json)

        assertEquals(listOf("1.1.1", "1.1"), releases.map { it.version })
        assertEquals(
            "https://github.com/apcontremo/FuelCompare/releases/download/v1.1.1/fuelcompare-1.1.1.apk",
            releases[0].apkUrl
        )
        assertNull(releases[1].apkUrl)
    }

    @Test
    fun `ignora prereleases borradores y entradas invalidas`() {
        val json = """
            [
              {"tag_name": "v1.2.0", "prerelease": true, "body": "- Beta."},
              {"tag_name": "v1.1.2", "draft": true, "body": "- Borrador."},
              {"name": "Sin tag", "body": "- Nada."},
              {"tag_name": 123, "body": "- Número."},
              "texto",
              {"tag_name": "v1.1.1", "body": "- Estable."}
            ]
        """.trimIndent()

        val releases = parseReleases(json)

        assertEquals(listOf("1.1.1"), releases.map { it.version })
    }

    @Test
    fun `elige el primer asset apk aunque haya otros ficheros`() {
        val json = """
            [
              {
                "tag_name": "v1.2.0",
                "assets": [
                  {"name": "notes.txt", "browser_download_url": "https://example.com/notes.txt"},
                  {"name": "fuelcompare-1.2.0.APK", "browser_download_url": "https://example.com/fuelcompare-1.2.0.apk"}
                ]
              }
            ]
        """.trimIndent()

        assertEquals("https://example.com/fuelcompare-1.2.0.apk", parseReleases(json).first().apkUrl)
    }

    @Test
    fun `parsea notas de usuario localizadas y las asocia a su version`() {
        val notesJson = """
            {
              "releases": [
                {
                  "version": "v1.1.1",
                  "notes": {
                    "es": ["Novedad en español.", "Otra novedad."],
                    "en": ["News in English."]
                  }
                },
                {"version": "1.1", "notes": {"es": []}}
              ]
            }
        """.trimIndent()

        val notes = parseLocalizedReleaseNotes(notesJson)

        assertEquals(
            mapOf(
                "es" to listOf("Novedad en español.", "Otra novedad."),
                "en" to listOf("News in English.")
            ),
            notes["1.1.1"]
        )
        assertNull(notes["1.1"])

        val releases = parseReleases("""[{"tag_name":"v1.1.1"}]""", notes)
        assertEquals(
            listOf("Novedad en español.", "Otra novedad."),
            releases.single().localizedNotes["es"]
        )
        assertTrue(parseLocalizedReleaseNotes("no es json").isEmpty())
    }

    @Test
    fun `tolera campos opcionales ausentes y json invalido`() {
        val releases = parseReleases("""[{"tag_name":"1.2.0","name":null}]""")
        assertEquals(1, releases.size)
        assertEquals("1.2.0", releases.first().version)
        assertNull(releases.first().apkUrl)
        assertTrue(releases.first().localizedNotes.isEmpty())

        assertTrue(parseReleases("no es json").isEmpty())
        assertTrue(parseReleases("""{"tag_name":"1.2.0"}""").isEmpty())
        assertTrue(parseReleases("[]").isEmpty())
    }
}
