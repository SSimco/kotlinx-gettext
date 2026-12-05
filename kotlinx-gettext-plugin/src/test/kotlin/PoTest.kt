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

import kotlin.test.Test
import java.io.ByteArrayOutputStream
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PoTest {
    @Test
    fun `write empty`() {
        val out = ByteArrayOutputStream()
        PoFile(emptyList(), empty).write(out)
        assertEquals("msgid \"\"\nmsgstr \"\"\n\n", out.toString())
    }

    @Test
    fun `write default`() {
        val out = ByteArrayOutputStream()
        PoFile(emptyList()).write(out)
        assertEquals("$DEFAULT_POT_HEADER\n", out.toString())
    }

    @Test
    fun `write single entry`() {
        val out = ByteArrayOutputStream()
        PoFile(listOf(PoEntry(emptyList(), emptyList(), emptyList(), null, emptyList(), null, "message-id", null, emptyList()))).write(out)
        assertEquals("$DEFAULT_POT_HEADER\n\nmsgid \"message-id\"\nmsgstr \"\"\n", out.toString())
    }

    @Test
    fun `write without header and no entries`() {
        val out = ByteArrayOutputStream()
        PoFile(emptyList()).write(out, includeHeader = false)
        assertEquals("", out.toString())
    }

    @Test
    fun `write without header and single entry`() {
        val out = ByteArrayOutputStream()
        PoFile(listOf(entry("message-id"))).write(out, includeHeader = false)
        assertEquals("msgid \"message-id\"\nmsgstr \"\"\n", out.toString())
    }

    @Test
    fun `write without header and two entries`() {
        val out = ByteArrayOutputStream()
        PoFile(listOf(entry("first"), entry("second"))).write(out, includeHeader = false)
        assertEquals("msgid \"first\"\nmsgstr \"\"\n\nmsgid \"second\"\nmsgstr \"\"\n", out.toString())
    }

    @Test
    fun `update header-less file without header`() {
        val s = "#: a.kt:1\nmsgid \"message-id\"\nmsgstr \"\"\n"
        val updated = PoFile.read(s.byteInputStream()).update(
            listOf(
                entry("message-id", references = listOf("b.kt:2")),
                entry("new-id", references = listOf("c.kt:3")),
            )
        )
        val out = ByteArrayOutputStream()
        updated.write(out, includeHeader = false)

        assertEquals(
            "#: a.kt:1\n#: b.kt:2\nmsgid \"message-id\"\nmsgstr \"\"\n\n#: c.kt:3\nmsgid \"new-id\"\nmsgstr \"\"\n",
            out.toString()
        )
    }

    @Test
    fun `update drops existing header when written without header`() {
        val updated = PoFile.read(multilineHeader.byteInputStream()).update(listOf(entry("message-id", references = listOf("main.kt:2"))))
        val out = ByteArrayOutputStream()
        updated.write(out, includeHeader = false)

        assertEquals("#: main.kt:2\nmsgid \"message-id\"\nmsgstr \"\"\n", out.toString())
    }

    @Test
    fun `read simple entry`() {
        val s = "$DEFAULT_POT_HEADER\n\nmsgid \"message-id\"\nmsgstr \"\"\n"
        val po = PoFile.read(s.byteInputStream())

        assertEquals("", po.header.text)
        assertEquals(1, po.header.cases.size)
        assertEquals(DEFAULT_POT_HEADER.cases[0], po.header.cases[0])
        assertEquals(1, po.entries.size)
        assertEquals("message-id", po.entries[0].text)
        assertEquals(1, po.entries[0].cases.size)
        assertEquals("", po.entries[0].cases[0])
    }

    @Test
    fun `read simple entry with excess whitespace`() {
        val s = "$DEFAULT_POT_HEADER\n\nmsgid   \"message-id\"\nmsgstr  \"\"\n"
        val po = PoFile.read(s.byteInputStream())

        assertEquals("", po.header.text)
        assertEquals(1, po.header.cases.size)
        assertEquals(DEFAULT_POT_HEADER.cases[0], po.header.cases[0])
        assertEquals(1, po.entries.size)
        assertEquals("message-id", po.entries[0].text)
        assertEquals(1, po.entries[0].cases.size)
        assertEquals("", po.entries[0].cases[0])
    }

    @Test
    fun `read quoted entry`() {
        val s = "$DEFAULT_POT_HEADER\n\nmsgid \"message-id\"\nmsgstr \"Hello \\\"World\\\"!\"\n"
        val po = PoFile.read(s.byteInputStream())

        assertEquals("", po.header.text)
        assertEquals(1, po.header.cases.size)
        assertEquals(1, po.entries.size)
        assertEquals(DEFAULT_POT_HEADER.cases[0], po.header.cases[0])
        assertEquals("message-id", po.entries[0].text)
        assertEquals(1, po.entries[0].cases.size)
        assertEquals("Hello \"World\"!", po.entries[0].cases[0])
    }

    @Test
    fun `write quoted entry`() {
        val out = ByteArrayOutputStream()
        PoFile(listOf(PoEntry(emptyList(), emptyList(), emptyList(), null, emptyList(), null, "message-id", null, listOf("Hello \"World\"!")))).write(out)
        assertEquals("$DEFAULT_POT_HEADER\n\nmsgid \"message-id\"\nmsgstr \"Hello \\\"World\\\"!\"\n", out.toString())
    }

    @Test
    fun `read entry with newline`() {
        val s = "$DEFAULT_POT_HEADER\n\nmsgid \"message-id\"\nmsgstr \"Hello\\n\\\"World\\\"!\"\n"
        val po = PoFile.read(s.byteInputStream())

        assertEquals("", po.header.text)
        assertEquals(1, po.header.cases.size)
        assertEquals(DEFAULT_POT_HEADER.cases[0], po.header.cases[0])
        assertEquals(1, po.entries.size)
        assertEquals("message-id", po.entries[0].text)
        assertEquals(1, po.entries[0].cases.size)
        assertEquals("Hello\n\"World\"!", po.entries[0].cases[0])
    }

    @Test
    fun `write entry with newline`() {
        val out = ByteArrayOutputStream()
        PoFile(listOf(PoEntry(emptyList(), emptyList(), emptyList(), null, emptyList(), null, "message-id", null, listOf("Hello\n\"World\"!")))).write(out)
        assertEquals("$DEFAULT_POT_HEADER\n\nmsgid \"message-id\"\nmsgstr \"\"\n\"Hello\\n\"\n\"\\\"World\\\"!\"\n", out.toString())
    }

    @Test
    fun `write entry with trailing newline on one line`() {
        val out = ByteArrayOutputStream()
        PoFile(listOf(PoEntry(emptyList(), emptyList(), emptyList(), null, emptyList(), null, "Hello\n", null, emptyList()))).write(out)
        assertEquals("$DEFAULT_POT_HEADER\n\nmsgid \"Hello\\n\"\nmsgstr \"\"\n", out.toString())
    }

    @Test
    fun `write default header in multiline format`() {
        val header = DEFAULT_POT_HEADER.toString()

        assertTrue(header.contains("msgstr \"\"\n\"Project-Id-Version: PACKAGE VERSION\\n\"\n\"Report-Msgid-Bugs-To: \\n\"\n\"\\n\"\n"))
        assertTrue(header.endsWith("\n\"Plural-Forms: nplurals=INTEGER; plural=EXPRESSION;\\n\"\n"))
    }

    @Test
    fun `read multiline header`() {
        val po = PoFile.read(multilineHeader.byteInputStream())

        assertEquals(1, po.header.cases.size)
        assertEquals(
            "Project-Id-Version: sample\nReport-Msgid-Bugs-To: \n\nContent-Type: text/plain; charset=UTF-8\nX-Quote: \"quoted\"\n",
            po.header.cases[0]
        )
    }

    @Test
    fun `round trip multiline header`() {
        val out = ByteArrayOutputStream()
        PoFile.read(multilineHeader.byteInputStream()).write(out)

        assertEquals(multilineHeader, out.toString())
    }

    @Test
    fun `update keeps multiline header`() {
        val original = PoFile.read(multilineHeader.byteInputStream())
        val updated = original.update(listOf(PoEntry(emptyList(), emptyList(), listOf("main.kt:2"), null, emptyList(), null, "message-id", null, emptyList())))
        val out = ByteArrayOutputStream()
        updated.write(out)

        assertEquals("$multilineHeader\n#: main.kt:2\nmsgid \"message-id\"\nmsgstr \"\"\n", out.toString())
    }

    @Test
    fun `read multiline fields`() {
        val s = """
            |msgctxt ""
            |"first context\n"
            |"second context"
            |msgid ""
            |"One \"file\"\n"
            |"in a folder"
            |msgid_plural ""
            |"Many files\n"
            |"in a folder"
            |msgstr[0] ""
            |"Eine Datei\n"
            |"im Ordner"
            |msgstr[1] ""
            |"Viele Dateien\n"
            |"im Ordner"
            |""".trimMargin()
        val po = PoFile.read(s.byteInputStream())

        assertEquals(1, po.entries.size)
        val entry = po.entries[0]
        assertEquals("first context\nsecond context", entry.context)
        assertEquals("One \"file\"\nin a folder", entry.text)
        assertEquals("Many files\nin a folder", entry.plural)
        assertEquals(listOf("Eine Datei\nim Ordner", "Viele Dateien\nim Ordner"), entry.cases)
    }

    @Test
    fun `round trip multiline fields`() {
        val entry = PoEntry(
            emptyList(), emptyList(), emptyList(), null, emptyList(),
            "first context\nsecond context",
            "One \"file\"\nin a folder",
            "Many files\nin a folder",
            listOf("Eine Datei\nim Ordner", "Viele Dateien\nim Ordner\n")
        )
        val out = ByteArrayOutputStream()
        PoFile(listOf(entry)).write(out)

        assertEquals(entry, PoFile.read(out.toByteArray().inputStream()).entries.single())
    }

    @Test
    fun `read escape sequences`() {
        val s = """
            |msgid "C:\\new\tpath\r\n"
            |msgstr ""
            |"Escaped backslash \\"
            |"n stays text \q"
            |""".trimMargin()
        val po = PoFile.read(s.byteInputStream())

        assertEquals("C:\\new\tpath\r\n", po.entries[0].text)
        assertEquals("Escaped backslash \\n stays text \\q", po.entries[0].cases[0])
    }

    @Test
    fun `write escape sequences`() {
        val out = ByteArrayOutputStream()
        PoFile(listOf(PoEntry(emptyList(), emptyList(), emptyList(), null, emptyList(), null, "C:\\new\tpath\r", null, listOf("Ends with backslash\\")))).write(out)
        assertEquals("$DEFAULT_POT_HEADER\n\nmsgid \"C:\\\\new\\tpath\\r\"\nmsgstr \"Ends with backslash\\\\\"\n", out.toString())
    }

    @Test
    fun `round trip escape sequences`() {
        val entry = PoEntry(
            emptyList(), emptyList(), emptyList(), null, emptyList(), null,
            "C:\\new\\folder\\",
            null,
            listOf("Tab\there\nand \"quotes\" with \\n")
        )
        val out = ByteArrayOutputStream()
        PoFile(listOf(entry)).write(out)

        assertEquals(entry, PoFile.read(out.toByteArray().inputStream()).entries.single())
    }

    private val multilineHeader = """
        |# SOME DESCRIPTIVE TITLE.
        |#, fuzzy
        |msgid ""
        |msgstr ""
        |"Project-Id-Version: sample\n"
        |"Report-Msgid-Bugs-To: \n"
        |"\n"
        |"Content-Type: text/plain; charset=UTF-8\n"
        |"X-Quote: \"quoted\"\n"
        |
        |""".trimMargin()

    private val empty = PoEntry(emptyList(), emptyList(), emptyList(), null, emptyList(), null, "", null, emptyList())

    private fun entry(text: String, references: List<String> = emptyList()) =
        PoEntry(emptyList(), emptyList(), references, null, emptyList(), null, text, null, emptyList())
}