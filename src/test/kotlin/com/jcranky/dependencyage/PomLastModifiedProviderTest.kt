package com.jcranky.dependencyage

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant

class PomLastModifiedProviderTest {
    @Test
    fun `returns last-modified time from the first repository serving the artifact`() {
        val gav = Gav("com.example", "lib", "1.0.0")
        val publishTime = Instant.parse("2025-06-01T00:00:00Z")
        val repo1Url = "https://repo1.maven.org/maven2/com/example/lib/1.0.0/lib-1.0.0.pom"
        val portalUrl = "https://plugins.gradle.org/m2/com/example/lib/1.0.0/lib-1.0.0.pom"
        val fetcher = FakeLastModifiedFetcher(mapOf(portalUrl to publishTime))

        val provider = PomLastModifiedProvider(fetcher)

        assertEquals(publishTime, provider.getPublishTime(gav))
        assertEquals(listOf(repo1Url, portalUrl), fetcher.requestedUrls)
    }

    @Test
    fun `returns null when no repository serves the artifact`() {
        val gav = Gav("com.example", "lib", "1.0.0")
        val provider = PomLastModifiedProvider(FakeLastModifiedFetcher(emptyMap()))

        assertNull(provider.getPublishTime(gav))
    }
}

private class FakeLastModifiedFetcher(
    private val responses: Map<String, Instant>,
) : LastModifiedFetcher {
    val requestedUrls = mutableListOf<String>()

    override fun fetchLastModified(url: String): Instant? {
        requestedUrls.add(url)
        return responses[url]
    }
}
