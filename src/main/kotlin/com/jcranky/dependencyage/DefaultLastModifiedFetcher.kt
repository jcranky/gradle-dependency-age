package com.jcranky.dependencyage

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter

class DefaultLastModifiedFetcher(
    private val requestTimeout: Duration = Duration.ofSeconds(5),
    private val client: HttpClient =
        HttpClient.newBuilder()
            .connectTimeout(requestTimeout)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build(),
) : LastModifiedFetcher {
    override fun fetchLastModified(url: String): Instant? =
        runCatching {
            val request =
                HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(requestTimeout)
                    .method("HEAD", HttpRequest.BodyPublishers.noBody())
                    .build()
            val response = client.send(request, HttpResponse.BodyHandlers.discarding())
            if (response.statusCode() !in 200..299) return@runCatching null
            response.headers().firstValue("last-modified").orElse(null)?.let(::parse)
        }.getOrNull()

    private fun parse(header: String): Instant? =
        runCatching {
            Instant.from(DateTimeFormatter.RFC_1123_DATE_TIME.parse(header.trim()))
        }.getOrNull()
}
