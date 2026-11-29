package com.jcranky.dependencyage

import java.time.Instant

interface LastModifiedFetcher {
    fun fetchLastModified(url: String): Instant?
}
