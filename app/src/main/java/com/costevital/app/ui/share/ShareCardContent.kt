package com.costevital.app.ui.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.costevital.app.R
import java.io.File
import java.io.FileOutputStream

/** Datos que muestra la tarjeta para compartir. */
data class ShareCardData(
    val amountText: String,
    val modeText: String,
    val hoursText: String?,
    val opportunityText: String,
    val opportunityYears: Int,
)

/**
 * Diseño dedicado de la tarjeta para compartir.
 * Se dibuja sobre un Canvas de tamaño fijo (1080x1350 px) y se guarda como PNG.
 */
object ShareCardContent {
    const val WIDTH_PX = 1080
    const val HEIGHT_PX = 1350

    private const val SHARED_DIR = "shared"
    private const val FILE_NAME = "costevital_share_card.png"

    private const val COLOR_BACKGROUND = 0xFFF7FBF6.toInt()
    private const val COLOR_PRIMARY = 0xFF2E6B4F.toInt()
    private const val COLOR_TEXT = 0xFF1A1C1A.toInt()
    private const val COLOR_TEXT_MUTED = 0xFF414942.toInt()
    private const val COLOR_CARD = 0xFFFFFFFF.toInt()
    private const val COLOR_CARD_STROKE = 0xFFDCE5DD.toInt()

    fun render(context: Context, data: ShareCardData): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH_PX, HEIGHT_PX, Bitmap.Config.ARGB_8888)
        draw(Canvas(bitmap), context, data)
        return bitmap
    }

    /** Genera el PNG temporal en cacheDir/shared/ y devuelve el archivo. */
    fun savePng(context: Context, data: ShareCardData): File {
        val dir = File(context.cacheDir, SHARED_DIR)
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, FILE_NAME)
        val bitmap = render(context, data)
        try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        } finally {
            bitmap.recycle()
        }
        return file
    }

    /** Intent ACTION_SEND con URI del FileProvider y permiso temporal de lectura. */
    fun shareIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, "CosteVital", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun draw(canvas: Canvas, context: Context, data: ShareCardData) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawColor(COLOR_BACKGROUND)

        // Marca: barra de acento + nombre
        paint.style = Paint.Style.FILL
        paint.color = COLOR_PRIMARY
        canvas.drawRoundRect(RectF(80f, 92f, 104f, 192f), 12f, 12f, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 72f
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText(context.getString(R.string.share_card_brand), 132f, 168f, paint)

        // Importe y periodicidad
        paint.color = COLOR_TEXT
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 132f
        drawFittedText(canvas, data.amountText, 540f, 500f, paint, 920f)

        paint.color = COLOR_PRIMARY
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 52f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(data.modeText, 540f, 592f, paint)

        // Horas de vida equivalentes y coste de oportunidad a 10 años
        drawMetricCard(
            canvas = canvas,
            paint = paint,
            top = 680f,
            label = context.getString(R.string.share_card_hours_label),
            value = data.hoursText ?: context.getString(R.string.share_card_hours_missing),
        )
        drawMetricCard(
            canvas = canvas,
            paint = paint,
            top = 960f,
            label = context.getString(R.string.share_card_opportunity_label, data.opportunityYears),
            value = data.opportunityText,
        )

        // Pie
        paint.color = COLOR_TEXT_MUTED
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 36f
        canvas.drawText(context.getString(R.string.share_card_footer), 540f, 1278f, paint)
    }

    private fun drawMetricCard(
        canvas: Canvas,
        paint: Paint,
        top: Float,
        label: String,
        value: String,
    ) {
        val rect = RectF(80f, top, 1000f, top + 240f)
        paint.style = Paint.Style.FILL
        paint.color = COLOR_CARD
        canvas.drawRoundRect(rect, 44f, 44f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = COLOR_CARD_STROKE
        canvas.drawRoundRect(rect, 44f, 44f, paint)
        paint.style = Paint.Style.FILL

        paint.textAlign = Paint.Align.LEFT
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 34f
        drawFittedText(canvas, label, 128f, top + 86f, paint, 824f, Paint.Align.LEFT)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = COLOR_PRIMARY
        paint.textSize = 84f
        drawFittedText(canvas, value, 128f, top + 184f, paint, 824f, Paint.Align.LEFT)
    }

    /** Reduce el tamaño de letra hasta que el texto quepa en [maxWidth]. */
    private fun drawFittedText(
        canvas: Canvas,
        text: String,
        x: Float,
        baselineY: Float,
        paint: Paint,
        maxWidth: Float,
        align: Paint.Align = Paint.Align.CENTER,
    ) {
        paint.textAlign = align
        val originalSize = paint.textSize
        var size = originalSize
        while (size > 24f && paint.measureText(text) > maxWidth) {
            size -= 4f
            paint.textSize = size
        }
        canvas.drawText(text, x, baselineY, paint)
        paint.textSize = originalSize
    }
}
