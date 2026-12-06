package dev.apk.repackager.core

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.cert.X509Certificate
import java.util.Date
import javax.security.auth.x500.X500Principal

data class SigningIdentity(val privateKey: PrivateKey, val certificateChain: List<X509Certificate>)

object ApkSigningKey {
    private const val KEY_ALIAS = "apk-repackager-default-signing-key"

    fun loadOrCreate(): SigningIdentity {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            val now = System.currentTimeMillis()
            val generator = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, "AndroidKeyStore")
            generator.initialize(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
                )
                    .setKeySize(2048)
                    .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA512)
                    .setSignaturePaddings(
                        KeyProperties.SIGNATURE_PADDING_RSA_PKCS1,
                        KeyProperties.SIGNATURE_PADDING_RSA_PSS
                    )
                    .setCertificateSubject(X500Principal("CN=APK Repackager"))
                    .setCertificateSerialNumber(BigInteger.ONE)
                    .setCertificateNotBefore(Date(now - 86_400_000L))
                    .setCertificateNotAfter(Date(now + 10L * 365L * 86_400_000L))
                    .build()
            )
            generator.generateKeyPair()
        }
        val privateKey = keyStore.getKey(KEY_ALIAS, null) as? PrivateKey
            ?: error("The local signing key could not be loaded.")
        val chain = keyStore.getCertificateChain(KEY_ALIAS)?.map { it as X509Certificate }
            ?: error("The signing certificate is missing.")
        require(chain.isNotEmpty()) { "The signing certificate chain is empty." }
        return SigningIdentity(privateKey, chain)
    }
}
