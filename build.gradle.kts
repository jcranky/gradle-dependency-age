// Keep the plugin's own dependency graph reproducible: a supply-chain tool
// must not resolve "whatever is latest today" for its own dependencies.
buildscript {
    configurations.classpath {
        resolutionStrategy.activateDependencyLocking()
    }
}

plugins {
    `kotlin-dsl`
    `maven-publish`
    signing

    // Update-report source for dependency updates (dependencyUpdates task).
    id("io.github.ben-manes.versions").version("0.67.0")
}

dependencyLocking {
    lockAllConfigurations()
}

group = "com.jcranky"
// Version from the release-please manifest (updated by release PRs);
// snapshot fallback if absent.
version =
    file(".release-please-manifest.json").takeIf { it.exists() }
        ?.let { manifest ->
            (groovy.json.JsonSlurper().parse(manifest) as Map<*, *>)["."] as String
        }
        ?: "0.0.0-SNAPSHOT"

repositories {
    mavenCentral()
    gradlePluginPortal()
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")

    // BouncyCastle is not declared here: the kotlin-dsl plugin contributes the
    // family (bcprov, bcutil, bcpkix, bcpg) into kotlinBouncyCastleConfiguration
    // at whatever version the Gradle distribution pins. Constraints keep the
    // family on a single version and let updates land deliberately instead of
    // waiting for a Gradle release to ship a newer BouncyCastle.
    constraints {
        val bouncyCastleVersion = "1.87"
        listOf(
            "org.bouncycastle:bcprov-jdk18on",
            "org.bouncycastle:bcutil-jdk18on",
            "org.bouncycastle:bcpkix-jdk18on",
            "org.bouncycastle:bcpg-jdk18on",
        ).forEach { add("kotlinBouncyCastleConfiguration", "$it:$bouncyCastleVersion") }
    }

    testImplementation("org.junit.jupiter:junit-jupiter-api:6.1.3")
    testImplementation("org.junit.jupiter:junit-jupiter-params:6.1.3")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:6.1.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:6.1.3")
}

kotlin {
    jvmToolchain(25)
}

// Central Portal requires sources and javadoc jars alongside the main jar.
java {
    withSourcesJar()
    withJavadocJar()
}

gradlePlugin {
    plugins {
        create("dependencyAgeVerify") {
            id = "com.jcranky.dependency-age-verify"
            implementationClass = "com.jcranky.dependencyage.DependencyAgeVerifyPlugin"
            displayName = "Dependency Age Verify"
            description = "Fails the build when the lockfile diff vs a base ref contains dependencies published more recently than minDepAgeDays."
            tags.set(listOf("supply-chain-security", "dependency-management", "verification"))
        }
        create("dependencyAgeFilter") {
            id = "com.jcranky.dependency-age-filter"
            implementationClass = "com.jcranky.dependencyage.DependencyAgeFilterPlugin"
            displayName = "Dependency Age Filter"
            description = "Filters ben-manes dependencyUpdates candidates by publication age and writes a filtered report."
            tags.set(listOf("supply-chain-security", "dependency-management"))
        }
    }
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
}

publishing {
    publications.withType<MavenPublication>().configureEach {
        pom {
            name.set("Gradle Dependency Age")
            description.set(
                "Gradle plugins gating dependency updates by publication age: " +
                    "verifyDependencyAge (CI lockfile gate) and filterCandidatesByAge (update-report filter)"
            )
            url.set("https://github.com/jcranky/gradle-dependency-age")
            licenses {
                license {
                    name.set("Apache License 2.0")
                    url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                }
            }
            developers {
                developer {
                    id.set("jcranky")
                    name.set("JCranky")
                    url.set("https://github.com/jcranky")
                }
            }
            scm {
                url.set("https://github.com/jcranky/gradle-dependency-age")
                connection.set("scm:git:git://github.com/jcranky/gradle-dependency-age.git")
                developerConnection.set("scm:git:ssh://github.com/jcranky/gradle-dependency-age.git")
            }
        }
    }
}

// Central Portal rejects unsigned artifacts. Signing is wired from the CI
// environment (useInMemoryPgpKeys); without the env vars (local builds) no
// sign tasks are registered — an unsigned publish then fails Central
// validation, so secrets being misconfigured can never ship silently.
signing {
    val signingKey = providers.environmentVariable("GPG_PRIVATE_KEY").orNull
    val signingPassphrase = providers.environmentVariable("GPG_PASSPHRASE").orNull
    val signingKeyId = providers.environmentVariable("GPG_KEY_ID").orNull

    if (signingKey != null && signingPassphrase != null) {
        if (signingKeyId != null) {
            useInMemoryPgpKeys(signingKeyId, signingKey, signingPassphrase)
        } else {
            useInMemoryPgpKeys(signingKey, signingPassphrase)
        }
        sign(publishing.publications)
    }
}
