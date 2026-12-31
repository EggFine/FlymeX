package com.eggfine.flymex.example

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ComponentsTest {
    /** Reads the library itself, so that a new component cannot be left out of the gallery. */
    @Test fun everyComponentIsListed() {
        val public = Regex("""^@Composable\n(?:@\w+.*\n)*fun (?:\w+\.)?(\w+)\(""", RegexOption.MULTILINE)
        val sources = File("../../flymex/src/commonMain/kotlin").walk().filter { it.extension == "kt" }.toList()
        val names = sources.flatMap { file -> public.findAll(file.readText().replace("\r\n", "\n")).map { it.groupValues[1] } }
        assertTrue(names.size > 25, "found only $names")
        val listed = Components.flatMap { it.api.split(", ") }.toSet()
        // The state behind the look of a pressed button, nothing that could be shown by itself
        assertEquals(emptyList(), names - listed - "rememberFlymeHold")
    }

    @Test fun everyPageHasItsOwnName() {
        assertEquals(Components.size, Components.map { it.api }.toSet().size)
        assertEquals(Components.size, Components.map { it.zh }.toSet().size)
        assertEquals(Components.size, Components.map { it.en }.toSet().size)
    }
}
