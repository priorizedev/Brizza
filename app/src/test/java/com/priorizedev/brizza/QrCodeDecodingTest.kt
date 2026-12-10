package com.priorizedev.brizza

import android.graphics.Bitmap
import android.graphics.Matrix
import com.priorizedev.brizza.util.QrCodeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QrCodeDecodingTest {

    @Test
    fun testQrCodeGenerationAndDecoding() {
        val testId = "eq-brizza-12345"
        val bitmap = QrCodeUtils.generateQrBitmap(testId, size = 400)
        assertNotNull("Bitmap do QR Code deve ser gerado", bitmap)

        // Decodificação direta
        val decoded = QrCodeUtils.decodeQrFromBitmap(bitmap!!)
        assertEquals(testId, decoded)
    }

    @Test
    fun testRotatedQrCodeDecoding() {
        val testId = "brizza://equipamento/eq-98765"
        val bitmap = QrCodeUtils.generateQrBitmap(testId, size = 400)
        assertNotNull(bitmap)

        val w = bitmap!!.width
        val h = bitmap.height
        val rotated = Bitmap.createBitmap(h, w, Bitmap.Config.ARGB_8888)
        for (x in 0 until w) {
            for (y in 0 until h) {
                rotated.setPixel(h - 1 - y, x, bitmap.getPixel(x, y))
            }
        }

        val decoded = QrCodeUtils.decodeQrFromBitmap(rotated)
        assertEquals(testId, decoded)

        val cleanId = QrCodeUtils.extractEquipmentIdFromQr(decoded ?: "")
        assertEquals("eq-98765", cleanId)
    }

    @Test
    fun testExtractEquipmentIdFromDifferentFormats() {
        assertEquals("eq-123", QrCodeUtils.extractEquipmentIdFromQr("eq-123"))
        assertEquals("eq-123", QrCodeUtils.extractEquipmentIdFromQr("https://brizza.app/equipamento/eq-123"))
        assertEquals("eq-123", QrCodeUtils.extractEquipmentIdFromQr("brizza://equipamento/eq-123?action=view"))
        assertEquals("eq-123", QrCodeUtils.extractEquipmentIdFromQr("https://brizza.app/view?id=eq-123&client=1"))
    }
}
