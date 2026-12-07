package org.relay.mesh.sdk.internal.crypto

import android.content.Context
import java.util.Base64
import org.bouncycastle.crypto.generators.Ed25519KeyPairGenerator
import org.bouncycastle.crypto.params.Ed25519KeyGenerationParameters
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters
import org.bouncycastle.crypto.signers.Ed25519Signer
import java.nio.charset.StandardCharsets
import java.security.SecureRandom

object Ed25519Manager {

    private var authorityPublicKey: Ed25519PublicKeyParameters? = null

    // For developer demo / simulation: key pair to sign valid official test alerts or forge them
    private var devAuthorityPrivateKey: Ed25519PrivateKeyParameters? = null
    private var devAuthorityPublicKey: Ed25519PublicKeyParameters? = null

    init {
        // Generate an in-memory development authority keypair for testing/demo
        generateDevKeyPair()
    }

    fun initAuthorityKey(context: Context) {
        try {
            val keyPem = context.assets.open("authority.pub").bufferedReader().use { it.readText() }
            loadAuthorityPublicKeyFromPem(keyPem)
        } catch (_: Exception) {
            // Fall back to dev key if asset not present
            authorityPublicKey = devAuthorityPublicKey
        }
    }

    fun initAuthorityKeyWithBytes(bytes: ByteArray) {
        try {
            loadAuthorityPublicKeyFromPem(String(bytes, StandardCharsets.UTF_8))
        } catch (_: Exception) {
            authorityPublicKey = devAuthorityPublicKey
        }
    }

    fun signBulletin(id: String, text: String): String {
        return signWithDevAuthority(id, text) ?: ""
    }

    fun setAuthorityPublicKey(publicKey: Ed25519PublicKeyParameters) {
        authorityPublicKey = publicKey
    }

    fun hasAuthorityKey(): Boolean = authorityPublicKey != null

    /**
     * Canonical payload format matching the prototype: "${id}|${text}" in UTF-8
     */
    fun createCanonicalPayload(id: String, text: String): ByteArray {
        return "$id|$text".toByteArray(StandardCharsets.UTF_8)
    }

    /**
     * Verify an Ed25519 digital signature against the authority public key.
     */
    fun verifyBulletin(id: String, text: String, signatureBase64: String): Boolean {
        val pubKey = authorityPublicKey ?: return false
        return try {
            val signatureBytes = Base64.getDecoder().decode(signatureBase64)
            val payload = createCanonicalPayload(id, text)

            val verifier = Ed25519Signer()
            verifier.init(false, pubKey)
            verifier.update(payload, 0, payload.size)
            verifier.verifySignature(signatureBytes)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Sign a canonical payload using a private key.
     */
    fun signBulletin(id: String, text: String, privateKey: Ed25519PrivateKeyParameters): String {
        val payload = createCanonicalPayload(id, text)
        val signer = Ed25519Signer()
        signer.init(true, privateKey)
        signer.update(payload, 0, payload.size)
        val signature = signer.generateSignature()
        return Base64.getEncoder().encodeToString(signature)
    }

    /**
     * Sign using the developer test authority key.
     */
    fun signWithDevAuthority(id: String, text: String): String? {
        val priv = devAuthorityPrivateKey ?: return null
        return signBulletin(id, text, priv)
    }

    /**
     * Sign with a random rogue key to simulate an unauthorized forgery attack.
     */
    fun forgeBulletinSignature(id: String, text: String): String {
        val rogueGen = Ed25519KeyPairGenerator()
        rogueGen.init(Ed25519KeyGenerationParameters(SecureRandom()))
        val roguePair = rogueGen.generateKeyPair()
        val roguePriv = roguePair.private as Ed25519PrivateKeyParameters
        return signBulletin(id, text, roguePriv)
    }

    fun generateDevKeyPair() {
        val generator = Ed25519KeyPairGenerator()
        generator.init(Ed25519KeyGenerationParameters(SecureRandom()))
        val pair = generator.generateKeyPair()
        devAuthorityPrivateKey = pair.private as Ed25519PrivateKeyParameters
        devAuthorityPublicKey = pair.public as Ed25519PublicKeyParameters
        if (authorityPublicKey == null) {
            authorityPublicKey = devAuthorityPublicKey
        }
    }

    /**
     * Parses an SPKI PEM or raw base64 Ed25519 public key.
     */
    fun loadAuthorityPublicKeyFromPem(pem: String) {
        val cleanBase64 = pem
            .replace("-----BEGIN PUBLIC KEY-----", "")
            .replace("-----END PUBLIC KEY-----", "")
            .replace("\\s".toRegex(), "")

        val decoded = Base64.getDecoder().decode(cleanBase64)
        // Ed25519 SPKI is 44 bytes long, with the last 32 bytes being the raw public key
        val rawKey = if (decoded.size == 44) {
            decoded.copyOfRange(12, 44)
        } else if (decoded.size == 32) {
            decoded
        } else {
            throw IllegalArgumentException("Invalid Ed25519 public key length: ${decoded.size}")
        }

        authorityPublicKey = Ed25519PublicKeyParameters(rawKey, 0)
    }
}

