package com.eggfine.flymex.example

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ComponentsTest {
    /** Reads the library itself, so that a new component cannot be left out of the gallery. */
    @Test fun everyComponentIsListed() {
        val public = Regex("""^@Composable\s+(?:@\w+.*\n)*fun (?:<.+?> )?(?:\w+\.)?(\w+)\(""", RegexOption.MULTILINE)
        val sources = listOf("commonMain", "androidMain").flatMap { set -> File("../../flymex/src/$set/kotlin").walk().filter { it.extension == "kt" } }
        val names = sources.flatMap { file -> public.findAll(file.readText().replace("\r\n", "\n")).map { it.groupValues[1] } }
        assertTrue(names.size > 25, "found only $names")
        val android = File("../android/src/main/kotlin/com/eggfine/flymex/example/AndroidComponents.kt").readText()
            .substringAfter("val AndroidComponents", "").substringBefore("@Composable")
        val listed = Components.flatMap { it.api.split(", ") } + Regex("""\w+""").findAll(android).map { it.value }
        // The state behind the look of a pressed button, nothing that could be shown by itself
        assertEquals(emptyList(), names - listed.toSet() - "rememberFlymeHold")
    }

    @Test fun everyPageIsDrawn() =
        assertEquals(emptyList(), Components.filter { one -> Shots.none { it.page != null && it.page in one.api } }.map { it.api })

    @Test fun everyPageHasItsOwnName() {
        assertEquals(Components.size, Components.map { it.api }.toSet().size)
        assertEquals(Components.size, Components.map { it.zh }.toSet().size)
        assertEquals(Components.size, Components.map { it.en }.toSet().size)
    }
}
