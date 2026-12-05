package dev.hualo.gmscore

import dev.hualo.contracts.tokens.TokenRecord
import dev.hualo.contracts.tokens.TokenScope

interface FcmRegistrationGateway {
    fun register(scope: TokenScope, appVersionCode: Long): TokenRecord
    fun unregister(scope: TokenScope)
}

class UnavailableFcmRegistrationGateway : FcmRegistrationGateway {

    override fun register(scope: TokenScope, appVersionCode: Long): TokenRecord =
        throw UnsupportedOperationException(
            "FCM registration is delegated to the Hualo Core; this gateway is reserved for a custom integration"
        )

    override fun unregister(scope: TokenScope) = Unit
}
