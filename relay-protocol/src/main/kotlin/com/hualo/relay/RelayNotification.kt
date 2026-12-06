package com.hualo.relay

data class RelayNotification(
    val packageName: String,
    val appLabel: String,
    val sourceId: String,
    val title: String,
    val body: String,
    val subText: String?,
    val channelId: String?,
    val channelName: String?,
    val color: Int?,
    val whenMillis: Long?,
    val category: String?,
    val number: Int?,
    val smallIconBase64: String?,
    val largeIconBase64: String?
)
