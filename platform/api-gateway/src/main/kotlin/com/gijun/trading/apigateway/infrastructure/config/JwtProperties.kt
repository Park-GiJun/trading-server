package com.gijun.trading.apigateway.infrastructure.config

import java.security.KeyFactory
import java.security.interfaces.ECPublicKey
import java.security.spec.X509EncodedKeySpec
import java.time.Duration
import java.util.Base64
import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("trading.jwt")
data class JwtProperties(
    val issuer: String,
    val publicKey: String,
    val clockSkew: Duration,
) {
    fun ecPublicKey(): ECPublicKey {
        val der = Base64.getDecoder().decode(publicKey.replace(PEM_BOUNDARY, "").replace(WHITESPACE, ""))
        return KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(der)) as ECPublicKey
    }

    override fun toString(): String = "JwtProperties(issuer=$issuer, clockSkew=$clockSkew)"

    private companion object {
        val PEM_BOUNDARY = Regex("-----[A-Z ]+-----")
        val WHITESPACE = Regex("\\s")
    }
}
