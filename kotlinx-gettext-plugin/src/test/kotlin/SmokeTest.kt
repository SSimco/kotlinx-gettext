/*
 * Copyright 2022 Victor Kropp
 * Modifications copyright 2026 SSimco
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.ssimco.kotlinx.gettext

import com.tschuchort.compiletesting.JvmCompilationResult
import com.tschuchort.compiletesting.KotlinCompilation
import com.tschuchort.compiletesting.PluginOption
import com.tschuchort.compiletesting.SourceFile
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import java.io.File
import kotlin.test.assertEquals

@OptIn(ExperimentalCompilerApi::class)
class SmokeTest {
    @Test
    fun smoke() {
        val result = compile(
            SourceFile.kotlin(
                "main.kt", """
fun main() {
  println("Hello, World!")
}
"""
            )
        )
        assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)
    }

    @Test
    fun tr() {
        val result = compile(
            SourceFile.kotlin(
                "main.kt", """
fun main() {
  tr("Hello, World!")
}
fun tr(text: String) {}
"""
            )
        )
        assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)
    }

    @Test
    fun stringLiteral() {
        val result = compile(
            SourceFile.kotlin(
                "main.kt", """
fun main() {
  tr(""" + "\"\"\"Hello, World!\"\"\"" + """)
}
fun tr(text: String) {}
"""
            )
        )
        assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

        val potFile = File(result.outputDirectory.parentFile, "i18n.pot").readText()
        assertEquals("$DEFAULT_POT_HEADER\n\n#: main.kt:2\nmsgid \"Hello, World!\"\nmsgstr \"\"\n", potFile)
    }

    @Test
    fun `custom keyword`() {
        val result = compile(
            SourceFile.kotlin(
                "main.kt", """
fun main() {
  custom("Hello, World!")
}
fun custom(text: String) {}
"""
            ),
            defaultKeywords = listOf("custom")
        )
        assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)
    }

    @Test
    fun context() {
        val result = compile(
            SourceFile.kotlin(
                "main.kt", """
fun main() {
  trc("context", "Hello, World!")
}
fun trc(ctx: String, text: String) {}
"""
            ),
            defaultKeywords = listOf("trc:1c,2")
        )
        assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)
    }

    @Test
    fun nestedCalls() {
        val result = compile(SourceFile.kotlin("main.kt", """
    fun main() {
      tr("Outer", tr("Inner"))
    }
    fun tr(text: String, arg: String = ""): String = text
            """.trimIndent()
            )
        )

        assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

        val potFile = File(result.outputDirectory.parentFile, "i18n.pot").readText()
        assertEquals(
            "$DEFAULT_POT_HEADER\n\n#: main.kt:2\nmsgid \"Inner\"\nmsgstr \"\"\n\n#: main.kt:2\nmsgid \"Outer\"\nmsgstr \"\"\n",
            potFile
        )
    }

    @Test
    fun memberCallWithPlural() {
        val result = compile(
            SourceFile.kotlin("main.kt", """
    class I18n {
      fun trn(text: String, plural: String, n: Int): String = text
    }
    fun main() {
      I18n().trn("One file", "Many files", 2)
    }
            """.trimIndent()
            ),
            defaultKeywords = listOf("trn:1,2")
        )

        assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

        val potFile = File(result.outputDirectory.parentFile, "i18n.pot").readText()
        assertEquals(
            "$DEFAULT_POT_HEADER\n\n#: main.kt:5\nmsgid \"One file\"\nmsgid_plural \"Many files\"\nmsgstr[0] \"\"\nmsgstr[1] \"\"\n",
            potFile
        )
    }

    @Test
    fun stringWithQuotes() {
        val result = compile(SourceFile.kotlin("main.kt", """
    fun main() {
      tr("Hello, \"World\"!")
    }
    fun tr(text: String) {}
            """.trimIndent()
            )
        )

        assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

        val potFile = File(result.outputDirectory.parentFile, "i18n.pot").readText()
        assertEquals("$DEFAULT_POT_HEADER\n\n#: main.kt:2\nmsgid \"Hello, \\\"World\\\"!\"\nmsgstr \"\"\n", potFile)
    }

    @Test
    fun stringWithNewline() {
        val result = compile(SourceFile.kotlin("main.kt", """
    fun main() {
      tr("Hello,\n\"World\"!")
    }
    fun tr(text: String) {}
            """.trimIndent()
            )
        )

        assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

        val potFile = File(result.outputDirectory.parentFile, "i18n.pot").readText()
        assertEquals("$DEFAULT_POT_HEADER\n\n#: main.kt:2\nmsgid \"\"\n\"Hello,\\n\"\n\"\\\"World\\\"!\"\nmsgstr \"\"\n", potFile)
    }

    @Test
    fun stringWithBackslashAndTab() {
        val result = compile(SourceFile.kotlin("main.kt", """
    fun main() {
      tr("C:\\new\tpath")
    }
    fun tr(text: String) {}
            """.trimIndent()
            )
        )

        assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

        val potFile = File(result.outputDirectory.parentFile, "i18n.pot").readText()
        assertEquals("$DEFAULT_POT_HEADER\n\n#: main.kt:2\nmsgid \"C:\\\\new\\tpath\"\nmsgstr \"\"\n", potFile)
    }

    @Test
    fun omitHeader() {
        val result = compile(SourceFile.kotlin("main.kt", """
    fun main() {
      tr("Hello, World!")
    }
    fun tr(text: String) {}
            """.trimIndent()
            ),
            omitHeader = true
        )

        assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

        val potFile = File(result.outputDirectory.parentFile, "i18n.pot").readText()
        assertEquals("#: main.kt:2\nmsgid \"Hello, World!\"\nmsgstr \"\"\n", potFile)
    }

    @Test
    fun omitHeaderWhenMerging() {
        val potFile = File(createTempDirectory("gettext").toFile(), "i18n.pot")
        try {
            val first = compile(SourceFile.kotlin("first.kt", """
    fun first() {
      tr("First")
    }
    fun tr(text: String) {}
                """.trimIndent()
                ),
                omitHeader = true,
                potFile = potFile
            )
            assertEquals(KotlinCompilation.ExitCode.OK, first.exitCode)

            val second = compile(SourceFile.kotlin("second.kt", """
    fun second() {
      tr("Second")
    }
    fun tr(text: String) {}
                """.trimIndent()
                ),
                omitHeader = true,
                potFile = potFile
            )
            assertEquals(KotlinCompilation.ExitCode.OK, second.exitCode)

            assertEquals(
                "#: first.kt:2\nmsgid \"First\"\nmsgstr \"\"\n\n#: second.kt:2\nmsgid \"Second\"\nmsgstr \"\"\n",
                potFile.readText()
            )
        } finally {
            potFile.parentFile.deleteRecursively()
        }
    }

    /**
     * Compiles [sourceFile] with the gettext plugin.
     * Without [omitHeader], the plugin gets its settings from the registrar constructor.
     * With [omitHeader], the plugin also gets them as command line options,
     * which then include the required `potFile` and `overwrite` options.
     */
    private fun compile(
        vararg sourceFile: SourceFile,
        defaultKeywords: List<String> = listOf("tr"),
        omitHeader: Boolean? = null,
        potFile: File? = null,
    ): JvmCompilationResult {
        return KotlinCompilation().apply {
            sources = sourceFile.toList()
            compilerPluginRegistrars = listOf(GettextCompilerPluginRegistrar(File(workingDir, "i18n.pot").absolutePath, defaultKeywords))
            if (omitHeader != null) {
                commandLineProcessors = listOf(GettextCommandLineProcessor())
                pluginOptions = listOf(
                    PluginOption(KOTLIN_PLUGIN_ID, "potFile", (potFile ?: File(workingDir, "i18n.pot")).absolutePath),
                    PluginOption(KOTLIN_PLUGIN_ID, "overwrite", "false"),
                    PluginOption(KOTLIN_PLUGIN_ID, "omitHeader", omitHeader.toString()),
                )
            }
            inheritClassPath = true
        }.compile()
    }
}