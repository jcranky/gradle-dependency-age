package com.jcranky.dependencyage

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant

class HybridPublishTimeProviderTest {
    @Test
    fun `uses lastUpdated from maven metadata when requested version matches latest`() {
        val gav = Gav("com.example", "lib", "1.0.0")
        val lastUpdated = Instant.parse("2025-06-01T00:00:00Z")
        val metadata =
            FakeMetadataFetcher(
                mapOf(
                    Pair(gav.group, gav.artifact) to
                        MavenMetadata(latest = gav.version, lastUpdated = lastUpdated),
                ),
            )
        val solrsearch = RecordingSolrsearchFetcher()

        val provider = HybridPublishTimeProvider(metadata, RecordingLastModifiedProvider(), solrsearch)

        assertEquals(lastUpdated, provider.getPublishTime(gav))
        assertEquals(1, solrsearch.callCount, "all sources must be consulted so the newest date wins")
    }

    @Test
    fun `uses lastUpdated from maven metadata when version has explicit timestamp`() {
        val gav = Gav("com.example", "lib", "2.0.0")
        val lastUpdated = Instant.parse("2025-06-01T00:00:00Z")
        val metadata =
            FakeMetadataFetcher(
                mapOf(
                    Pair(gav.group, gav.artifact) to
                        MavenMetadata(
                            latest = "1.0.0",
                            lastUpdated = Instant.parse("2020-01-01T00:00:00Z"),
                            versionedLastUpdated = mapOf(gav.version to lastUpdated),
                        ),
                ),
            )
        val solrsearch = RecordingSolrsearchFetcher()

        val provider = HybridPublishTimeProvider(metadata, RecordingLastModifiedProvider(), solrsearch)

        assertEquals(lastUpdated, provider.getPublishTime(gav))
        assertEquals(1, solrsearch.callCount, "all sources must be consulted so the newest date wins")
    }

    @Test
    fun `returns the newest date when sources disagree`() {
        val gav = Gav("com.example", "lib", "2.0.0")
        val metadata =
            FakeMetadataFetcher(
                mapOf(
                    Pair(gav.group, gav.artifact) to
                        MavenMetadata(
                            latest = "1.0.0",
                            lastUpdated = Instant.parse("2020-01-01T00:00:00Z"),
                            versionedLastUpdated = emptyMap(),
                        ),
                ),
            )
        val lastModified =
            RecordingLastModifiedProvider(mapOf(gav to Instant.parse("2025-06-01T00:00:00Z")))
        val solrsearch = RecordingSolrsearchFetcher(mapOf(gav to Instant.parse("2024-06-01T00:00:00Z")))

        val provider = HybridPublishTimeProvider(metadata, lastModified, solrsearch)

        assertEquals(Instant.parse("2025-06-01T00:00:00Z"), provider.getPublishTime(gav))
        assertEquals(1, solrsearch.callCount, "all sources must be consulted so the newest date wins")
    }

    @Test
    fun `returns the newest date when metadata is not the newest source`() {
        val gav = Gav("com.example", "lib", "3.0.0")
        val metadataTime = Instant.parse("2025-01-01T00:00:00Z")
        val metadata =
            FakeMetadataFetcher(
                mapOf(
                    Pair(gav.group, gav.artifact) to
                        MavenMetadata(latest = gav.version, lastUpdated = metadataTime),
                ),
            )
        val lastModified =
            RecordingLastModifiedProvider(mapOf(gav to Instant.parse("2025-06-01T00:00:00Z")))
        val solrsearch = RecordingSolrsearchFetcher()

        val provider = HybridPublishTimeProvider(metadata, lastModified, solrsearch)

        assertEquals(Instant.parse("2025-06-01T00:00:00Z"), provider.getPublishTime(gav))
        assertEquals(1, lastModified.callCount)
    }

    @Test
    fun `falls back to pom last-modified before solrsearch when metadata has no answer`() {
        val gav = Gav("com.example", "lib", "2.0.0")
        val pomTime = Instant.parse("2025-06-01T00:00:00Z")
        val metadata =
            FakeMetadataFetcher(
                mapOf(
                    Pair(gav.group, gav.artifact) to
                        MavenMetadata(
                            latest = "1.0.0",
                            lastUpdated = Instant.parse("2020-01-01T00:00:00Z"),
                            versionedLastUpdated = emptyMap(),
                        ),
                ),
            )
        val lastModified = RecordingLastModifiedProvider(mapOf(gav to pomTime))
        val solrsearch = RecordingSolrsearchFetcher()

        val provider = HybridPublishTimeProvider(metadata, lastModified, solrsearch)

        assertEquals(pomTime, provider.getPublishTime(gav))
        assertEquals(1, solrsearch.callCount, "all sources must be consulted so the newest date wins")
    }

    @Test
    fun `returns null when metadata, pom last-modified and solrsearch all have no answer`() {
        val gav = Gav("com.example", "lib", "1.0.0")
        val provider = HybridPublishTimeProvider(
            FakeMetadataFetcher(emptyMap()),
            RecordingLastModifiedProvider(emptyMap()),
            RecordingSolrsearchFetcher(emptyMap()),
        )

        assertNull(provider.getPublishTime(gav))
    }

    @Test
    fun `falls back to solrsearch when metadata lacks per-version timestamp`() {
        val gav = Gav("com.example", "lib", "2.0.0")
        val solrsearchTime = Instant.parse("2025-07-01T00:00:00Z")
        val metadata =
            FakeMetadataFetcher(
                mapOf(
                    Pair(gav.group, gav.artifact) to
                        MavenMetadata(
                            latest = "1.0.0",
                            lastUpdated = Instant.parse("2020-01-01T00:00:00Z"),
                            versionedLastUpdated = emptyMap(),
                        ),
                ),
            )
        val solrsearch = RecordingSolrsearchFetcher(mapOf(gav to solrsearchTime))

        val provider = HybridPublishTimeProvider(metadata, RecordingLastModifiedProvider(), solrsearch)

        assertEquals(solrsearchTime, provider.getPublishTime(gav))
        assertEquals(1, solrsearch.callCount)
    }

    @Test
    fun `falls back to solrsearch when metadata fetcher returns null`() {
        val gav = Gav("com.example", "lib", "1.0.0")
        val solrsearchTime = Instant.parse("2025-07-01T00:00:00Z")
        val metadata = FakeMetadataFetcher(emptyMap())
        val solrsearch = RecordingSolrsearchFetcher(mapOf(gav to solrsearchTime))

        val provider = HybridPublishTimeProvider(metadata, RecordingLastModifiedProvider(), solrsearch)

        assertEquals(solrsearchTime, provider.getPublishTime(gav))
    }
}

private class RecordingLastModifiedProvider(
    private val responses: Map<Gav, Instant> = emptyMap(),
) : PublishTimeProvider {
    var callCount = 0
        private set

    override fun getPublishTime(gav: Gav): Instant? {
        callCount++
        return responses[gav]
    }
}

private class FakeMetadataFetcher(
    private val responses: Map<Pair<String, String>, MavenMetadata>,
) : MavenMetadataFetcher {
    override fun fetch(
        group: String,
        artifact: String,
    ): MavenMetadata? = responses[group to artifact]
}

private class RecordingSolrsearchFetcher(
    private val responses: Map<Gav, Instant> = emptyMap(),
) : SolrsearchFetcher {
    var callCount = 0
        private set

    override fun fetch(gav: Gav): Instant? {
        callCount++
        return responses[gav]
    }
}
