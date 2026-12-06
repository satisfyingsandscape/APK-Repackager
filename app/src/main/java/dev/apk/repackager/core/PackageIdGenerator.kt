package dev.apk.repackager.core

object PackageIdGenerator {
    private val segmentPattern = Regex("[A-Za-z][A-Za-z0-9_]*")

    fun suggest(original: String): String {
        val cleaned = original.lowercase()
            .replace(Regex("[^a-z0-9.]+"), ".")
            .replace(Regex("\\.+"), ".")
            .trim('.')
        val candidate = "$cleaned.clone"
        return if (isValid(candidate)) candidate else "app.repackaged.clone"
    }

    fun isValid(value: String): Boolean {
        if (value.length !in 3..255) return false
        val parts = value.split('.')
        return parts.size >= 2 && parts.all { segmentPattern.matches(it) }
    }
}
