package com.jcranky.dependencyage

import java.io.File

object LockfileParser {
    fun parse(file: File): List<Gav> =
        file.useLines { lines -> parseLines(lines) }

    fun parseText(text: String): List<Gav> = parseLines(text.lineSequence())

    private fun parseLines(lines: Sequence<String>): List<Gav> =
        lines
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .mapNotNull { line ->
                // Gradle emits `empty=<scopes>` for configurations with no
                // locked dependencies — a sentinel, not a coordinate.
                if (line.startsWith("empty=")) return@mapNotNull null
                // A silently dropped line would exclude the dependency from
                // verification, so any unparseable entry fails the whole parse.
                val coord = line.substringBefore("=")
                Gav.parse(coord)
            }.toList()
}
