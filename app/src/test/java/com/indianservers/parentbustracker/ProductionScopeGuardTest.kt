package com.indianservers.parentbustracker

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.stream.Collectors
import kotlin.io.path.name
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductionScopeGuardTest {
    private val projectRoot: Path = generateSequence(Paths.get("").toAbsolutePath()) { it.parent }
        .first { Files.exists(it.resolve("app/src/main/AndroidManifest.xml")) }

    @Test
    fun `manifest does not request parent location or background tracking permissions`() {
        val manifest = readText(projectRoot.resolve("app/src/main/AndroidManifest.xml"))

        val forbiddenPermissions = listOf(
            "ACCESS_FINE_LOCATION",
            "ACCESS_COARSE_LOCATION",
            "ACCESS_BACKGROUND_LOCATION",
            "FOREGROUND_SERVICE",
        )

        forbiddenPermissions.forEach { permission ->
            assertFalse("Manifest must not request $permission", permission in manifest)
        }
        assertTrue("Internet permission is required for selected bus server data", "INTERNET" in manifest)
        assertTrue("Network state permission is required for offline awareness", "ACCESS_NETWORK_STATE" in manifest)
    }

    @Test
    fun `main source does not include forbidden production scope APIs`() {
        val sourceText = Files.walk(projectRoot.resolve("app/src/main/java")).use { paths ->
            paths
                .filter { Files.isRegularFile(it) && it.name.endsWith(".kt") }
                .map { readText(it) }
                .collect(Collectors.toList())
                .joinToString(separator = "\n")
        }

        val forbiddenTokens = listOf(
            "WorkManager",
            "AlarmManager",
            "Firebase",
            "GoogleMap",
            "Mapbox",
            "Directions",
            "Geofence",
            "SmsManager",
            "ACCESS_FINE_LOCATION",
            "ACCESS_COARSE_LOCATION",
        )

        forbiddenTokens.forEach { token ->
            assertFalse("Main source must not include $token", token in sourceText)
        }
        assertFalse("Main source must not call an all-bus endpoint", """/buses""" in sourceText)
    }

    private fun readText(path: Path): String {
        return String(Files.readAllBytes(path), Charsets.UTF_8)
    }
}
