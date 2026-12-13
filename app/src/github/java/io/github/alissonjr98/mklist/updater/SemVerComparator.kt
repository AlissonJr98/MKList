package io.github.alissonjr98.mklist.updater

/**
 * Comparador SemVer seguro para tags do GitHub (ex.: "v1.2.0" vs "0.1.0-debug").
 */
object SemVerComparator {

    private val versionRegex = Regex("""(\d+)\.(\d+)(?:\.(\d+))?""")

    data class Version(val major: Int, val minor: Int, val patch: Int) : Comparable<Version> {
        override fun compareTo(other: Version): Int {
            if (major != other.major) return major.compareTo(other.major)
            if (minor != other.minor) return minor.compareTo(other.minor)
            return patch.compareTo(other.patch)
        }
    }

    fun parse(raw: String): Version? {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        val match = versionRegex.find(cleaned) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: return null
        val patch = match.groupValues[3].toIntOrNull() ?: 0
        return Version(major, minor, patch)
    }

    fun isRemoteNewer(remoteTag: String, currentVersionName: String): Boolean {
        val remote = parse(remoteTag) ?: return false
        val current = parse(currentVersionName) ?: return false
        return remote > current
    }
}
