package com.jcranky.dependencyage

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class GavTest {
    @Test
    fun `parse splits coordinates into components`() {
        assertEquals(Gav("com.example", "lib", "1.0.0"), Gav.parse("com.example:lib:1.0.0"))
    }

    @Test
    fun `parse rejects coordinates with fewer than three parts`() {
        assertThrows<IllegalArgumentException> { Gav.parse("com.example:lib") }
    }

    @Test
    fun `rejects components containing path separators`() {
        assertThrows<IllegalArgumentException> { Gav("com.example", "li/b", "1.0.0") }
        assertThrows<IllegalArgumentException> { Gav("com.example", "lib", "1.0.0\\x") }
        assertThrows<IllegalArgumentException> { Gav.parse("com.example:li%2Fb:1.0.0") }
    }

    @Test
    fun `rejects traversal components`() {
        assertThrows<IllegalArgumentException> { Gav("com.example", "lib", "..") }
        assertThrows<IllegalArgumentException> { Gav("com.example", "lib", "1.0.0/../2.0.0") }
        assertThrows<IllegalArgumentException> { Gav("..", "lib", "1.0.0") }
        assertThrows<IllegalArgumentException> { Gav("com.example", "lib", ".") }
        assertThrows<IllegalArgumentException> { Gav("com.example", "lib", "1.0.0/..") }
    }

    @Test
    fun `rejects empty components`() {
        assertThrows<IllegalArgumentException> { Gav("com.example", "", "1.0.0") }
    }
}
