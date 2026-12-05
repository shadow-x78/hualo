package dev.hualo.contracts.delivery

import dev.hualo.contracts.fcm.FcmMessage

enum class DropReason {
    EXPIRED,
    DUPLICATE,
    SUPERSEDED
}

sealed interface DeliveryPlan {
    data class Deliver(val replacedMessageId: String?) : DeliveryPlan
    data class Drop(val reason: DropReason, val detail: String) : DeliveryPlan
}

class DeliveryPlanner(
    private val maxDedupeEntries: Int = 256,
    private val dedupeWindowMillis: Long = 24L * 60L * 60L * 1000L,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private data class Seen(val firstSeenAt: Long)
    private data class Collapsed(val messageId: String, val sentTimeMillis: Long)

    private val seen = LinkedHashMap<String, Seen>()
    private val collapsed = HashMap<String, Collapsed>()

    init {
        require(maxDedupeEntries > 0) { "maxDedupeEntries must be > 0" }
        require(dedupeWindowMillis > 0) { "dedupeWindowMillis must be > 0" }
    }

    @Synchronized
    fun evaluate(packageName: String, message: FcmMessage): DeliveryPlan {
        val now = clock()
        prune(now)

        if (isExpired(message, now)) {
            return DeliveryPlan.Drop(
                DropReason.EXPIRED,
                "message ${message.messageId} expired before delivery"
            )
        }

        if (seen.containsKey(seenKey(packageName, message.messageId))) {
            return DeliveryPlan.Drop(
                DropReason.DUPLICATE,
                "message ${message.messageId} was already delivered to $packageName"
            )
        }

        val collapseKey = message.collapseKey?.takeIf { it.isNotBlank() }
        if (collapseKey != null) {
            val existing = collapsed[collapseKey(collapseKey, packageName)]
            if (existing != null &&
                existing.messageId != message.messageId &&
                existing.sentTimeMillis > message.sentTimeMillis
            ) {
                return DeliveryPlan.Drop(
                    DropReason.SUPERSEDED,
                    "message ${message.messageId} is older than collapsed message ${existing.messageId}"
                )
            }
            val replaced = existing?.messageId?.takeIf { it != message.messageId }
            return DeliveryPlan.Deliver(replaced)
        }

        return DeliveryPlan.Deliver(null)
    }

    @Synchronized
    fun commit(packageName: String, message: FcmMessage, plan: DeliveryPlan.Deliver) {
        val now = clock()
        seen[seenKey(packageName, message.messageId)] = Seen(now)
        message.collapseKey?.takeIf { it.isNotBlank() }?.let { key ->
            collapsed[collapseKey(key, packageName)] = Collapsed(message.messageId, message.sentTimeMillis)
        }
        prune(now)
    }

    @Synchronized
    fun clear() {
        seen.clear()
        collapsed.clear()
    }

    private fun isExpired(message: FcmMessage, now: Long): Boolean {
        if (message.sentTimeMillis <= 0L) return false
        if (message.ttlSeconds == 0) return now > message.sentTimeMillis
        val ttlMillis = message.ttlSeconds.toLong() * 1000L
        return now - message.sentTimeMillis > ttlMillis
    }

    private fun prune(now: Long) {
        val iterator = seen.entries.iterator()
        while (iterator.hasNext()) {
            if (now - iterator.next().value.firstSeenAt > dedupeWindowMillis) {
                iterator.remove()
            }
        }
        while (seen.size > maxDedupeEntries) {
            val oldest = seen.entries.iterator()
            if (!oldest.hasNext()) break
            oldest.next()
            oldest.remove()
        }
    }

    private fun seenKey(packageName: String, messageId: String): String =
        "$packageName\u0000$messageId"

    private fun collapseKey(collapseKey: String, packageName: String): String =
        "$packageName\u0000$collapseKey"
}
