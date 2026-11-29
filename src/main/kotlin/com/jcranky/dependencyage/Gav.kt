package com.jcranky.dependencyage

/**
 * Maven coordinate. Components are interpolated into repository URLs by the
 * publish-time fetchers, so they are validated strictly at construction time:
 * anything outside the character set Maven coordinates actually use (or that
 * could alter URL path structure) is rejected up front instead of being sent
 * to a remote server.
 */
data class Gav(
    val group: String,
    val artifact: String,
    val version: String,
) {
    init {
        val components = listOf(group, artifact, version)
        components.forEachIndexed { index, component ->
            val label = "GAV ${this.toString()}: component $index"
            require(COMPONENT.matches(component)) {
                "$label must not be empty and may only contain letters, digits, and . _ + \$ - (was: $component)"
            }
            require(component != "." && ".." !in component) {
                "$label must not contain path traversal (was: $component)"
            }
        }
    }

    override fun toString(): String = "$group:$artifact:$version"

    companion object {
        private val COMPONENT = Regex("""[A-Za-z0-9._+$-]+""")

        fun parse(coord: String): Gav {
            val parts = coord.split(":")
            require(parts.size == 3) { "Invalid GAV: $coord (expected group:artifact:version)" }
            return Gav(parts[0], parts[1], parts[2])
        }
    }
}
