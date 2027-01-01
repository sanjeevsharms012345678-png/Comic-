package com.example.data.download

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.model.Comic
import com.example.data.model.ComicChapter
import com.example.data.model.ComicFormat
import com.example.data.model.ComicPanelSpec
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Generates crisp, high-resolution comic book pages with real panel layouts, halftone accents,
 * artwork crops from bundled covers, captions, and localized speech bubbles.
 * Used both for instant original-comic reading AND for writing real JPG/PNG/WebP/PDF files
 * to offline storage when the user downloads a chapter.
 */
object OriginalComicPageRenderer {
    const val PAGE_WIDTH = 1080
    const val PAGE_HEIGHT = 1520

    fun renderPageBitmap(
        context: Context,
        comic: Comic,
        chapter: ComicChapter,
        pageIndex: Int,
        width: Int = PAGE_WIDTH,
        height: Int = PAGE_HEIGHT
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scale = width / PAGE_WIDTH.toFloat()
        canvas.save()
        canvas.scale(scale, scale)

        // Cream comic paper backdrop with subtle warm frame
        val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (comic.category.key == "mystery") Color.parseColor("#111622")
            else Color.parseColor("#FAF6EE")
        }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), paperPaint)

        val coverBitmap = comic.coverResId?.let { resId ->
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 1 }
                BitmapFactory.decodeResource(context.resources, resId, opts)
            }.getOrNull()
        }

        if (pageIndex == 0) {
            drawCoverPage(canvas, comic, chapter, coverBitmap)
        } else {
            val panelList = chapter.panelsByPage.getOrNull(pageIndex - 1).orEmpty()
            drawStoryPage(canvas, comic, chapter, pageIndex, panelList, coverBitmap)
        }

        coverBitmap?.recycle()
        canvas.restore()
        return bitmap
    }

    private fun drawCoverPage(
        canvas: Canvas,
        comic: Comic,
        chapter: ComicChapter,
        coverBitmap: Bitmap?
    ) {
        val accent = comic.accentColorHex.toInt()
        val secondary = comic.secondaryColorHex.toInt()

        // Full bleed cover artwork
        if (coverBitmap != null) {
            drawCenterCrop(
                canvas,
                coverBitmap,
                RectF(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat())
            )
        } else {
            val bg = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(),
                    accent, secondary, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bg)
        }

        // Top & bottom gradient scrims for crisp comic lettering
        val topScrim = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, 380f,
                Color.argb(215, 8, 12, 20), Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 380f, topScrim)

        val bottomScrim = Paint().apply {
            shader = LinearGradient(
                0f, 960f, 0f, PAGE_HEIGHT.toFloat(),
                Color.TRANSPARENT, Color.argb(240, 8, 12, 20), Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 960f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bottomScrim)

        // Issue badge pill
        val badgeRect = RectF(56f, 56f, 250f, 124f)
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawRoundRect(badgeRect, 18f, 18f, badgePaint)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        canvas.drawRoundRect(badgeRect, 18f, 18f, borderPaint)

        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B0E14")
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(comic.issueTag, badgeRect.centerX(), badgeRect.centerY() + 13f, badgeText)

        // Language tag on top right
        val langRect = RectF(PAGE_WIDTH - 240f, 56f, PAGE_WIDTH - 56f, 124f)
        canvas.drawRoundRect(langRect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 15, 23, 42)
        })
        canvas.drawText(
            comic.languageCode.uppercase(),
            langRect.centerX(),
            langRect.centerY() + 13f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 32f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
        )

        // Title block at bottom
        drawMultilineText(
            canvas = canvas,
            text = comic.title,
            x = 64f,
            y = 1090f,
            maxWidth = PAGE_WIDTH - 128,
            textSize = 72f,
            color = Color.WHITE,
            bold = true
        )

        drawMultilineText(
            canvas = canvas,
            text = "CH ${chapter.number} · ${chapter.title}",
            x = 64f,
            y = 1285f,
            maxWidth = PAGE_WIDTH - 128,
            textSize = 38f,
            color = accent,
            bold = true
        )

        canvas.drawText(
            "COMIC WORLD ORIGINAL  •  ${comic.author.uppercase()}",
            64f,
            1425f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(220, 226, 232, 240)
                textSize = 26f
                letterSpacing = 0.08f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )
    }

    private fun drawStoryPage(
        canvas: Canvas,
        comic: Comic,
        chapter: ComicChapter,
        pageIndex: Int,
        panels: List<ComicPanelSpec>,
        coverBitmap: Bitmap?
    ) {
        val isDark = comic.category.key == "mystery"
        val margin = 44f
        val gutter = 28f
        val headerH = 74f
        val footerH = 76f

        // Header line
        canvas.drawText(
            "${comic.title}  •  CH ${chapter.number}",
            margin,
            52f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDark) Color.parseColor("#CBD5E1") else Color.parseColor("#334155")
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )

        val effectivePanels = if (panels.isNotEmpty()) panels else listOf(
            ComicPanelSpec(
                caption = "${comic.title} — Page ${pageIndex + 1}",
                dialogue = comic.description,
                speaker = comic.author,
                accentColorHex = comic.accentColorHex,
                moodTag = comic.category.key.uppercase()
            )
        )

        val contentTop = headerH + 12f
        val contentBottom = PAGE_HEIGHT - footerH
        val totalH = contentBottom - contentTop
        val count = effectivePanels.size.coerceIn(1, 3)

        val rects = when (count) {
            1 -> listOf(RectF(margin, contentTop, PAGE_WIDTH - margin, contentBottom))
            2 -> listOf(
                RectF(margin, contentTop, PAGE_WIDTH - margin, contentTop + totalH * 0.54f),
                RectF(margin, contentTop + totalH * 0.54f + gutter, PAGE_WIDTH - margin, contentBottom)
            )
            else -> listOf(
                RectF(margin, contentTop, PAGE_WIDTH - margin, contentTop + totalH * 0.36f),
                RectF(
                    margin,
                    contentTop + totalH * 0.36f + gutter,
                    PAGE_WIDTH / 2f - gutter / 2f,
                    contentBottom - totalH * 0.28f - gutter
                ),
                RectF(
                    PAGE_WIDTH / 2f + gutter / 2f,
                    contentTop + totalH * 0.36f + gutter,
                    PAGE_WIDTH - margin,
                    contentBottom
                )
            )
        }

        // For 3 panels, make bottom-left span full bottom width cleanly
        val layoutRects = if (count == 3) {
            val topH = totalH * 0.37f
            val midH = totalH * 0.29f
            val y1 = contentTop + topH + gutter
            val y2 = y1 + midH + gutter
            listOf(
                RectF(margin, contentTop, PAGE_WIDTH - margin, contentTop + topH),
                RectF(margin, y1, PAGE_WIDTH * 0.52f - gutter / 2f, y1 + midH),
                RectF(margin, y2, PAGE_WIDTH - margin, contentBottom)
            )
        } else rects

        val finalRects = if (count == 3) {
            val topH = totalH * 0.36f
            val botH = totalH * 0.33f
            val y1 = contentTop + topH + gutter
            val y2 = PAGE_HEIGHT - footerH - botH
            listOf(
                RectF(margin, contentTop, PAGE_WIDTH - margin, contentTop + topH),
                RectF(margin, y1, PAGE_WIDTH - margin, y2 - gutter),
                RectF(margin, y2, PAGE_WIDTH - margin, contentBottom)
            )
        } else layoutRects

        finalRects.forEachIndexed { idx, rect ->
            val spec = effectivePanels[idx % effectivePanels.size]
            drawComicPanel(canvas, rect, spec, coverBitmap, pageIndex * 3 + idx, isDark)
        }

        // Footer page number badge
        val pageStr = "${pageIndex + 1} / ${chapter.pageCount}"
        canvas.drawText(
            pageStr,
            PAGE_WIDTH / 2f,
            PAGE_HEIGHT - 28f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDark) Color.parseColor("#94A3B8") else Color.parseColor("#475569")
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
        )
    }

    private fun drawComicPanel(
        canvas: Canvas,
        rect: RectF,
        panel: ComicPanelSpec,
        coverBitmap: Bitmap?,
        seedIndex: Int,
        isDark: Boolean
    ) {
        val accent = panel.accentColorHex.toInt()
        canvas.save()
        val clipPath = Path().apply { addRoundRect(rect, 18f, 18f, Path.Direction.CW) }
        canvas.clipPath(clipPath)

        // Panel art: zoom into a different dynamic slice of the cover art so each panel feels cinematic
        if (coverBitmap != null) {
            drawDynamicArtworkCrop(canvas, coverBitmap, rect, seedIndex)
        } else {
            val grad = Paint().apply {
                shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    accent, Color.parseColor("#111827"), Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, grad)
        }

        // Dramatic comic color tint wash + halftone dots corner
        val tintPaint = Paint().apply {
            color = if (seedIndex % 2 == 0) {
                Color.argb(65, Color.red(accent), Color.green(accent), Color.blue(accent))
            } else {
                Color.argb(95, 11, 14, 24)
            }
        }
        canvas.drawRect(rect, tintPaint)
        drawHalftoneCorner(canvas, rect, accent)

        // Caption box (top left narration box)
        if (panel.caption.isNotBlank()) {
            val capW = rect.width() * 0.68f
            val capRect = RectF(rect.left + 20f, rect.top + 18f, rect.left + 20f + capW, rect.top + 104f)
            val capBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDark) Color.argb(235, 255, 184, 48) else Color.argb(242, 255, 232, 163)
            }
            canvas.drawRoundRect(capRect, 8f, 8f, capBg)
            val capStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 3.5f
            }
            canvas.drawRoundRect(capRect, 8f, 8f, capStroke)

            drawMultilineText(
                canvas = canvas,
                text = panel.caption,
                x = capRect.left + 16f,
                y = capRect.top + 12f,
                maxWidth = (capRect.width() - 32f).toInt(),
                textSize = 24f,
                color = Color.parseColor("#111827"),
                bold = true,
                maxLines = 2
            )
        }

        // Sound effect / mood tag
        val sfxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
            textAlign = Paint.Align.RIGHT
            setShadowLayer(6f, 3f, 3f, Color.BLACK)
        }
        canvas.drawText(panel.moodTag, rect.right - 26f, rect.top + 56f, sfxPaint)

        // Crisp comic speech bubble at bottom of panel
        val bubbleW = (rect.width() * 0.82f).coerceAtLeast(320f)
        val bubbleTop = (rect.bottom - 178f).coerceAtLeast(rect.top + 120f)
        val bubbleLeft = if (seedIndex % 2 == 0) rect.left + 26f else rect.right - bubbleW - 26f
        val bubbleRect = RectF(bubbleLeft, bubbleTop, bubbleLeft + bubbleW, rect.bottom - 22f)

        // Drop shadow for punchy comic pop
        val shadowRect = RectF(bubbleRect).apply { offset(6f, 6f) }
        canvas.drawRoundRect(shadowRect, 34f, 34f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 0, 0, 0)
        })

        // White bubble body
        canvas.drawRoundRect(bubbleRect, 34f, 34f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        })
        canvas.drawRoundRect(bubbleRect, 34f, 34f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
        })

        // Speaker pill above bubble
        val speakerText = panel.speaker.uppercase()
        val speakerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val sw = speakerPaint.measureText(speakerText) + 28f
        val spRect = RectF(bubbleRect.left + 22f, bubbleRect.top - 22f, bubbleRect.left + 22f + sw, bubbleRect.top + 14f)
        canvas.drawRoundRect(spRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") })
        canvas.drawText(speakerText, spRect.left + 14f, spRect.centerY() + 7f, speakerPaint)

        // Dialogue text inside bubble
        drawMultilineText(
            canvas = canvas,
            text = panel.dialogue,
            x = bubbleRect.left + 28f,
            y = bubbleRect.top + 28f,
            maxWidth = (bubbleRect.width() - 56f).toInt(),
            textSize = 28f,
            color = Color.parseColor("#0F172A"),
            bold = false,
            maxLines = 3
        )

        canvas.restore()

        // Bold ink outer panel border
        canvas.drawRoundRect(
            rect,
            18f,
            18f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDark) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A")
                style = Paint.Style.STROKE
                strokeWidth = 7f
            }
        )
    }

    private fun drawHalftoneCorner(canvas: Canvas, rect: RectF, accent: Int) {
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(48, Color.red(accent), Color.green(accent), Color.blue(accent))
        }
        val step = 22f
        for (i in 0..8) {
            for (j in 0..5) {
                val r = (8 - i).coerceAtLeast(1) * 0.9f
                canvas.drawCircle(rect.right - 18f - i * step, rect.top + 18f + j * step, r, dotPaint)
            }
        }
    }

    private fun drawCenterCrop(canvas: Canvas, src: Bitmap, dst: RectF) {
        val srcRatio = src.width.toFloat() / src.height.toFloat()
        val dstRatio = dst.width() / dst.height()
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (src.height * dstRatio).toInt()
            val left = (src.width - cropW) / 2
            Rect(left, 0, left + cropW, src.height)
        } else {
            val cropH = (src.width / dstRatio).toInt()
            val top = (src.height - cropH) / 2
            Rect(0, top, src.width, top + cropH)
        }
        canvas.drawBitmap(src, srcRect, dst, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawDynamicArtworkCrop(canvas: Canvas, src: Bitmap, dst: RectF, seed: Int) {
        val zoom = 0.56f + (seed % 3) * 0.10f
        val cropW = (src.width * zoom).toInt().coerceAtLeast(100)
        val cropH = (cropW * (dst.height() / dst.width())).toInt().coerceIn(80, src.height)
        val maxLeft = (src.width - cropW).coerceAtLeast(0)
        val maxTop = (src.height - cropH).coerceAtLeast(0)
        val left = when (seed % 4) {
            0 -> maxLeft / 2
            1 -> 0
            2 -> maxLeft
            else -> maxLeft / 3
        }
        val top = when (seed % 3) {
            0 -> (maxTop * 0.25f).toInt()
            1 -> (maxTop * 0.55f).toInt()
            else -> (maxTop * 0.12f).toInt()
        }
        val srcRect = Rect(
            left.coerceIn(0, maxLeft),
            top.coerceIn(0, maxTop),
            min(src.width, left.coerceIn(0, maxLeft) + cropW),
            min(src.height, top.coerceIn(0, maxTop) + cropH)
        )
        canvas.drawBitmap(src, srcRect, dst, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawMultilineText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Int,
        textSize: Float,
        color: Int,
        bold: Boolean,
        maxLines: Int = 4
    ) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            this.typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        val safeW = maxWidth.coerceAtLeast(64)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, safeW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(maxLines)
            .setLineSpacing(4f, 1.05f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    fun encodeBitmapBytes(bitmap: Bitmap, format: ComicFormat): ByteArray {
        val out = ByteArrayOutputStream()
        when (format) {
            ComicFormat.JPG -> bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            ComicFormat.PNG -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            ComicFormat.WEBP -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 85, out)
                } else {
                    @Suppress("DEPRECATION")
                    bitmap.compress(Bitmap.CompressFormat.WEBP, 85, out)
                }
            }
            ComicFormat.PDF -> bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }
        return out.toByteArray()
    }

    /** Builds a real multi-page PDF file byte array using Android's native PdfDocument API. */
    fun buildChapterPdfBytes(
        context: Context,
        comic: Comic,
        chapter: ComicChapter,
        onPageRendered: (pageIndex: Int, totalPages: Int) -> Unit = { _, _ -> }
    ): ByteArray {
        val pdf = PdfDocument()
        try {
            for (p in 0 until chapter.pageCount) {
                val bmp = renderPageBitmap(context, comic, chapter, p, width = 810, height = 1140)
                val info = PdfDocument.PageInfo.Builder(810, 1140, p + 1).create()
                val page = pdf.startPage(info)
                page.canvas.drawBitmap(bmp, 0f, 0f, null)
                pdf.finishPage(page)
                bmp.recycle()
                onPageRendered(p, chapter.pageCount)
            }
            val out = ByteArrayOutputStream()
            pdf.writeTo(out)
            return out.toByteArray()
        } finally {
            pdf.close()
        }
    }
}
