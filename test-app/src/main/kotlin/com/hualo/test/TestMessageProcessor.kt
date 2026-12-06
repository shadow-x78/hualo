package com.hualo.test

import android.content.Context
import android.os.Bundle
import com.hualo.contracts.fcm.DecodeResult
import com.hualo.contracts.fcm.FcmPayloadCodec

object TestMessageProcessor {

    fun process(context: Context, extras: Bundle?) {
        val values = extrasToMap(extras)
        when (val decoded = FcmPayloadCodec.decodeExtras(values)) {
            is DecodeResult.Success -> {
                TestMessageStore(context).saveMessage(decoded.message)
                TestNotifier.show(context, decoded.message)
            }
            is DecodeResult.Failure -> {
                TestMessageStore(context).saveError(decoded.reason, values)
            }
        }
    }

    fun extrasToMap(extras: Bundle?): Map<String, String> {
        if (extras == null) return emptyMap()
        val values = LinkedHashMap<String, String>()
        for (key in extras.keySet()) {
            extras.getString(key)?.let { values[key] = it }
        }
        return values
    }
}
