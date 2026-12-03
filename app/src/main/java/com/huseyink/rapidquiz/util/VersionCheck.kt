package com.huseyink.rapidquiz.util

import com.huseyink.rapidquiz.data.ConfigDto

/** Result of comparing the installed version with GET /config/ (CLAUDE.md §9.1). */
enum class VersionStatus { UpToDate, UpdateAvailable, UpdateRequired }

fun versionStatus(installed: String, config: ConfigDto): VersionStatus = when {
    compareVersions(installed, config.minSupportedVersion) < 0 -> VersionStatus.UpdateRequired
    compareVersions(installed, config.latestVersion) < 0 -> VersionStatus.UpdateAvailable
    else -> VersionStatus.UpToDate
}

/**
 * Semver-style comparison of the numeric MAJOR.MINOR.PATCH part: "1.0.10" > "1.0.9", "1.2" == "1.2.0".
 * Pre-release/build suffixes ("-beta", "+5") and non-numeric parts are ignored, treated as 0.
 */
fun compareVersions(a: String, b: String): Int {
    val pa = numericParts(a)
    val pb = numericParts(b)
    for (i in 0 until maxOf(pa.size, pb.size)) {
        val diff = pa.getOrElse(i) { 0 }.compareTo(pb.getOrElse(i) { 0 })
        if (diff != 0) return diff
    }
    return 0
}

private fun numericParts(version: String): List<Int> =
    version.trim()
        .removePrefix("v")
        .substringBefore('-')
        .substringBefore('+')
        .split('.')
        .map { part -> part.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
