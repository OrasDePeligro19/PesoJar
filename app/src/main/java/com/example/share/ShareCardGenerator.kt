package com.example.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.domain.ChallengeAnalytics
import com.example.domain.formatPeso
import java.io.File
import java.io.FileOutputStream

object ShareCardGenerator {

    fun shareProgressCard(context: Context, analytics: ChallengeAnalytics) {
        val bitmap = renderCardBitmap(analytics)
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, "pesojar_progress.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareText = "I've saved ${formatPeso(analytics.savedTotal)} in ${analytics.jar.name} — Rank: ${analytics.rankInfo.current.title} (${analytics.currentStreak}-day streak)!"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share your PesoJar milestone")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private fun renderCardBitmap(analytics: ChallengeAnalytics): Bitmap {
        val width = 1080
        val height = 1080
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Warm outer backdrop
        canvas.drawColor(Color.parseColor("#FAF8F5"))

        // Inner emerald gradient card
        val cardRect = RectF(64f, 64f, width - 64f, height - 64f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#064E3B"),
                    Color.parseColor("#047857"),
                    Color.parseColor("#059669")
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, 64f, 64f, bgPaint)

        // Decorative translucent coin arcs
        val decoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(30, 251, 191, 36)
        }
        canvas.drawCircle(width - 170f, 220f, 210f, decoPaint)
        decoPaint.color = Color.argb(24, 255, 255, 255)
        canvas.drawCircle(width - 90f, 340f, 140f, decoPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Top brand label
        textPaint.color = Color.parseColor("#D1FAE5")
        textPaint.textSize = 34f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("PESOJAR  •  ${analytics.jar.year}", 128f, 178f, textPaint)

        // Rank badge pill
        val rankTitle = analytics.rankInfo.current.title.uppercase()
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBBF24")
        }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#064E3B")
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val badgeWidth = badgeTextPaint.measureText(rankTitle) + 64f
        val badgeRect = RectF(128f, 216f, 128f + badgeWidth, 286f)
        canvas.drawRoundRect(badgeRect, 35f, 35f, badgePaint)
        canvas.drawText(rankTitle, 160f, 261f, badgeTextPaint)

        // Jar name
        textPaint.color = Color.WHITE
        textPaint.textSize = 44f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText(analytics.jar.name.take(26), 128f, 376f, textPaint)

        // Hero saved total
        textPaint.color = Color.WHITE
        textPaint.textSize = 132f
        textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        canvas.drawText(formatPeso(analytics.savedTotal), 128f, 540f, textPaint)

        // Goal subtitle
        textPaint.color = Color.parseColor("#E6F8F1")
        textPaint.textSize = 36f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText(
            "of ${formatPeso(analytics.targetTotal)} goal  •  ${(analytics.completionFraction * 100).toInt()}% complete",
            128f, 608f, textPaint
        )

        // Progress bar
        val barRect = RectF(128f, 650f, width - 128f, 686f)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(60, 255, 255, 255)
        }
        canvas.drawRoundRect(barRect, 18f, 18f, trackPaint)
        val fillRight = 128f + ((width - 256f) * analytics.completionFraction.coerceIn(0.02f, 1f))
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBBF24")
        }
        canvas.drawRoundRect(RectF(128f, 650f, fillRight, 686f), 18f, 18f, fillPaint)

        // Bottom 3 stats strip
        val statsY = 820f
        val cols = listOf(
            "STREAK" to "${analytics.currentStreak} days",
            "DAYS SAVED" to "${analytics.savedDaysCount}/${analytics.totalDaysInYear}",
            "RANK" to analytics.rankInfo.current.title
        )
        cols.forEachIndexed { idx, (label, value) ->
            val x = 128f + idx * 290f
            textPaint.color = Color.parseColor("#A7F3D0")
            textPaint.textSize = 26f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText(label, x, statsY, textPaint)

            textPaint.color = Color.WHITE
            textPaint.textSize = 42f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText(value, x, statsY + 54f, textPaint)
        }

        // Footer tagline
        textPaint.color = Color.parseColor("#D1FAE5")
        textPaint.textSize = 28f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText("365-Day Peso Savings Challenge  •  Keep the jar growing", 128f, 962f, textPaint)

        return bitmap
    }
}
