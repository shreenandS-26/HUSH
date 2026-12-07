package org.relay.mesh

import org.bouncycastle.crypto.generators.Ed25519KeyPairGenerator
import org.bouncycastle.crypto.params.Ed25519KeyGenerationParameters
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.relay.mesh.core.crypto.Ed25519Manager
import java.security.SecureRandom

class Ed25519VerificationTest {

    private lateinit var authorityPrivateKey: Ed25519PrivateKeyParameters
    private lateinit var authorityPublicKey: Ed25519PublicKeyParameters

    @Before
    fun setup() {
        val gen = Ed25519KeyPairGenerator()
        gen.init(Ed25519KeyGenerationParameters(SecureRandom()))
        val pair = gen.generateKeyPair()
        authorityPrivateKey = pair.private as Ed25519PrivateKeyParameters
        authorityPublicKey = pair.public as Ed25519PublicKeyParameters

        Ed25519Manager.setAuthorityPublicKey(authorityPublicKey)
    }

    @Test
    fun testValidBulletinSignaturePasses() {
        val id = "bulletin-101"
        val body = "Evacuation order for Zone B. Proceed to community stadium."
        val sig = Ed25519Manager.signBulletin(id, body, authorityPrivateKey)

        val isValid = Ed25519Manager.verifyBulletin(id, body, sig)
        assertTrue("Valid authority signature must pass verification", isValid)
    }

    @Test
    fun testTamperedBodyIsRejected() {
        val id = "bulletin-102"
        val originalBody = "Water distribution at Town Hall at 10 AM."
        val sig = Ed25519Manager.signBulletin(id, originalBody, authorityPrivateKey)

        val tamperedBody = "Water distribution cancelled. Go to private warehouse."
        val isValid = Ed25519Manager.verifyBulletin(id, tamperedBody, sig)
        assertFalse("Tampered body text must be rejected", isValid)
    }

    @Test
    fun testTamperedIdIsRejected() {
        val id = "bulletin-103"
        val body = "Curfew in effect from 8 PM."
        val sig = Ed25519Manager.signBulletin(id, body, authorityPrivateKey)

        val tamperedId = "bulletin-999"
        val isValid = Ed25519Manager.verifyBulletin(tamperedId, body, sig)
        assertFalse("Tampered message ID must be rejected", isValid)
    }

    @Test
    fun testUntrustedRogueKeySignatureIsRejected() {
        val id = "bulletin-104"
        val body = "Official sounding instructions."

        // Sign with an unauthorized rogue key
        val rogueGen = Ed25519KeyPairGenerator()
        rogueGen.init(Ed25519KeyGenerationParameters(SecureRandom()))
        val roguePair = rogueGen.generateKeyPair()
        val roguePriv = roguePair.private as Ed25519PrivateKeyParameters

        val rogueSig = Ed25519Manager.signBulletin(id, body, roguePriv)

        val isValid = Ed25519Manager.verifyBulletin(id, body, rogueSig)
        assertFalse("Signature from untrusted rogue key must be rejected", isValid)
    }

    @Test
    fun testMalformedSignatureDoesNotCrash() {
        val id = "bulletin-105"
        val body = "Sample alert"
        val malformedSig = "not-a-valid-base64-or-signature!@#$"

        val isValid = Ed25519Manager.verifyBulletin(id, body, malformedSig)
        assertFalse("Malformed signature must return false safely without crashing", isValid)
    }
}
