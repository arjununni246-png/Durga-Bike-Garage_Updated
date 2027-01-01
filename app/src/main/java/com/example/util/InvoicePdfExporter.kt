package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.BikeJobEntity
import com.example.data.formatRupees
import java.io.File
import java.io.FileOutputStream

object InvoicePdfExporter {

    fun generateAndShareInvoice(context: Context, job: BikeJobEntity): Boolean {
        return try {
            val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
            val safeCode = job.jobCode.replace("#", "").replace("-", "_")
            val file = File(dir, "Invoice_$safeCode.pdf")

            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            val crimsonPaint = Paint().apply {
                color = Color.parseColor("#6C0008")
                isAntiAlias = true
            }
            val darkPaint = Paint().apply {
                color = Color.parseColor("#1A1C1E")
                textSize = 14f
                isAntiAlias = true
            }
            val mutedPaint = Paint().apply {
                color = Color.parseColor("#4B5563")
                textSize = 12f
                isAntiAlias = true
            }
            val boldPaint = Paint().apply {
                color = Color.parseColor("#1A1C1E")
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val headerTitlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val headerSubPaint = Paint().apply {
                color = Color.parseColor("#FFEDEB")
                textSize = 12f
                isAntiAlias = true
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#D1D5DB")
                strokeWidth = 1f
            }

            // Header bar
            canvas.drawRect(0f, 0f, 595f, 110f, crimsonPaint)
            canvas.drawText("DURGA BIKE GARAGE", 40f, 52f, headerTitlePaint)
            canvas.drawText("Multi-Brand 2W Service & Repair Portal", 40f, 76f, headerSubPaint)
            canvas.drawText(job.invoiceCode, 440f, 52f, headerSubPaint)
            canvas.drawText(job.jobCode, 440f, 72f, headerSubPaint)

            var y = 152f
            canvas.drawText("Customer & Vehicle Details", 40f, y, boldPaint)
            y += 26f
            canvas.drawText("Customer: ${job.customerName} (${job.customerPhone})", 40f, y, darkPaint)
            y += 22f
            canvas.drawText("Vehicle: ${job.fullVehicleTitle}  •  ${job.vehicleNumber}", 40f, y, darkPaint)
            y += 22f
            canvas.drawText("Odometer: ${job.odometerKm} km  •  Serviced by: ${job.workerName}", 40f, y, mutedPaint)
            y += 22f
            canvas.drawText("Status: ${job.jobStatus.label}  •  Payment: ${job.parsedPaymentMethod.label}", 40f, y, mutedPaint)

            y += 28f
            canvas.drawLine(40f, y, 555f, y, linePaint)
            y += 28f

            canvas.drawText("Service / Part", 40f, y, boldPaint)
            canvas.drawText("Amount", 490f, y, boldPaint)
            y += 14f
            canvas.drawLine(40f, y, 555f, y, linePaint)
            y += 26f

            job.lineItems.forEach { item ->
                canvas.drawText(item.name, 40f, y, darkPaint)
                canvas.drawText(formatRupees(item.price), 490f, y, darkPaint)
                y += 26f
            }

            y += 10f
            canvas.drawLine(40f, y, 555f, y, linePaint)
            y += 32f

            boldPaint.textSize = 18f
            canvas.drawText("Total Payable", 40f, y, boldPaint)
            val totalPaint = Paint(boldPaint).apply { color = Color.parseColor("#6C0008") }
            canvas.drawText(formatRupees(job.totalBill), 475f, y, totalPaint)

            y += 56f
            canvas.drawText("Thank you for servicing your two-wheeler with Durga Bike Garage.", 40f, y, mutedPaint)

            document.finishPage(page)
            FileOutputStream(file).use { document.writeTo(it) }
            document.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Durga Bike Garage Invoice ${job.invoiceCode}")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Invoice ${job.invoiceCode} for ${job.fullVehicleTitle} (${job.vehicleNumber}) — Total: ${formatRupees(job.totalBill)}"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Invoice PDF"))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareTextMessage(context: Context, subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, subject))
    }
}
