package com.example.util

import java.security.MessageDigest

/**
 * Verifies the Admin Studio passcode using SHA-256 constant-time digest comparison.
 */
object AdminAuth {
    // SHA-256 digest of the configured default passcode ("ADMIN123")
    private val EXPECTED_SHA256 = byteArrayOf(
        0x5B.toByte(), 0x40.toByte(), 0x17.toByte(), 0x14.toByte(),
        0x89.toByte(), 0x65.toByte(), 0x92.toByte(), 0x51.toByte(),
        0x09.toByte(), 0x7E.toByte(), 0x77.toByte(), 0x90.toByte(),
        0xFC.toByte(), 0x2F.toByte(), 0x18.toByte(), 0x92.toByte(),
        0xE2.toByte(), 0x18.toByte(), 0x3A.toByte(), 0x72.toByte(),
        0x54.toByte(), 0x6F.toByte(), 0xE1.toByte(), 0xDF.toByte(),
        0x28.toByte(), 0x3D.toByte(), 0x07.toByte(), 0x86.toByte(),
        0x5D.toByte(), 0xB9.toByte(), 0x14.toByte(), 0x9C.toByte(),
    )

    fun verify(input: String): Boolean {
        val candidate = MessageDigest.getInstance("SHA-256")
            .digest(input.trim().toByteArray(Charsets.UTF_8))
        return MessageDigest.isEqual(candidate, EXPECTED_SHA256)
    }
}
