package com.hualo.manager

import com.hualo.contracts.diagnostics.JsonValue
import com.hualo.contracts.diagnostics.MiniJson

data class ReleaseAsset(val name: String, val url: String, val checksumUrl: String?)
data class ReleaseInfo(val tag: String, val assets: List<ReleaseAsset>) {
    fun asset(name: String): ReleaseAsset? = assets.firstOrNull { it.name == name }
}

data class ManagedTarget(
    val label: String,
    val packageName: String,
    val assetName: String
)

object ManagedTargets {
    val all = listOf(
        ManagedTarget("Hualo Core", "com.google.android.gms", "hualo-core-release.apk"),
        ManagedTarget("Hualo Store", "com.android.vending", "hualo-store-release.apk"),
        ManagedTarget("Hualo", "com.hualo.core", "hualo-release.apk"),
        ManagedTarget("Hualo Relay", "com.hualo.relaysender", "hualo-relay-release.apk"),
        ManagedTarget("Hualo Manager", "com.hualo.manager", "hualo-manager-release.apk")
    )
}

object ReleaseParser {
    fun parse(text: String): ReleaseInfo? {
        val root = runCatching { MiniJson.parse(text) }.getOrNull() as? JsonValue.Obj ?: return null
        val tag = (root.fields["tag_name"] as? JsonValue.Str)?.value ?: return null
        val array = root.fields["assets"] as? JsonValue.Arr ?: return null
        val assets = array.items.mapNotNull { item ->
            val obj = item as? JsonValue.Obj ?: return@mapNotNull null
            val name = (obj.fields["name"] as? JsonValue.Str)?.value ?: return@mapNotNull null
            val url = (obj.fields["browser_download_url"] as? JsonValue.Str)?.value
                ?: return@mapNotNull null
            ReleaseAsset(name, url, null)
        }
        val withChecksums = assets.map { asset ->
            asset.copy(checksumUrl = assets.firstOrNull { it.name == asset.name + ".sha256" }?.url)
        }
        return ReleaseInfo(tag, withChecksums)
    }
}
