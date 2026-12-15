package com.quraeshi.sarathi.core.agent.planner

/**
 * Maps the app names a user actually types to launchable packages.
 *
 * People type "setting" for Settings, "photo" for Photos, and the occasional typo, so resolution
 * tries the exact name, then the singular and plural forms, then a short edit distance. A name
 * that only looks like a package is accepted as-is; anything else stays unresolved so a typo can
 * never launch a random app.
 */
class AppCatalog(
    private val apps: Map<String, String> = DEFAULT_APPS,
) {
    /** Resolves a typed name to a package, or null when the name is not recognisable. */
    fun resolve(rawName: String): String? {
        val name = normalize(rawName)
        return when {
            name.isEmpty() -> null
            else -> lookup(name) ?: name.takeIf { PACKAGE_PATTERN.matches(it) }
        }
    }

    /**
     * Returns the catalog entry a name should have matched, used to explain an auto-correction
     * such as "setting" → "settings". Null when nothing is close enough.
     */
    fun correctedLabel(rawName: String): String? {
        val name = normalize(rawName)
        if (name.isEmpty() || lookup(name) != null) {
            return null
        }
        return apps.keys
            .map { key -> key to editDistance(key, name) }
            .filter { (key, distance) -> distance <= MAX_EDIT_DISTANCE && distance < key.length }
            .minByOrNull { (_, distance) -> distance }
            ?.first
    }

    private fun lookup(name: String): String? {
        val singular = name.removeSuffix("s")
        val plural = if (name.endsWith("s")) name else "${name}s"
        return apps[name] ?: apps[singular] ?: apps[plural]
    }

    private fun normalize(raw: String): String {
        var name = raw.trim().lowercase()
        name = name.removePrefix("the ").removePrefix("my ").trim()
        name = name.removeSuffix(" application").removeSuffix(" app").trim()
        return name
    }

    private fun editDistance(
        left: String,
        right: String,
    ): Int {
        if (left == right) {
            return 0
        }
        var previous = IntArray(right.length + 1) { index -> index }
        for (leftIndex in left.indices) {
            val current = IntArray(right.length + 1)
            current[0] = leftIndex + 1
            for (rightIndex in right.indices) {
                val substitution =
                    previous[rightIndex] + if (left[leftIndex] == right[rightIndex]) 0 else 1
                current[rightIndex + 1] =
                    minOf(
                        current[rightIndex] + 1,
                        previous[rightIndex + 1] + 1,
                        substitution,
                    )
            }
            previous = current
        }
        return previous[right.length]
    }

    companion object {
        private const val MAX_EDIT_DISTANCE = 2

        private val PACKAGE_PATTERN = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")

        private val DEFAULT_APPS =
            mapOf(
                "settings" to "com.android.settings",
                "youtube" to "com.google.android.youtube",
                "chrome" to "com.android.chrome",
                "maps" to "com.google.android.apps.maps",
                "google maps" to "com.google.android.apps.maps",
                "gmail" to "com.google.android.gm",
                "calendar" to "com.google.android.calendar",
                "photos" to "com.google.android.apps.photos",
                "gallery" to "com.google.android.apps.photos",
                "phone" to "com.google.android.dialer",
                "dialer" to "com.google.android.dialer",
                "messages" to "com.google.android.apps.messaging",
                "contacts" to "com.google.android.contacts",
                "whatsapp" to "com.whatsapp",
                "play store" to "com.android.vending",
                "files" to "com.google.android.documentsui",
                "clock" to "com.google.android.deskclock",
                "camera" to "com.google.android.GoogleCamera",
            )

        val DEFAULT = AppCatalog()
    }
}
