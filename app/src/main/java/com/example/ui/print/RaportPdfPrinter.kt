package com.example.ui.print

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import com.example.data.model.AttendanceCalculator
import com.example.data.model.AttendanceStatus
import com.example.data.model.ClassConfig
import com.example.data.model.MonthInfo
import com.example.data.model.Student
import java.io.FileOutputStream

object RaportPdfPrinter {
    fun printStudentReport(
        context: Context,
        config: ClassConfig,
        months: List<MonthInfo>,
        student: Student,
        attendance: Map<String, Map<String, AttendanceStatus>>,
    ) {
        val activity = context.findActivity() ?: return
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "Raport_${student.nama.replace(Regex("[^a-zA-Z0-9]+"), "_")}"
        val adapter = RaportPrintAdapter(
            context = activity,
            config = config,
            months = months,
            student = student,
            attendance = attendance,
        )
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attributes)
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}

private class RaportPrintAdapter(
    private val context: Context,
    private val config: ClassConfig,
    private val months: List<MonthInfo>,
    private val student: Student,
    private val attendance: Map<String, Map<String, AttendanceStatus>>,
) : PrintDocumentAdapter() {

    private var pdfDocument: PrintedPdfDocument? = null

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?,
    ) {
        pdfDocument = PrintedPdfDocument(context, newAttributes)
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder("raport_${student.id}.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(1)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback,
    ) {
        val doc = pdfDocument ?: run {
            callback.onWriteFailed("Dokumen tidak siap")
            return
        }
        val page = doc.startPage(0)
        if (cancellationSignal?.isCanceled == true) {
            callback.onWriteCancelled()
            doc.close()
            pdfDocument = null
            return
        }

        drawReportPage(page.canvas, page.info.pageWidth.toFloat(), page.info.pageHeight.toFloat())
        doc.finishPage(page)

        try {
            FileOutputStream(destination.fileDescriptor).use { out ->
                doc.writeTo(out)
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.message)
        } finally {
            doc.close()
            pdfDocument = null
        }
    }

    private fun drawReportPage(canvas: android.graphics.Canvas, width: Float, height: Float) {
        val margin = 48f
        val contentWidth = width - margin * 2f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 11f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val centerBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.GRAY
            strokeWidth = 0.8f
            style = Paint.Style.STROKE
        }

        var y = margin + 16f
        canvas.drawText(config.sekolah.ifBlank { "Nama Sekolah" }, width / 2f, y, titlePaint)
        y += 18f
        if (months.isNotEmpty()) {
            canvas.drawText(
                "Raport kehadiran, ${months.first().longLabel} sampai ${months.last().longLabel}",
                width / 2f,
                y,
                subPaint,
            )
        }
        y += 22f
        canvas.drawLine(margin, y, width - margin, y, linePaint)
        y += 20f

        val metaRows = listOf(
            "Nama" to student.nama,
            "NIS" to student.nis.ifBlank { "-" },
            "Kelas" to config.kelas.ifBlank { "-" },
            "Tahun ajaran" to config.tahun.ifBlank { "-" },
        )
        metaRows.forEach { (k, v) ->
            canvas.drawText(k, margin, y, labelPaint)
            canvas.drawText(v, margin + 110f, y, boldPaint)
            y += 17f
        }

        y += 14f
        val colWidths = floatArrayOf(
            contentWidth * 0.36f,
            contentWidth * 0.13f,
            contentWidth * 0.13f,
            contentWidth * 0.12f,
            contentWidth * 0.12f,
            contentWidth * 0.14f,
        )
        val headers = arrayOf("Bulan", "Hadir", "Sakit", "Izin", "Alpa", "Nilai")
        val rowHeight = 24f

        fun drawRow(cells: Array<String>, isBold: Boolean) {
            var x = margin
            val baseline = y + 16f
            cells.forEachIndexed { idx, text ->
                if (idx == 0) {
                    canvas.drawText(text, x + 4f, baseline, if (isBold) boldPaint else labelPaint.apply { color = Color.BLACK })
                } else {
                    canvas.drawText(text, x + colWidths[idx] / 2f, baseline, if (isBold) centerBoldPaint else centerPaint)
                }
                x += colWidths[idx]
            }
            y += rowHeight
            canvas.drawLine(margin, y, width - margin, y, linePaint)
        }

        canvas.drawLine(margin, y, width - margin, y, linePaint)
        drawRow(headers, isBold = true)

        var totH = 0
        var totS = 0
        var totI = 0
        var totA = 0
        var totN = 0
        val stats = months.map { m ->
            val st = AttendanceCalculator.computeMonthStat(student.id, m.key, attendance, config)
            totH += st.h
            totS += st.s
            totI += st.i
            totA += st.a
            totN += st.totalDays
            m to st
        }
        stats.forEach { (m, st) ->
            drawRow(
                arrayOf(
                    m.longLabel,
                    st.h.toString(),
                    st.s.toString(),
                    st.i.toString(),
                    st.a.toString(),
                    AttendanceCalculator.formatScore(st.score),
                ),
                isBold = false,
            )
        }
        val finalScore = stats.mapNotNull { it.second.score }.let { if (it.isNotEmpty()) it.average() else null }
        drawRow(
            arrayOf(
                "Total",
                totH.toString(),
                totS.toString(),
                totI.toString(),
                totA.toString(),
                AttendanceCalculator.formatScore(finalScore),
            ),
            isBold = true,
        )

        y += 22f
        val boxGap = 12f
        val boxW = (contentWidth - boxGap * 2f) / 3f
        val boxH = 54f
        val predicate = AttendanceCalculator.computePredicate(finalScore)
        val pct = if (totN > 0) AttendanceCalculator.formatScore(totH.toDouble() / totN * 100.0) + "%" else "-%"

        val boxes = listOf(
            AttendanceCalculator.formatScore(finalScore) to "Nilai akhir",
            predicate.grade to predicate.description,
            pct to "Kehadiran",
        )
        boxes.forEachIndexed { idx, (big, cap) ->
            val bx = margin + idx * (boxW + boxGap)
            canvas.drawRect(bx, y, bx + boxW, y + boxH, linePaint)
            canvas.drawText(big, bx + boxW / 2f, y + 26f, bigPaint)
            canvas.drawText(cap, bx + boxW / 2f, y + 43f, subPaint)
        }

        y += boxH + 40f
        val sigCenterX = width - margin - 80f
        canvas.drawText("Wali kelas", sigCenterX, y, subPaint)
        y += 52f
        canvas.drawText(config.wali.ifBlank { "................" }, sigCenterX, y, centerBoldPaint)
    }
}
