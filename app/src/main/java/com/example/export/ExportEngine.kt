package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.astro.AppLanguage
import com.example.astro.AstroConstants
import com.example.astro.ChartCalculation
import com.example.astro.Graha
import com.example.astro.PlanetaryPosition
import com.example.astro.VimshottariDashaEngine
import com.example.astro.VimshottariTree
import com.example.data.LocalDateTimeParts
import com.example.data.LocationAndTimezoneService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class ExportFormat { PNG, PDF }

data class ExportPayload(
    val profileName: String?,
    val dateTime: LocalDateTimeParts,
    val utcOffsetMinutes: Int,
    val ianaTimezone: String,
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val chart: ChartCalculation,
    val dashaTree: VimshottariTree,
    val nowEpochMillis: Long,
    val isDarkTheme: Boolean,
    val language: AppLanguage
)

@Immutable
data class GeneratedExportFile(
    val file: File,
    val fileName: String,
    val mimeType: String,
    val format: ExportFormat
)

/**
 * 100% offline native Canvas PNG & 2-Page A4 Portrait PDF exporter using bundled Montserrat,
 * Plus Jakarta Sans, and Noto Sans Tamil fonts.
 */
object ExportEngine {

    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842
    private const val PNG_WIDTH_PX = 1440
    private const val PNG_HEIGHT_PX = 2040

    private data class ExportPalette(
        val bg: Int,
        val cardBg: Int,
        val elevatedBg: Int,
        val border: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val accentGold: Int,
        val accentIndigo: Int,
        val lagnaLine: Int,
        val rowStripe: Int
    )

    private fun palette(isDark: Boolean): ExportPalette = if (isDark) {
        ExportPalette(
            bg = Color.parseColor("#0B0F19"),
            cardBg = Color.parseColor("#111827"),
            elevatedBg = Color.parseColor("#161F33"),
            border = Color.parseColor("#243047"),
            textPrimary = Color.parseColor("#F8FAFC"),
            textSecondary = Color.parseColor("#94A3B8"),
            accentGold = Color.parseColor("#F59E0B"),
            accentIndigo = Color.parseColor("#818CF8"),
            lagnaLine = Color.parseColor("#06B6D4"),
            rowStripe = Color.parseColor("#131C2E")
        )
    } else {
        ExportPalette(
            bg = Color.parseColor("#FFFFFF"),
            cardBg = Color.parseColor("#F8FAFC"),
            elevatedBg = Color.parseColor("#F1F5F9"),
            border = Color.parseColor("#CBD5E1"),
            textPrimary = Color.parseColor("#0F172A"),
            textSecondary = Color.parseColor("#475569"),
            accentGold = Color.parseColor("#D97706"),
            accentIndigo = Color.parseColor("#4338CA"),
            lagnaLine = Color.parseColor("#0891B2"),
            rowStripe = Color.parseColor("#F8FAFC")
        )
    }

    private class Fonts(context: Context, language: AppLanguage) {
        private val mont = ResourcesCompat.getFont(context, R.font.montserrat) ?: Typeface.SANS_SERIF
        private val jakarta = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        private val tamil = ResourcesCompat.getFont(context, R.font.noto_sans_tamil) ?: Typeface.SANS_SERIF

        val headingBold: Typeface = Typeface.create(if (language == AppLanguage.TA) tamil else mont, Typeface.BOLD)
        val bodyNormal: Typeface = Typeface.create(if (language == AppLanguage.TA) tamil else jakarta, Typeface.NORMAL)
        val bodyBold: Typeface = Typeface.create(if (language == AppLanguage.TA) tamil else jakarta, Typeface.BOLD)
        val numericBold: Typeface = Typeface.create(jakarta, Typeface.BOLD)
        val numericNormal: Typeface = Typeface.create(jakarta, Typeface.NORMAL)
    }

    private fun buildFileBaseName(payload: ExportPayload): String {
        val raw = payload.profileName?.trim().takeIf { !it.isNullOrBlank() }
            ?: "%04d%02d%02d_%02d%02d".format(
                Locale.US,
                payload.dateTime.year, payload.dateTime.month, payload.dateTime.day,
                payload.dateTime.hour, payload.dateTime.minute
            )
        val safe = raw.replace(Regex("[^A-Za-z0-9_-]+"), "_").trim('_').ifBlank { "Chart" }
        return "Thirukanidha_Chart_$safe"
    }

    suspend fun generateExport(
        context: Context,
        payload: ExportPayload,
        format: ExportFormat
    ): GeneratedExportFile = withContext(Dispatchers.Default) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val base = buildFileBaseName(payload)
        val fonts = Fonts(context, payload.language)

        if (format == ExportFormat.PNG) {
            val fileName = "$base.png"
            val outFile = File(dir, fileName)
            val bmp = Bitmap.createBitmap(PNG_WIDTH_PX, PNG_HEIGHT_PX, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawPage1HoroscopeSummary(
                canvas = canvas,
                width = PNG_WIDTH_PX.toFloat(),
                height = PNG_HEIGHT_PX.toFloat(),
                payload = payload,
                fonts = fonts,
                isPdf = false
            )
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            bmp.recycle()
            GeneratedExportFile(outFile, fileName, "image/png", ExportFormat.PNG)
        } else {
            val fileName = "$base.pdf"
            val outFile = File(dir, fileName)
            val pdf = PdfDocument()

            // Page 1: Full Vertical Portrait Horoscope Summary
            val p1Info = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, 1).create()
            val p1 = pdf.startPage(p1Info)
            drawPage1HoroscopeSummary(
                canvas = p1.canvas,
                width = A4_WIDTH_PT.toFloat(),
                height = A4_HEIGHT_PT.toFloat(),
                payload = payload,
                fonts = fonts,
                isPdf = true
            )
            pdf.finishPage(p1)

            // Page 2: Vimshottari Mahadasha Timeline (9 rows ONLY)
            val p2Info = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, 2).create()
            val p2 = pdf.startPage(p2Info)
            drawPage2MahadashaTimeline(
                canvas = p2.canvas,
                width = A4_WIDTH_PT.toFloat(),
                height = A4_HEIGHT_PT.toFloat(),
                payload = payload,
                fonts = fonts
            )
            pdf.finishPage(p2)

            FileOutputStream(outFile).use { fos ->
                pdf.writeTo(fos)
            }
            pdf.close()
            GeneratedExportFile(outFile, fileName, "application/pdf", ExportFormat.PDF)
        }
    }

    /**
     * Zero-permission Save to Device (Downloads via MediaStore on API 29+, app downloads on API 24-28).
     */
    suspend fun saveToDeviceDownloads(
        context: Context,
        exported: GeneratedExportFile
    ): String = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, exported.fileName)
                put(MediaStore.Downloads.MIME_TYPE, exported.mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/ThirukanidhaJyotish")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create MediaStore record")
            resolver.openOutputStream(uri)?.use { out ->
                exported.file.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Downloads/ThirukanidhaJyotish/${exported.fileName}"
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            val dest = File(dir, exported.fileName)
            exported.file.copyTo(dest, overwrite = true)
            dest.absolutePath
        }
    }

    fun launchShareIntent(context: Context, exported: GeneratedExportFile) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            exported.file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = exported.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, exported.fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, context.getString(R.string.share_export_chooser_title))
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private fun drawPage1HoroscopeSummary(
        canvas: Canvas,
        width: Float,
        height: Float,
        payload: ExportPayload,
        fonts: Fonts,
        isPdf: Boolean
    ) {
        val pal = palette(payload.isDarkTheme)
        val lang = payload.language
        val scale = width / 595f // Design in normalized A4 points, scaled cleanly to PNG or PDF!
        fun pt(v: Float) = v * scale

        canvas.drawColor(pal.bg)

        val margin = pt(26f)
        val contentWidth = width - margin * 2f
        var y = margin

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // ---- HEADER ----
        val headerHeight = pt(if (!payload.profileName.isNullOrBlank()) 82f else 68f)
        paint.color = pal.cardBg
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(RectF(margin, y, width - margin, y + headerHeight), pt(10f), pt(10f), paint)
        paint.color = pal.border
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = pt(1f)
        canvas.drawRoundRect(RectF(margin, y, width - margin, y + headerHeight), pt(10f), pt(10f), paint)

        paint.style = Paint.Style.FILL
        paint.color = pal.accentGold
        paint.typeface = fonts.headingBold
        paint.textSize = pt(14f)
        paint.textAlign = Paint.Align.CENTER
        val brandTitle = if (lang == AppLanguage.TA) "திருக்கணித ஜோதிடம்" else "THIRUKANIDHA JYOTISH"
        var hy = y + pt(20f)
        canvas.drawText(brandTitle, width / 2f, hy, paint)

        if (!payload.profileName.isNullOrBlank()) {
            hy += pt(15f)
            paint.color = pal.textPrimary
            paint.textSize = pt(11.5f)
            canvas.drawText(payload.profileName, width / 2f, hy, paint)
        }

        hy += pt(14f)
        paint.color = pal.textPrimary
        paint.typeface = fonts.numericBold
        paint.textSize = pt(9.5f)
        val dtStr = "%02d/%02d/%04d  %02d:%02d:%02d".format(
            Locale.US,
            payload.dateTime.day, payload.dateTime.month, payload.dateTime.year,
            payload.dateTime.hour, payload.dateTime.minute, payload.dateTime.second
        )
        val tzStr = "${LocationAndTimezoneService.formatUtcOffset(payload.utcOffsetMinutes)} • ${payload.ianaTimezone}"
        canvas.drawText("$dtStr  |  $tzStr", width / 2f, hy, paint)

        hy += pt(13f)
        paint.color = pal.textSecondary
        paint.typeface = fonts.bodyNormal
        paint.textSize = pt(8.5f)
        val coordStr = "${"%.4f".format(Locale.US, payload.latitude)}°, ${"%.4f".format(Locale.US, payload.longitude)}°"
        val ayanStr = if (lang == AppLanguage.TA) payload.chart.ayanamsaType.taShort else payload.chart.ayanamsaType.enName
        val nodeStr = if (lang == AppLanguage.TA) payload.chart.nodeType.taName else payload.chart.nodeType.enName
        canvas.drawText("${payload.cityName} ($coordStr)  •  $ayanStr  •  $nodeStr", width / 2f, hy, paint)

        y += headerHeight + pt(12f)

        // ---- 1:1 SQUARE SOUTH INDIAN D1 RASI CHART ----
        val chartSize = minOf(contentWidth * 0.72f, pt(344f))
        val chartLeft = (width - chartSize) / 2f
        drawSouthIndianChart(
            canvas = canvas,
            left = chartLeft,
            top = y,
            size = chartSize,
            payload = payload,
            pal = pal,
            fonts = fonts,
            scale = scale
        )
        y += chartSize + pt(12f)

        // ---- FULL-WIDTH PLANETARY POSITIONS TABLE ----
        val tableTop = y
        val rowH = pt(21.5f)
        val headerRowH = pt(22f)
        val tableH = headerRowH + rowH * payload.chart.positions.size
        paint.color = pal.cardBg
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(RectF(margin, tableTop, width - margin, tableTop + tableH), pt(8f), pt(8f), paint)
        paint.color = pal.border
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = pt(1f)
        canvas.drawRoundRect(RectF(margin, tableTop, width - margin, tableTop + tableH), pt(8f), pt(8f), paint)

        // Table Header Bar
        paint.style = Paint.Style.FILL
        paint.color = pal.elevatedBg
        canvas.drawRoundRect(RectF(margin, tableTop, width - margin, tableTop + headerRowH), pt(8f), pt(8f), paint)

        val colX = floatArrayOf(
            margin + pt(10f),          // Planet
            margin + contentWidth * 0.21f, // Rasi
            margin + contentWidth * 0.39f, // Degree
            margin + contentWidth * 0.56f, // Nakshatra / Pada
            margin + contentWidth * 0.81f  // Dignity
        )
        val headers = if (lang == AppLanguage.TA) {
            arrayOf("கிரகம்", "ராசி", "பாகை", "நட்சத்திரம் / பாதம்", "நிலை")
        } else {
            arrayOf("Planet", "Rasi", "Degree", "Nakshatra / Pada", "Dignity")
        }

        paint.color = pal.textSecondary
        paint.typeface = fonts.headingBold
        paint.textSize = pt(8.5f)
        paint.textAlign = Paint.Align.LEFT
        val hdrTextY = tableTop + headerRowH * 0.68f
        for (i in headers.indices) {
            canvas.drawText(headers[i], colX[i], hdrTextY, paint)
        }

        var ry = tableTop + headerRowH
        payload.chart.positions.forEachIndexed { idx, pos ->
            if (idx % 2 == 1) {
                paint.style = Paint.Style.FILL
                paint.color = pal.rowStripe
                canvas.drawRect(margin + pt(1f), ry, width - margin - pt(1f), ry + rowH, paint)
            }
            paint.style = Paint.Style.STROKE
            paint.color = pal.border
            paint.strokeWidth = pt(0.5f)
            canvas.drawLine(margin, ry, width - margin, ry, paint)

            val textY = ry + rowH * 0.68f
            paint.style = Paint.Style.FILL

            // Planet dot + name
            val gColor = pos.graha.badgeColorHex.toInt()
            paint.color = gColor
            canvas.drawCircle(colX[0] + pt(4f), ry + rowH * 0.5f, pt(3.2f), paint)
            paint.color = pal.textPrimary
            paint.typeface = fonts.bodyBold
            paint.textSize = pt(8.5f)
            val rSuffix = if (pos.isRetrograde) (if (lang == AppLanguage.TA) " (வ)" else " (R)") else ""
            canvas.drawText(pos.graha.displayName(lang) + rSuffix, colX[0] + pt(11f), textY, paint)

            // Rasi
            paint.typeface = fonts.bodyNormal
            canvas.drawText(pos.rasi.name(lang), colX[1], textY, paint)

            // Degree
            paint.typeface = fonts.numericNormal
            canvas.drawText(pos.formatDms(), colX[2], textY, paint)

            // Nakshatra / Pada
            paint.typeface = fonts.bodyNormal
            val nakText = "${pos.nakshatra.name(lang)} (${pos.pada})"
            canvas.drawText(nakText, colX[3], textY, paint)

            // Dignity Pill
            val digLabel = pos.dignity.label(lang)
            val digColor = pos.dignity.colorHex.toInt()
            if (pos.graha == Graha.LAGNA) {
                paint.color = pal.textSecondary
                canvas.drawText(digLabel, colX[4], textY, paint)
            } else {
                paint.color = applyAlpha(digColor, if (payload.isDarkTheme) 48 else 32)
                val pillRect = RectF(colX[4], ry + pt(3.5f), width - margin - pt(8f), ry + rowH - pt(3.5f))
                canvas.drawRoundRect(pillRect, pt(4f), pt(4f), paint)
                paint.color = if (payload.isDarkTheme) lightenColor(digColor) else darkenColor(digColor)
                paint.typeface = fonts.bodyBold
                paint.textSize = pt(7.8f)
                paint.textAlign = Paint.Align.CENTER
                canvas.drawText(digLabel, pillRect.centerX(), ry + rowH * 0.66f, paint)
                paint.textAlign = Paint.Align.LEFT
            }
            ry += rowH
        }

        y = tableTop + tableH + pt(10f)

        // ---- BOTTOM FOOTER (Birth Star, Balance at Birth, Active Dasha) ----
        val footerBottom = (height - margin).coerceAtLeast(y + pt(46f))
        val footerRect = RectF(margin, y, width - margin, footerBottom)
        paint.style = Paint.Style.FILL
        paint.color = pal.elevatedBg
        canvas.drawRoundRect(footerRect, pt(8f), pt(8f), paint)
        paint.style = Paint.Style.STROKE
        paint.color = pal.border
        paint.strokeWidth = pt(1f)
        canvas.drawRoundRect(footerRect, pt(8f), pt(8f), paint)

        val bal = payload.dashaTree.balanceAtBirth
        val activePath = VimshottariDashaEngine.findActiveAntaramPath(payload.dashaTree, payload.nowEpochMillis)
        val starStr = "${payload.dashaTree.birthNakshatra.name(lang)} (${if (lang == AppLanguage.TA) "பாதம்" else "Pada"} ${payload.dashaTree.birthPada})"
        val balStr = if (lang == AppLanguage.TA) {
            "${bal.lord.taName} தசை இருப்பு: ${bal.years}ஆ ${bal.months}மா ${bal.days}நா"
        } else {
            "Balance: ${bal.lord.enName} ${bal.years}y ${bal.months}m ${bal.days}d"
        }
        val activeStr = if (activePath != null) {
            val prefix = if (lang == AppLanguage.TA) "நடப்பு தசை: " else "Active Dasha: "
            prefix + "${activePath.maha.lord.displayName(lang)} → ${activePath.bhukti.lord.displayName(lang)} → ${activePath.antaram.lord.displayName(lang)}"
        } else {
            ""
        }

        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.color = pal.textPrimary
        paint.typeface = fonts.bodyBold
        paint.textSize = pt(9f)
        val line1Y = footerRect.top + footerRect.height() * 0.40f
        canvas.drawText("$starStr   •   $balStr", footerRect.centerX(), line1Y, paint)

        if (activeStr.isNotBlank()) {
            paint.color = pal.accentGold
            paint.textSize = pt(9f)
            val line2Y = footerRect.top + footerRect.height() * 0.76f
            canvas.drawText(activeStr, footerRect.centerX(), line2Y, paint)
        }
        if (!isPdf) {
            // Subtle bottom watermark line in PNG already covered by header/footer
        }
    }

    private fun drawSouthIndianChart(
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        payload: ExportPayload,
        pal: ExportPalette,
        fonts: Fonts,
        scale: Float
    ) {
        fun pt(v: Float) = v * scale
        val lang = payload.language
        val cell = size / 4f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Outer card
        paint.style = Paint.Style.FILL
        paint.color = pal.cardBg
        canvas.drawRoundRect(RectF(left, top, left + size, top + size), pt(6f), pt(6f), paint)

        val byRasi: Map<Int, List<PlanetaryPosition>> = payload.chart.positions.groupBy { it.rasiIndex }
        val lagnaRasi = payload.chart.lagna.rasiIndex

        for (r in 0..3) {
            for (c in 0..3) {
                val rasiIdx = AstroConstants.SOUTH_INDIAN_GRID[r][c]
                if (rasiIdx == -1) continue
                val x0 = left + c * cell
                val y0 = top + r * cell
                val x1 = x0 + cell
                val y1 = y0 + cell

                paint.style = Paint.Style.STROKE
                paint.color = pal.border
                paint.strokeWidth = pt(1f)
                canvas.drawRect(x0, y0, x1, y1, paint)

                // Classic South Indian double diagonal corner strokes in Lagna cell
                if (rasiIdx == lagnaRasi) {
                    paint.color = pal.lagnaLine
                    paint.strokeWidth = pt(1.3f)
                    val d1 = cell * 0.22f
                    val d2 = cell * 0.32f
                    canvas.drawLine(x0, y0 + d1, x0 + d1, y0, paint)
                    canvas.drawLine(x0, y0 + d2, x0 + d2, y0, paint)
                }

                // Rasi short name top-right
                paint.style = Paint.Style.FILL
                paint.color = pal.textSecondary
                paint.typeface = fonts.headingBold
                paint.textSize = pt(6.5f)
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText(
                    AstroConstants.RASIS[rasiIdx].shortName(lang),
                    x1 - pt(4f),
                    y0 + pt(9f),
                    paint
                )

                // Planet badges centered inside cell
                val bodies = byRasi[rasiIdx].orEmpty()
                if (bodies.isNotEmpty()) {
                    val cols = if (bodies.size <= 2) 1 else 2
                    val rows = (bodies.size + cols - 1) / cols
                    val pillH = when {
                        bodies.size == 1 -> pt(19f)
                        bodies.size == 2 -> pt(16f)
                        else -> pt(13.5f)
                    }
                    val fontSize = when {
                        bodies.size == 1 -> pt(9.5f)
                        bodies.size == 2 -> pt(8.5f)
                        else -> pt(7.2f)
                    }
                    val gapY = pt(3f)
                    val totalH = rows * pillH + (rows - 1) * gapY
                    val startY = y0 + pt(12f) + ((cell - pt(14f)) - totalH) / 2f

                    bodies.forEachIndexed { i, pos ->
                        val br = i / cols
                        val bc = i % cols
                        val slotW = (cell - pt(10f)) / cols
                        val px0 = x0 + pt(5f) + bc * slotW + pt(1.5f)
                        val px1 = px0 + slotW - pt(3f)
                        val py0 = startY + br * (pillH + gapY)
                        val py1 = py0 + pillH
                        val gCol = pos.graha.badgeColorHex.toInt()
                        paint.color = applyAlpha(gCol, if (payload.isDarkTheme) 62 else 36)
                        canvas.drawRoundRect(RectF(px0, py0, px1, py1), pt(4f), pt(4f), paint)

                        paint.style = Paint.Style.STROKE
                        paint.color = applyAlpha(gCol, 190)
                        paint.strokeWidth = pt(0.8f)
                        canvas.drawRoundRect(RectF(px0, py0, px1, py1), pt(4f), pt(4f), paint)

                        paint.style = Paint.Style.FILL
                        paint.color = if (payload.isDarkTheme) lightenColor(gCol) else darkenColor(gCol)
                        paint.typeface = fonts.bodyBold
                        paint.textSize = fontSize
                        paint.textAlign = Paint.Align.CENTER
                        val retroTag = if (pos.isRetrograde) (if (lang == AppLanguage.TA) "(வ)" else "(R)") else ""
                        canvas.drawText(
                            pos.graha.shortLabel(lang) + retroTag,
                            (px0 + px1) / 2f,
                            py0 + pillH * 0.72f,
                            paint
                        )
                    }
                }
            }
        }

        // Center 2x2 Courtyard
        val cx0 = left + cell
        val cy0 = top + cell
        val cx1 = cx0 + cell * 2f
        val cy1 = cy0 + cell * 2f
        paint.style = Paint.Style.FILL
        paint.color = pal.elevatedBg
        canvas.drawRect(cx0, cy0, cx1, cy1, paint)
        paint.style = Paint.Style.STROKE
        paint.color = pal.border
        paint.strokeWidth = pt(1.2f)
        canvas.drawRect(cx0, cy0, cx1, cy1, paint)

        val midX = (cx0 + cx1) / 2f
        val midY = (cy0 + cy1) / 2f
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER

        paint.color = pal.accentGold
        paint.typeface = fonts.headingBold
        paint.textSize = pt(12f)
        canvas.drawText(
            if (lang == AppLanguage.TA) "D1 ராசி கட்டம்" else "D1 Rasi Chart",
            midX, midY - pt(18f), paint
        )

        paint.color = pal.textPrimary
        paint.typeface = fonts.numericBold
        paint.textSize = pt(8.8f)
        canvas.drawText(
            "%02d/%02d/%04d  %02d:%02d".format(
                Locale.US,
                payload.dateTime.day, payload.dateTime.month, payload.dateTime.year,
                payload.dateTime.hour, payload.dateTime.minute
            ),
            midX, midY + pt(2f), paint
        )

        paint.color = pal.textSecondary
        paint.typeface = fonts.bodyNormal
        paint.textSize = pt(8f)
        canvas.drawText(payload.cityName, midX, midY + pt(18f), paint)
        canvas.drawText(
            if (lang == AppLanguage.TA) payload.chart.ayanamsaType.taShort else payload.chart.ayanamsaType.enName,
            midX, midY + pt(32f), paint
        )

        // Outer crisp border
        paint.style = Paint.Style.STROKE
        paint.color = pal.accentGold
        paint.strokeWidth = pt(1.5f)
        canvas.drawRoundRect(RectF(left, top, left + size, top + size), pt(6f), pt(6f), paint)
    }

    /**
     * PDF Page 2: Vimshottari Mahadasha Timeline (9 rows ONLY — no Bhuktis or Antarams).
     */
    private fun drawPage2MahadashaTimeline(
        canvas: Canvas,
        width: Float,
        height: Float,
        payload: ExportPayload,
        fonts: Fonts
    ) {
        val pal = palette(payload.isDarkTheme)
        val lang = payload.language
        val margin = 32f
        val contentWidth = width - margin * 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        canvas.drawColor(pal.bg)

        // Header Card
        var y = margin
        val headerH = 104f
        paint.style = Paint.Style.FILL
        paint.color = pal.cardBg
        canvas.drawRoundRect(RectF(margin, y, width - margin, y + headerH), 10f, 10f, paint)
        paint.style = Paint.Style.STROKE
        paint.color = pal.border
        paint.strokeWidth = 1f
        canvas.drawRoundRect(RectF(margin, y, width - margin, y + headerH), 10f, 10f, paint)

        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.color = pal.accentGold
        paint.typeface = fonts.headingBold
        paint.textSize = 15f
        val title = if (lang == AppLanguage.TA) {
            "விம்ஷோத்தரி மகா தசை அட்டவணை (120 ஆண்டுகள்)"
        } else {
            "VIMSHOTTARI MAHADASHA TIMELINE (120 YEARS)"
        }
        canvas.drawText(title, width / 2f, y + 26f, paint)

        val profileLine = listOfNotNull(
            payload.profileName?.takeIf { it.isNotBlank() },
            "%02d/%02d/%04d  %02d:%02d:%02d (%s)".format(
                Locale.US,
                payload.dateTime.day, payload.dateTime.month, payload.dateTime.year,
                payload.dateTime.hour, payload.dateTime.minute, payload.dateTime.second,
                LocationAndTimezoneService.formatUtcOffset(payload.utcOffsetMinutes)
            )
        ).joinToString("  •  ")
        paint.color = pal.textPrimary
        paint.typeface = fonts.bodyBold
        paint.textSize = 10f
        canvas.drawText(profileLine, width / 2f, y + 48f, paint)

        val starLine = if (lang == AppLanguage.TA) {
            "ஜென்ம நட்சத்திரம்: ${payload.dashaTree.birthNakshatra.taName} (பாதம் ${payload.dashaTree.birthPada})"
        } else {
            "Birth Nakshatra: ${payload.dashaTree.birthNakshatra.enName} (Pada ${payload.dashaTree.birthPada})"
        }
        paint.color = pal.textSecondary
        paint.typeface = fonts.bodyNormal
        paint.textSize = 9.5f
        canvas.drawText(starLine, width / 2f, y + 68f, paint)

        val bal = payload.dashaTree.balanceAtBirth
        val balLine = if (lang == AppLanguage.TA) {
            "ஜென்ம தசை இருப்பு: ${bal.lord.taName} — ${bal.years} ஆண்டுகள், ${bal.months} மாதங்கள், ${bal.days} நாட்கள்"
        } else {
            "Balance of Dasha at Birth: ${bal.lord.enName} — ${bal.years} Years, ${bal.months} Months, ${bal.days} Days"
        }
        paint.color = pal.accentIndigo
        paint.typeface = fonts.bodyBold
        paint.textSize = 9.5f
        canvas.drawText(balLine, width / 2f, y + 88f, paint)

        y += headerH + 22f

        // 9-Row Mahadasha Table
        val headerRowH = 30f
        val rowH = 54f
        val tableH = headerRowH + rowH * payload.dashaTree.mahadashas.size

        paint.style = Paint.Style.FILL
        paint.color = pal.cardBg
        canvas.drawRoundRect(RectF(margin, y, width - margin, y + tableH), 10f, 10f, paint)
        paint.style = Paint.Style.STROKE
        paint.color = pal.border
        paint.strokeWidth = 1f
        canvas.drawRoundRect(RectF(margin, y, width - margin, y + tableH), 10f, 10f, paint)

        paint.style = Paint.Style.FILL
        paint.color = pal.elevatedBg
        canvas.drawRoundRect(RectF(margin, y, width - margin, y + headerRowH), 10f, 10f, paint)

        val colX = floatArrayOf(
            margin + 12f,                  // #
            margin + contentWidth * 0.08f, // Mahadasha Lord
            margin + contentWidth * 0.34f, // Start Date
            margin + contentWidth * 0.51f, // End Date
            margin + contentWidth * 0.67f, // Duration
            margin + contentWidth * 0.78f  // Status
        )
        val headers = if (lang == AppLanguage.TA) {
            arrayOf("#", "மகா தசை அதிபதி", "தொடக்கம்", "முடிவு", "காலம்", "நிலை")
        } else {
            arrayOf("#", "Mahadasha Lord", "Start Date", "End Date", "Duration", "Status")
        }

        paint.color = pal.textSecondary
        paint.typeface = fonts.headingBold
        paint.textSize = 8.5f
        paint.textAlign = Paint.Align.LEFT
        for (i in headers.indices) {
            canvas.drawText(headers[i], colX[i], y + 19f, paint)
        }

        val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        fun fmtDate(epochMs: Long): String = dateFmt.format(Date(epochMs + payload.utcOffsetMinutes * 60_000L))

        var ry = y + headerRowH
        payload.dashaTree.mahadashas.forEachIndexed { idx, node ->
            val isActive = node.contains(payload.nowEpochMillis)
            val isCompleted = payload.nowEpochMillis >= node.endMillis

            if (isActive) {
                paint.style = Paint.Style.FILL
                paint.color = applyAlpha(pal.accentGold, if (payload.isDarkTheme) 36 else 28)
                canvas.drawRect(margin + 1f, ry, width - margin - 1f, ry + rowH, paint)
            } else if (idx % 2 == 1) {
                paint.style = Paint.Style.FILL
                paint.color = pal.rowStripe
                canvas.drawRect(margin + 1f, ry, width - margin - 1f, ry + rowH, paint)
            }

            paint.style = Paint.Style.STROKE
            paint.color = pal.border
            paint.strokeWidth = 0.6f
            canvas.drawLine(margin, ry, width - margin, ry, paint)

            val centerY = ry + rowH * 0.56f
            paint.style = Paint.Style.FILL

            // # (1..9)
            paint.color = pal.textSecondary
            paint.typeface = fonts.numericBold
            paint.textSize = 9.5f
            canvas.drawText("${idx + 1}", colX[0], centerY, paint)

            // Color-coded Lord pill
            val gCol = node.lord.badgeColorHex.toInt()
            val pillRect = RectF(colX[1], ry + 14f, colX[2] - 12f, ry + rowH - 14f)
            paint.color = applyAlpha(gCol, if (payload.isDarkTheme) 56 else 34)
            canvas.drawRoundRect(pillRect, 6f, 6f, paint)
            paint.style = Paint.Style.STROKE
            paint.color = applyAlpha(gCol, 200)
            paint.strokeWidth = 0.9f
            canvas.drawRoundRect(pillRect, 6f, 6f, paint)
            paint.style = Paint.Style.FILL
            paint.color = if (payload.isDarkTheme) lightenColor(gCol) else darkenColor(gCol)
            paint.typeface = fonts.bodyBold
            paint.textSize = 9.2f
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(node.lord.displayName(lang), pillRect.centerX(), centerY, paint)
            paint.textAlign = Paint.Align.LEFT

            // Start & End Date
            paint.color = pal.textPrimary
            paint.typeface = fonts.numericNormal
            paint.textSize = 9f
            canvas.drawText(fmtDate(node.startMillis), colX[2], centerY, paint)
            canvas.drawText(fmtDate(node.endMillis), colX[3], centerY, paint)

            // Duration
            val durStr = "%.1fy".format(Locale.US, node.durationYears)
            paint.color = pal.textSecondary
            canvas.drawText(durStr, colX[4], centerY, paint)

            // Status
            val statusX = colX[5]
            val statusRight = width - margin - 10f
            when {
                isActive -> {
                    val pct = (node.progressFraction(payload.nowEpochMillis) * 100f).toInt()
                    paint.color = pal.accentGold
                    paint.typeface = fonts.bodyBold
                    paint.textSize = 8.5f
                    val activeLabel = if (lang == AppLanguage.TA) "நடப்பு ($pct%)" else "Active Now ($pct%)"
                    canvas.drawText(activeLabel, statusX, ry + 22f, paint)

                    // Progress Bar
                    val barRect = RectF(statusX, ry + 30f, statusRight, ry + 37f)
                    paint.color = pal.border
                    canvas.drawRoundRect(barRect, 3.5f, 3.5f, paint)
                    val fillW = barRect.width() * node.progressFraction(payload.nowEpochMillis)
                    paint.color = pal.accentGold
                    canvas.drawRoundRect(
                        RectF(barRect.left, barRect.top, barRect.left + fillW, barRect.bottom),
                        3.5f, 3.5f, paint
                    )
                }
                isCompleted -> {
                    paint.color = pal.textSecondary
                    paint.typeface = fonts.bodyNormal
                    paint.textSize = 8.8f
                    canvas.drawText(if (lang == AppLanguage.TA) "முடிந்தது" else "Completed", statusX, centerY, paint)
                }
                else -> {
                    paint.color = pal.accentIndigo
                    paint.typeface = fonts.bodyNormal
                    paint.textSize = 8.8f
                    canvas.drawText(if (lang == AppLanguage.TA) "வரவிருப்பது" else "Upcoming", statusX, centerY, paint)
                }
            }

            ry += rowH
        }

        // Page 2 Footer
        paint.style = Paint.Style.FILL
        paint.color = pal.textSecondary
        paint.typeface = fonts.bodyNormal
        paint.textSize = 8.5f
        paint.textAlign = Paint.Align.CENTER
        val footerNote = if (lang == AppLanguage.TA) {
            "திருக்கணித ஜோதிடம் • VSOP87 / Meeus வானியல் கணக்கீடு • பக்கம் 2 / 2"
        } else {
            "Thirukanidha Jyotish • Pure Client-Side VSOP87 / Meeus Ephemeris • Page 2 of 2"
        }
        canvas.drawText(footerNote, width / 2f, height - 24f, paint)
    }

    private fun applyAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun lightenColor(color: Int): Int {
        val r = (Color.red(color) + (255 - Color.red(color)) * 0.42f).toInt().coerceIn(0, 255)
        val g = (Color.green(color) + (255 - Color.green(color)) * 0.42f).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) + (255 - Color.blue(color)) * 0.42f).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun darkenColor(color: Int): Int {
        val r = (Color.red(color) * 0.72f).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * 0.72f).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * 0.72f).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}
