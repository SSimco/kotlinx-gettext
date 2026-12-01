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

import io.github.ssimco.kotlinx.gettext.Gettext
import io.github.ssimco.kotlinx.gettext.Locale
import io.github.ssimco.kotlinx.gettext.load

fun main() {
    val i18n = Gettext.load(Locale("de"), Thread.currentThread().contextClassLoader.getResourceAsStream("de.po")!!)
    println(i18n.tr("Hello world!"))
    println(i18n.trn("You have a message", "You have {{count}} messages", 1, "count" to "1"))
    println(i18n.trn("You have a message", "You have {{count}} messages", 3, "count" to "3"))
}