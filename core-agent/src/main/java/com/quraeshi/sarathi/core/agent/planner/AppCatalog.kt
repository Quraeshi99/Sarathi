package com.quraeshi.sarathi.core.agent.planner

/**
 * Maps the app names a user actually types to launchable packages. Unknown names are only
 * accepted when they already look like a package, so a typo cannot launch a random app.
 */
class AppCatalog(
    private val apps: Map<String, String> = DEFAULT_APPS,
) {
    fun resolve(rawName: String): String? {
        val name = normalize(rawName)
        return when {
            name.isEmpty() -> null
            else -> apps[name] ?: name.takeIf { PACKAGE_PATTERN.matches(it) }
        }
    }

    private fun normalize(raw: String): String {
        var name = raw.trim().lowercase()
        name = name.removePrefix("the ").trim()
        name = name.removeSuffix(" application").removeSuffix(" app").trim()
        return name
    }

    companion object {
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
