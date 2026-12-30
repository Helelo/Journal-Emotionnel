package com.pksoftware.emotions.pdf

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.withScale
import androidx.core.graphics.withTranslation
import com.pksoftware.emotions.data.ALL_EQUAL
import com.pksoftware.emotions.data.NOTE
import com.pksoftware.emotions.data.NO_YES
import com.pksoftware.emotions.data.TestRecord
import com.pksoftware.emotions.data.figures
import com.pksoftware.emotions.data.leastLabel
import com.pksoftware.emotions.data.mostLabel
import com.pksoftware.emotions.data.names
import com.pksoftware.emotions.data.pct
import com.pksoftware.emotions.data.summary
import com.pksoftware.emotions.data.withoutAccents
import com.pksoftware.emotions.ui.theme.LightColorScheme
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// A4 en points
private const val PAGE_W = 595
private const val PAGE_H = 842
private const val MARGIN = 32f

object PdfReportWriter {

    fun fileName(record: TestRecord): String {
        val name = record.patientName.withoutAccents()
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .ifEmpty { "patient" }
        val date = SimpleDateFormat("yyyy-MM-dd_HH'h'mm", Locale.FRANCE).format(Date(record.dateMillis))
        return "Emotions_${name}_$date.pdf"
    }

    fun write(record: TestRecord, out: OutputStream) {
        val contentWidth = PAGE_W - 2 * MARGIN
        val contentHeight = PAGE_H - 2 * MARGIN
        // toujours une seule page : si ça déborde (beaucoup de oui, long événement),
        // on réduit le tout juste ce qu'il faut
        val needed = ReportPainter(record, contentWidth).measure()
        val scale = minOf(1f, contentHeight / needed)
        val doc = PdfDocument()
        try {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
            page.canvas.withTranslation(MARGIN, MARGIN) {
                withScale(scale, scale) {
                    // remise en page sur la largeur agrandie d'autant
                    ReportPainter(record, contentWidth / scale).draw(this)
                }
            }
            doc.finishPage(page)
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }
}

private class ReportPainter(private val record: TestRecord, private val contentWidth: Float) {
    private val analysis = record.analysis
    private var canvas: Canvas? = null // null pendant la mesure
    private var y = 0f

    private val ink = LightColorScheme.onSurface.toArgb()
    private val muted = LightColorScheme.onSurfaceVariant.toArgb()
    private val track = LightColorScheme.surfaceVariant.toArgb()

    private val title = textPaint(18f, ink, Typeface.BOLD)
    private val heading = textPaint(12f, LightColorScheme.primary.toArgb(), Typeface.BOLD)
    private val body = textPaint(10f, ink)
    private val bold = textPaint(10f, ink, Typeface.BOLD)
    private val wordList = textPaint(9.5f, ink)
    private val secondary = textPaint(9.5f, muted)
    private val small = textPaint(8.5f, muted)
    private val italic = textPaint(9.5f, muted, Typeface.ITALIC)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)

    fun measure(): Float {
        canvas = null
        return paint()
    }

    fun draw(target: Canvas) {
        canvas = target
        paint()
    }

    private fun paint(): Float {
        y = 0f
        header()
        synthesis()
        chart()
        details()
        note()
        return y
    }

    private fun header() {
        val date = record.formattedDate
        canvas?.apply {
            val baseline = y - title.ascent()
            drawText("Rapport d'évaluation des émotions", 0f, baseline, title)
            drawText(date, contentWidth - small.measureText(date), baseline, small)
        }
        y += title.descent() - title.ascent() + 8f

        val half = contentWidth / 2
        val names = maxOf(
            field("Patient", record.patientName, 0f, half),
            if (record.therapistName.isBlank()) 0f else field("Thérapeute", record.therapistName, half, half),
        )
        y += names + 3f
        if (record.event.isNotBlank()) {
            y += field("Événement", record.event, 0f, contentWidth, maxLines = 6) + 3f
        }
    }

    // libellé gris à gauche de la valeur, sans avancer y : renvoie la hauteur
    private fun field(label: String, value: String, x: Float, width: Float, maxLines: Int = 1): Float {
        val labelWidth = 60f
        val text = layout(value, body, width - labelWidth, maxLines)
        canvas?.apply {
            drawText(label, x, y + text.getLineBaseline(0), small)
            withTranslation(x + labelWidth, y) { text.draw(this) }
        }
        return text.height.toFloat()
    }

    private fun section(label: String) {
        y += 12f
        val lineHeight = heading.descent() - heading.ascent()
        canvas?.apply {
            drawText(label, 0f, y - heading.ascent(), heading)
            fill.color = track
            drawRect(0f, y + lineHeight + 3f, contentWidth, y + lineHeight + 4f, fill)
        }
        y += lineHeight + 10f
    }

    private fun synthesis() {
        section("Synthèse")
        val a = analysis
        val rows = buildList {
            add("Réponses Oui" to "${a.yesCount} sur ${a.questionCount} (${a.yesPercent.pct()})")
            when {
                a.dominant.isEmpty() -> add("Émotion la plus présente" to NO_YES)
                a.allEqual -> add("Émotions" to "$ALL_EQUAL (${a.dominant.first().percent.pct()})")
                else -> {
                    add(a.mostLabel() to "${a.dominant.names()}, ${a.dominant.figures()}")
                    add(a.leastLabel() to "${a.weakest.names()}, ${a.weakest.figures()}")
                }
            }
        }
        val pad = 9f
        val labelWidth = 150f
        val laid = rows.map { (label, value) ->
            layout(label, small, labelWidth - 8f) to layout(value, bold, contentWidth - labelWidth - 2 * pad)
        }
        val boxHeight = laid.sumOf { (label, value) -> maxOf(label.height, value.height) } +
            4f * (laid.size - 1) + 2 * pad
        canvas?.apply {
            fill.color = LightColorScheme.background.toArgb()
            drawRoundRect(RectF(0f, y, contentWidth, y + boxHeight), 6f, 6f, fill)
            var rowY = y + pad
            for ((label, value) in laid) {
                // libellé aligné sur la première ligne de la valeur
                val shift = value.getLineBaseline(0) - label.getLineBaseline(0)
                withTranslation(pad, rowY + shift) { label.draw(this) }
                withTranslation(pad + labelWidth, rowY) { value.draw(this) }
                rowY += maxOf(label.height, value.height) + 4f
            }
        }
        y += boxHeight
    }

    private fun chart() {
        section("Pourcentage par émotion")
        val labelWidth = 75f
        // à droite des barres : % alignés à droite, fractions alignées sur la barre oblique
        val slashX = contentWidth - secondary.measureText("/28")
        val percentRight = slashX - secondary.measureText("28") - 12f
        val barWidth = percentRight - bold.measureText(100.pct()) - 10f - labelWidth
        val rowHeight = 17f
        val barHeight = 9f
        for (s in analysis.scores) {
            canvas?.apply {
                val baseline = y + rowHeight / 2 - (body.ascent() + body.descent()) / 2
                drawText(s.emotion.label, 0f, baseline, body)
                val top = y + (rowHeight - barHeight) / 2
                val radius = barHeight / 2
                fill.color = track
                drawRoundRect(RectF(labelWidth, top, labelWidth + barWidth, top + barHeight), radius, radius, fill)
                if (s.count > 0) {
                    fill.color = s.emotion.color
                    val filled = maxOf(barHeight, barWidth * s.ratio)
                    drawRoundRect(RectF(labelWidth, top, labelWidth + filled, top + barHeight), radius, radius, fill)
                }
                val percent = s.percent.pct()
                drawText(percent, percentRight - bold.measureText(percent), baseline, bold)
                val count = s.count.toString()
                drawText(count, slashX - secondary.measureText(count), baseline, secondary)
                drawText("/${s.total}", slashX, baseline, secondary)
            }
            y += rowHeight
        }
    }

    private fun details() {
        section("Détail par émotion")
        val indent = 14f
        for (s in analysis.scores) {
            val stats = s.summary()
            canvas?.apply {
                val baseline = y - bold.ascent()
                fill.color = s.emotion.color
                drawCircle(4f, baseline - 3.5f, 4f, fill)
                drawText(s.emotion.label, indent, baseline, bold)
                // émotion à 0 % : tout tient sur une ligne
                if (s.count == 0) {
                    drawText(NO_YES, indent + bold.measureText(s.emotion.label) + 10f, baseline, italic)
                }
                drawText(stats, contentWidth - small.measureText(stats), baseline, small)
            }
            y += bold.descent() - bold.ascent() + 2f
            if (s.count > 0) {
                val words = layout(s.selected.joinToString(", "), wordList, contentWidth - indent)
                canvas?.withTranslation(indent, y) { words.draw(this) }
                y += words.height
            }
            y += 7f
        }
    }

    private fun note() {
        y += 4f
        val text = layout(NOTE, small, contentWidth)
        canvas?.withTranslation(0f, y) { text.draw(this) }
        y += text.height
    }

    private fun layout(text: String, paint: TextPaint, width: Float, maxLines: Int = Int.MAX_VALUE): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt())
            .setLineSpacing(1.5f, 1f)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
}

private fun textPaint(size: Float, color: Int, style: Int = Typeface.NORMAL) =
    TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = Typeface.create(Typeface.DEFAULT, style)
    }
