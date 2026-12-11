package al.ahgitdevelopment.municion.ui.i18n

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * JVM-only guard: no visible text is written in the common UI code. A text goes to `composeResources`; a literal
 * that is not shown (a URL, a brand, a log message) carries `// i18n-ignore: reason` on its line. Previews are free:
 * each file is read up to its first `@Preview`.
 */
class UiLiteralsTest {
    @Test
    fun `AC1 no visible text is written in the common ui code outside previews`() {
        val files =
            File(SOURCES_DIR)
                .walkTopDown()
                .filter { it.isFile && it.extension == "kt" && "/ui/" in it.invariantSeparatorsPath }
                .toList()
        assertTrue(files.isNotEmpty(), "No Kotlin files under ${File(SOURCES_DIR).absolutePath}/**/ui")

        val found =
            files.sorted().flatMap { file ->
                file.readLines().takeWhile { "@Preview" !in it }.mapIndexedNotNull { index, line ->
                    textsIn(line).takeIf { it.isNotEmpty() }?.let { "${file.invariantSeparatorsPath}:${index + 1} $it" }
                }
            }
        assertEquals(emptyList(), found, "Move these texts to composeResources or mark the line with // i18n-ignore: reason")
    }

    @Test
    fun `AC1 the check tells visible texts from keys, ids and marked lines`() {
        assertEquals(listOf("Foto"), textsIn("""label: String = "Foto","""))
        assertEquals(listOf("OK"), textsIn("""{ Text("OK") }"""))
        assertEquals(listOf(" uds."), textsIn("""Text("${'$'}{compra.unidades} uds.")"""))
        assertEquals(listOf("Licencia Tipo "), textsIn("""getOrElse(tipo) { "Licencia Tipo ${'$'}tipo" }"""))
        assertEquals(listOf("Añadir guía"), textsIn("""AddFAB(onAddGuia, "Añadir guía")"""))
        assertEquals(emptyList(), textsIn("""item(key = "data_quality_banner") {"""))
        assertEquals(emptyList(), textsIn("""providerId = "google.com","""))
        assertEquals(emptyList(), textsIn("""val url = "https://example.com/Policy" // i18n-ignore: URL"""))
        assertEquals(emptyList(), textsIn("""// Text("Comentario")"""))
        assertEquals(emptyList(), textsIn("""    * "Licencia Tipo" in KDoc"""))
    }

    /** The literals of [line] that look like text a person reads, without their template parts. */
    private fun textsIn(line: String): List<String> {
        val code = line.trim()
        if (code.startsWith("//") || code.startsWith("*") || code.startsWith("/*")) return emptyList()
        if (IGNORE_MARK in line || "\"\"\"" in line) return emptyList()
        return LITERAL
            .findAll(withoutTemplates(line))
            .map { it.groupValues[1].replace(SIMPLE_TEMPLATE, "").replace(ESCAPE, "") }
            .filter { it.any(Char::isLetter) && (' ' in it || it.any(Char::isUpperCase) || it.any { c -> c.isLetter() && c.code > 127 }) }
            .toList()
    }

    /** [line] with every `${…}` removed, nested braces included, so a quote inside one does not split the literal. */
    private fun withoutTemplates(line: String): String =
        buildString {
            var i = 0
            while (i < line.length) {
                if (line.startsWith("\${", i)) {
                    i++ // the '$'; the loop below consumes the braces
                    var depth = 0
                    do {
                        when (line[i]) {
                            '{' -> depth++
                            '}' -> depth--
                        }
                        i++
                    } while (i < line.length && depth > 0)
                } else {
                    append(line[i++])
                }
            }
        }

    private companion object {
        const val SOURCES_DIR = "src/commonMain/kotlin"
        const val IGNORE_MARK = "// i18n-ignore"
        val LITERAL = Regex(""""((?:[^"\\]|\\.)*)"""")
        val SIMPLE_TEMPLATE = Regex("""\$[A-Za-z_][A-Za-z0-9_]*""")
        val ESCAPE = Regex("""\\.""")
    }
}
