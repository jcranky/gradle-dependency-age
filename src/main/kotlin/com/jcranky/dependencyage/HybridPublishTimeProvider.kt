package com.jcranky.dependencyage

import java.time.Instant

/**
 * Aggregates every publish-time source for a GAV and returns the newest date reported. For an age gate the newest claim
 * is the conservative choice: on disagreement, trusting the oldest could let a freshly published artifact through
 * because one source reported a stale date.
 */
class HybridPublishTimeProvider(
    private val metadataFetcher: MavenMetadataFetcher,
    private val lastModifiedProvider: PublishTimeProvider,
    private val solrsearchFetcher: SolrsearchFetcher,
) : PublishTimeProvider {
    override fun getPublishTime(gav: Gav): Instant? =
        listOfNotNull(
            dateFromMetadata(gav),
            lastModifiedProvider.getPublishTime(gav),
            solrsearchFetcher.fetch(gav),
        ).maxOrNull()

    private fun dateFromMetadata(gav: Gav): Instant? =
        metadataFetcher.fetch(gav.group, gav.artifact)?.let { metadata ->
            metadata.versionedLastUpdated[gav.version]
                ?: metadata.lastUpdated.takeIf { metadata.latest == gav.version }
        }
}
