package dev.hualo.contracts.packages

object AndroidPackages {
    private val SEGMENT = Regex("[A-Za-z][A-Za-z0-9_]*")

    fun isValid(packageName: String): Boolean {
        if (packageName.isEmpty() || packageName.length > 255) return false
        val segments = packageName.split('.')
        if (segments.size < 2) return false
        return segments.all { SEGMENT.matches(it) }
    }
}
