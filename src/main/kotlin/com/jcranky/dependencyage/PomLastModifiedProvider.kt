package com.jcranky.dependencyage

import java.time.Instant

/**
 * Derives a GAV's publication time from the `Last-Modified` header of its versioned POM on a Maven repository.
 * Repository artifacts are immutable, so the header is the upload time for every version — unlike maven metadata
 * (dates the latest version only) and the solrsearch index (large coverage gaps for older versions).
 */
class PomLastModifiedProvider(
    private val fetcher: LastModifiedFetcher,
    private val baseUrls: List<String> =
        listOf(
            "https://repo1.maven.org/maven2/",
            "https://plugins.gradle.org/m2/",
        ),
) : PublishTimeProvider {
    override fun getPublishTime(gav: Gav): Instant? {
        val groupPath = gav.group.replace('.', '/')
        return baseUrls.asSequence().mapNotNull { baseUrl ->
            val path = "$groupPath/${gav.artifact}/${gav.version}/${gav.artifact}-${gav.version}.pom"
            fetcher.fetchLastModified(baseUrl + path)
        }.firstOrNull()
    }
}
