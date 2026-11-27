package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.data.model.OrderReceiptSnapshot
import com.example.data.model.formatPkr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Generates an official A4 ShopSphere Order Receipt PDF and writes it to the
 * user-selected Storage Access Framework document URI (zero storage permissions needed).
 */
suspend fun writeReceiptPdfToUri(
    context: Context,
    uri: Uri,
    receipt: OrderReceiptSnapshot
): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
        val document = PdfDocument()
        try {
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = document.startPage(pageInfo)
            drawReceiptPage(page.canvas, pageWidth, pageHeight, receipt)
            document.finishPage(page)

            context.contentResolver.openOutputStream(uri)?.use { out ->
                document.writeTo(out)
                out.flush()
            } ?: throw IllegalStateException("Unable to open destination file for PDF export.")
        } finally {
            document.close()
        }
    }
}

private fun drawReceiptPage(
    canvas: Canvas,
    pageWidth: Int,
    pageHeight: Int,
    receipt: OrderReceiptSnapshot
) {
    val emeraldDeep = Color.parseColor("#0B4F45")
    val mintSoft = Color.parseColor("#E3F6F1")
    val coralAccent = Color.parseColor("#EA580C")
    val darkText = Color.parseColor("#111827")
    val mutedText = Color.parseColor("#6B7280")
    val dividerColor = Color.parseColor("#E5E7EB")
    val margin = 36f
    val contentWidth = pageWidth - margin * 2

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = dividerColor
    }

    // White background
    fillPaint.color = Color.WHITE
    canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), fillPaint)

    // Top Emerald Header Banner
    fillPaint.color = emeraldDeep
    canvas.drawRoundRect(
        RectF(margin, 28f, pageWidth - margin, 146f),
        16f,
        16f,
        fillPaint
    )

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 22f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D1FAE5")
        textSize = 11f
    }
    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 10f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    canvas.drawText("SHOPSPHERE PAKISTAN", margin + 20f, 62f, titlePaint)
    canvas.drawText("OFFICIAL ORDER RECEIPT & DISPATCH SLIP", margin + 20f, 82f, subWhitePaint)

    // COD pill badge top-right
    fillPaint.color = coralAccent
    canvas.drawRoundRect(RectF(pageWidth - margin - 148f, 42f, pageWidth - margin - 18f, 68f), 13f, 13f, fillPaint)
    canvas.drawText("CASH ON DELIVERY", pageWidth - margin - 134f, 59f, badgePaint)

    // Receipt / Order / Date metadata row inside banner
    val metaLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#A7F3D0")
        textSize = 9.5f
    }
    val metaValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 12f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    val metaYLabel = 108f
    val metaYVal = 125f
    canvas.drawText("RECEIPT NO", margin + 20f, metaYLabel, metaLabelPaint)
    canvas.drawText(receipt.receiptNumber, margin + 20f, metaYVal, metaValPaint)

    canvas.drawText("ORDER NO", margin + 170f, metaYLabel, metaLabelPaint)
    canvas.drawText(receipt.orderNumber, margin + 170f, metaYVal, metaValPaint)

    canvas.drawText("PLACED AT", margin + 320f, metaYLabel, metaLabelPaint)
    canvas.drawText(receipt.placedAtLabel, margin + 320f, metaYVal, metaValPaint)

    var y = 166f

    // Highlighted Master Tracking ID Card
    fillPaint.color = mintSoft
    canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 58f), 12f, 12f, fillPaint)
    strokePaint.color = emeraldDeep
    strokePaint.strokeWidth = 1.2f
    canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 58f), 12f, 12f, strokePaint)

    val sectionLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = emeraldDeep
        textSize = 10f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val trackingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = darkText
        textSize = 17f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = darkText
        textSize = 11f
    }
    val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = darkText
        textSize = 11.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedText
        textSize = 10f
    }

    canvas.drawText("MASTER PARCEL TRACKING ID", margin + 16f, y + 20f, sectionLabelPaint)
    canvas.drawText(receipt.trackingNumber, margin + 16f, y + 43f, trackingPaint)
    canvas.drawText("Status: Confirmed (COD)", pageWidth - margin - 140f, y + 36f, boldBodyPaint)

    y += 78f

    // Recipient & Delivery Details Box
    strokePaint.color = dividerColor
    strokePaint.strokeWidth = 1f
    val recipientBoxHeight = 96f
    canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + recipientBoxHeight), 12f, 12f, strokePaint)
    canvas.drawText("RECIPIENT & DELIVERY INFORMATION", margin + 16f, y + 20f, sectionLabelPaint)
    canvas.drawText("Recipient: ${receipt.recipientName}", margin + 16f, y + 40f, boldBodyPaint)
    val phoneText = if (receipt.recipientPhone.isNotBlank()) receipt.recipientPhone else "Not provided"
    canvas.drawText("Phone: $phoneText", margin + 280f, y + 40f, bodyPaint)
    canvas.drawText("Label: ${receipt.shippingLabel}  •  City: ${receipt.shippingCity}", margin + 16f, y + 58f, bodyPaint)
    canvas.drawText(
        "Address: ${receipt.shippingAddressLine.take(78)}",
        margin + 16f,
        y + 76f,
        mutedPaint
    )

    y += recipientBoxHeight + 20f

    // Vendor Shipments & Items Breakdown
    canvas.drawText("ORDER ITEMS & VENDOR SHIPMENTS (${receipt.itemCount} ITEMS)", margin, y, sectionLabelPaint)
    y += 10f

    // Table header
    fillPaint.color = Color.parseColor("#F3F4F6")
    canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 26f), 6f, 6f, fillPaint)
    canvas.drawText("STORE / TRACKING", margin + 10f, y + 17f, boldBodyPaint)
    canvas.drawText("ITEMS", margin + 185f, y + 17f, boldBodyPaint)
    canvas.drawText("SUBTOTAL", pageWidth - margin - 82f, y + 17f, boldBodyPaint)
    y += 38f

    if (receipt.shipments.isEmpty()) {
        canvas.drawText("Standard ShopSphere Multi-Vendor Shipment", margin + 10f, y, bodyPaint)
        canvas.drawText("${receipt.itemCount} item(s)", margin + 185f, y, bodyPaint)
        canvas.drawText(formatPkr(receipt.itemSubtotalPkr), pageWidth - margin - 82f, y, boldBodyPaint)
        y += 26f
    } else {
        receipt.shipments.take(6).forEach { ship ->
            canvas.drawText(ship.vendorName.take(24), margin + 10f, y, boldBodyPaint)
            canvas.drawText(ship.trackingNumber, margin + 10f, y + 14f, mutedPaint)

            val wrappedSummary = wrapLine(ship.itemsSummary, 34)
            wrappedSummary.take(2).forEachIndexed { idx, line ->
                canvas.drawText(line, margin + 185f, y + idx * 14f, bodyPaint)
            }

            canvas.drawText(formatPkr(ship.subtotalPkr), pageWidth - margin - 82f, y, boldBodyPaint)
            canvas.drawText("+ ${formatPkr(ship.shippingFeePkr)} ship", pageWidth - margin - 82f, y + 14f, mutedPaint)

            y += 32f
            canvas.drawLine(margin, y - 6f, pageWidth - margin, y - 6f, strokePaint)
        }
    }

    y += 14f

    // Financial Totals Summary Card
    val summaryLeft = pageWidth - margin - 260f
    fillPaint.color = Color.parseColor("#FAFAFA")
    val summaryHeight = if (receipt.discountTotalPkr > 0.0) 136f else 116f
    canvas.drawRoundRect(RectF(summaryLeft, y, pageWidth - margin, y + summaryHeight), 12f, 12f, fillPaint)
    canvas.drawRoundRect(RectF(summaryLeft, y, pageWidth - margin, y + summaryHeight), 12f, 12f, strokePaint)

    var sy = y + 22f
    fun drawSummaryRow(label: String, value: String, isTotal: Boolean = false) {
        val lp = if (isTotal) boldBodyPaint else mutedPaint
        val vp = if (isTotal) Paint(boldBodyPaint).apply {
            textSize = 14f
            color = emeraldDeep
        } else boldBodyPaint
        canvas.drawText(label, summaryLeft + 14f, sy, lp)
        val valWidth = vp.measureText(value)
        canvas.drawText(value, pageWidth - margin - 14f - valWidth, sy, vp)
        sy += if (isTotal) 24f else 20f
    }

    drawSummaryRow("Items Subtotal (${receipt.itemCount})", formatPkr(receipt.itemSubtotalPkr))
    drawSummaryRow("Delivery Charges", formatPkr(receipt.shippingTotalPkr))
    if (receipt.discountTotalPkr > 0.0) {
        val codeTag = if (receipt.couponCode.isNotBlank()) "Promo (${receipt.couponCode})" else "Discount"
        drawSummaryRow(codeTag, "-${formatPkr(receipt.discountTotalPkr)}")
    }
    canvas.drawLine(summaryLeft + 12f, sy - 10f, pageWidth - margin - 12f, sy - 10f, strokePaint)
    sy += 6f
    drawSummaryRow("TOTAL PAYABLE (COD)", formatPkr(receipt.grandTotalPkr), isTotal = true)

    // Left note next to summary
    canvas.drawText("PAYMENT INSTRUCTIONS", margin, y + 20f, sectionLabelPaint)
    canvas.drawText("• Payment Method: Cash on Delivery (COD)", margin, y + 38f, bodyPaint)
    canvas.drawText("• Please keep exact cash ready at delivery.", margin, y + 54f, bodyPaint)
    canvas.drawText("• Use Tracking ID above in Order Tracking.", margin, y + 70f, bodyPaint)
    canvas.drawText("• Support: support@shopsphere.pk", margin, y + 86f, mutedPaint)

    // Footer
    val footerY = pageHeight - 40f
    canvas.drawLine(margin, footerY - 14f, pageWidth - margin, footerY - 14f, strokePaint)
    canvas.drawText(
        "Generated electronically by ShopSphere Pakistan  •  Receipt ${receipt.receiptNumber}  •  Valid Proof of Order",
        margin,
        footerY,
        mutedPaint
    )
}

private fun wrapLine(text: String, maxChars: Int): List<String> {
    if (text.length <= maxChars) return listOf(text)
    val words = text.split(" ")
    val lines = mutableListOf<String>()
    var current = StringBuilder()
    for (w in words) {
        if (current.length + w.length + 1 > maxChars) {
            if (current.isNotEmpty()) lines += current.toString()
            current = StringBuilder(w)
        } else {
            if (current.isNotEmpty()) current.append(' ')
            current.append(w)
        }
    }
    if (current.isNotEmpty()) lines += current.toString()
    return lines
}
