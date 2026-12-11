package al.ahgitdevelopment.municion.ui.i18n

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * JVM-only guard over the Compose resources: Spanish in `values/` (default) and English in `values-en/` must
 * offer the same texts with the same arguments, so an English system never falls back to Spanish.
 */
class StringsParityTest {
    private val spanish = StringsFile.read("values")
    private val english = StringsFile.read("values-en")

    @Test
    fun `AC2 every translatable text has an english version and nothing else`() {
        assertEquals(spanish.translatable.keys.sorted(), english.strings.keys.sorted())
    }

    @Test
    fun `AC2 brands and ids that are not translated live only in values`() {
        assertEquals(emptySet(), english.strings.keys intersect spanish.untranslatable)
    }

    @Test
    fun `AC2 a text takes the same arguments in both languages`() {
        val mismatches =
            spanish.translatable
                .filter { (key, text) -> english.strings[key]?.let { placeholders(it) != placeholders(text) } ?: false }
                .keys
        assertEquals(emptySet(), mismatches)
    }

    @Test
    fun `AC5 every plural exists in both languages`() {
        assertEquals(spanish.plurals.keys.sorted(), english.plurals.keys.sorted())
    }

    @Test
    fun `AC5 every plural has a one and an other form, with the same arguments in both languages`() {
        val problems =
            spanish.plurals.flatMap { (key, forms) ->
                val englishForms = english.plurals[key].orEmpty()
                buildList {
                    listOf("one", "other").forEach { quantity ->
                        if (quantity !in forms) add("$key: no '$quantity' in values")
                        if (quantity !in englishForms) add("$key: no '$quantity' in values-en")
                    }
                    forms.forEach { (quantity, text) ->
                        val other = englishForms[quantity]
                        if (other != null && placeholders(other) != placeholders(text)) add("$key/$quantity: arguments differ")
                    }
                }
            }
        assertEquals(emptyList(), problems)
    }

    @Test
    fun `AC4 the unused keys this change reuses keep the spanish text the screens show today`() {
        val expected =
            mapOf(
                "label_autonomous_community" to "Comunidad autónoma",
                "modelo" to "Modelo",
                "error_enter_age" to "Introduce la edad",
                "error_exceeds_quota" to "Excede el cupo disponible (%1\$d)",
                "compra_saved" to "Compra guardada",
                "error_too_many_attempts" to "Demasiados intentos. Inténtalo más tarde",
                "migration_title" to "Protege tu cuenta",
                "label_price_eur" to "Precio (€)",
            )
        assertEquals(expected, expected.keys.associateWith { spanish.strings[it] })
    }

    @Test
    fun `AC2 the form labels this change reuses say in english what their fields ask for`() {
        val expected =
            mapOf(
                "calibre" to "Caliber",
                "marca" to "Brand",
                "apodo" to "Nickname",
            )
        assertEquals(expected, expected.keys.associateWith { english.strings[it] })
    }

    private fun placeholders(text: String): List<String> =
        PLACEHOLDER
            .findAll(text)
            .map { it.value }
            .sorted()
            .toList()

    /** The texts of one `strings.xml`: plain strings (with their `translatable` flag) and plurals by quantity. */
    private class StringsFile(
        val strings: Map<String, String>,
        val untranslatable: Set<String>,
        val plurals: Map<String, Map<String, String>>,
    ) {
        val translatable: Map<String, String> get() = strings - untranslatable

        companion object {
            fun read(folder: String): StringsFile {
                val file = File(RESOURCES_DIR, "$folder/strings.xml")
                if (!file.isFile) fail("No strings file at ${file.absolutePath}")
                val root =
                    DocumentBuilderFactory
                        .newInstance()
                        .newDocumentBuilder()
                        .parse(file)
                        .documentElement
                val strings = root.children("string").associate { it.getAttribute("name") to it.textContent }
                val untranslatable =
                    root.children("string").filter { it.getAttribute("translatable") == "false" }.map { it.getAttribute("name") }
                val plurals =
                    root.children("plurals").associate { plural ->
                        plural.getAttribute("name") to plural.children("item").associate { it.getAttribute("quantity") to it.textContent }
                    }
                assertTrue(strings.isNotEmpty(), "No strings in ${file.absolutePath}")
                return StringsFile(strings, untranslatable.toSet(), plurals)
            }

            private fun Element.children(tag: String): List<Element> {
                val nodes = getElementsByTagName(tag)
                return (0 until nodes.length).map { nodes.item(it) as Element }.filter { it.parentNode == this }
            }
        }
    }

    private companion object {
        const val RESOURCES_DIR = "src/commonMain/composeResources"
        val PLACEHOLDER = Regex("""%(\d+\$)?[ds]""")
    }
}
