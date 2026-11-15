package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.EnumMap
import java.util.UUID

object QrCodeManager {

    private const val TOKEN_PREFIX = "RISE500"
    private val secureRandom = SecureRandom()

    fun generateUniqueToken(): String {
        val bytes = ByteArray(6)
        secureRandom.nextBytes(bytes)
        val hex = bytes.joinToString("") { "%02x".format(it) }
        val shortUuid = UUID.randomUUID().toString().replace("-", "").take(12)
        return "$TOKEN_PREFIX:$shortUuid:$hex"
    }

    fun tokenFingerprint(token: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(token.toByteArray())
        return digest.take(4).joinToString("") { "%02X".format(it) }
    }

    /**
     * Strictly verifies that the scanned QR payload matches the user's active RISE 500 token.
     */
    fun verifyScannedPayload(scannedPayload: String?, expectedToken: String): Boolean {
        if (scannedPayload.isNullOrBlank() || expectedToken.isBlank()) return false
        val candidate = scannedPayload.trim()
        val expected = expectedToken.trim()
        if (!candidate.startsWith("$TOKEN_PREFIX:")) return false
        return MessageDigest.isEqual(candidate.toByteArray(), expected.toByteArray())
    }

    fun generateQrBitmap(token: String, sizePx: Int = 640): Bitmap {
        val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
            put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H)
            put(EncodeHintType.MARGIN, 2)
            put(EncodeHintType.CHARACTER_SET, "UTF-8")
        }
        val matrix = QRCodeWriter().encode(token, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        return decodeSource(source)
    }

    fun decodeQrFromYuv(
        yuvBytes: ByteArray,
        width: Int,
        height: Int
    ): String? {
        return try {
            val source = PlanarYUVLuminanceSource(
                yuvBytes,
                width,
                height,
                0,
                0,
                width,
                height,
                false
            )
            decodeSource(source)
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeSource(source: com.google.zxing.LuminanceSource): String? {
        val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
            put(DecodeHintType.POSSIBLE_FORMATS, listOf(BarcodeFormat.QR_CODE))
            put(DecodeHintType.TRY_HARDER, true)
        }
        val reader = MultiFormatReader().apply { setHints(hints) }
        return try {
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            reader.decodeWithState(binaryBitmap).text
        } catch (_: Exception) {
            null
        } finally {
            reader.reset()
        }
    }

    fun createPrintableSheetBitmap(token: String): Bitmap {
        val sheetWidth = 1000
        val sheetHeight = 1350
        val bitmap = Bitmap.createBitmap(sheetWidth, sheetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 68f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 26f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }

        canvas.drawRect(36f, 36f, sheetWidth - 36f, sheetHeight - 36f, borderPaint)
        canvas.drawText("WAKE UP CALL", sheetWidth / 2f, 150f, titlePaint)
        canvas.drawText("MORNING ANCHOR VERIFICATION CODE", sheetWidth / 2f, 205f, subtitlePaint)

        val qrBitmap = generateQrBitmap(token, 720)
        val qrLeft = (sheetWidth - qrBitmap.width) / 2f
        val qrTop = 260f
        canvas.drawBitmap(qrBitmap, qrLeft, qrTop, null)

        canvas.drawText("ANCHOR ID: ${tokenFingerprint(token)}", sheetWidth / 2f, 1050f, monoPaint)
        canvas.drawText("Place away from your bed (bathroom, kitchen, or hallway).", sheetWidth / 2f, 1130f, subtitlePaint)
        canvas.drawText("Scan this exact sheet to stop your morning alarm.", sheetWidth / 2f, 1180f, subtitlePaint)
        return bitmap
    }

    fun printQrSheet(context: Context, token: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val sheetBitmap = createPrintableSheetBitmap(token)
        val jobName = "Wake_Up_Call_QR_${tokenFingerprint(token)}"

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val pdf = PdfDocument()
                try {
                    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                    val page = pdf.startPage(pageInfo)
                    val destRect = android.graphics.Rect(30, 30, 565, 760)
                    page.canvas.drawBitmap(sheetBitmap, null, destRect, null)
                    pdf.finishPage(page)
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        pdf.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    pdf.close()
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun createShareQrIntent(context: Context, token: String): Intent {
        val qrDir = File(context.cacheDir, "qr").apply { mkdirs() }
        val file = File(qrDir, "rise500_anchor_${tokenFingerprint(token)}.png")
        val sheet = createPrintableSheetBitmap(token)
        FileOutputStream(file).use { out ->
            sheet.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Wake Up Call Morning Anchor QR")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
