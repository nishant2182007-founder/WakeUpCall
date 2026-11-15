package com.example

import com.example.domain.QrCodeManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QrCodeVerificationTest {

    @Test
    fun `generated QR code encodes unique token and decodes back accurately`() {
        val token1 = QrCodeManager.generateUniqueToken()
        val token2 = QrCodeManager.generateUniqueToken()
        assertNotEquals(token1, token2)
        assertTrue(token1.startsWith("RISE500:"))

        val bitmap = QrCodeManager.generateQrBitmap(token1, 480)
        val decoded = QrCodeManager.decodeQrFromBitmap(bitmap)
        assertEquals(token1, decoded)
        assertTrue(QrCodeManager.verifyScannedPayload(decoded, token1))
    }

    @Test
    fun `unrelated or regenerated QR payloads are strictly rejected`() {
        val activeToken = QrCodeManager.generateUniqueToken()
        val oldToken = QrCodeManager.generateUniqueToken()

        assertFalse(QrCodeManager.verifyScannedPayload("https://example.com", activeToken))
        assertFalse(QrCodeManager.verifyScannedPayload("WIFI:S:Home;T:WPA;P:secret;;", activeToken))
        assertFalse(QrCodeManager.verifyScannedPayload("", activeToken))
        assertFalse(QrCodeManager.verifyScannedPayload(null, activeToken))
        assertFalse(QrCodeManager.verifyScannedPayload(oldToken, activeToken))
        assertFalse(QrCodeManager.verifyScannedPayload("RISE500:tampered", activeToken))
    }
}
