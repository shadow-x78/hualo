package com.hualo.relay

enum class ForwardingMode {
    ALL,
    SELECTED
}

data class ForwardingPolicy(
    val mode: ForwardingMode,
    val selected: Set<String> = emptySet(),
    val excluded: Set<String> = emptySet()
) {
    fun shouldForward(packageName: String): Boolean {
        if (packageName == "android" || packageName == "com.android.systemui") return false
        if (packageName.startsWith("com.hualo.")) return false
        if (packageName in excluded) return false
        return when (mode) {
            ForwardingMode.ALL -> true
            ForwardingMode.SELECTED -> packageName in selected
        }
    }
}
