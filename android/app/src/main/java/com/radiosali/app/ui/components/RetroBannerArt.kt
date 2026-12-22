package com.radiosali.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.radiosali.app.R
import com.radiosali.app.domain.model.RadioChannel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

val RetroPaperColor = Color(0xFFF8F0DC)
val RetroSagePaperColor = Color(0xFFE6ECE4)
val RetroPeachPaperColor = Color(0xFFF8E9D8)
val RetroStickerCream = Color(0xFFFBF4E4)
val RetroInkColor = Color(0xFF261C15)

data class RetroBannerSpec(
    val accentColor: Color,
    val paperColor: Color = RetroPaperColor,
    val scrimColor: Color = RetroPaperColor,
    val drawableRes: Int? = null,
    val variant: String? = null
)

fun isParentPlaylist(channel: RadioChannel): Boolean =
    channel.parentId == null && channel.parentSlug.isNullOrBlank()

fun resolveLiveRetroBannerSpec(channel: RadioChannel): RetroBannerSpec? {
    return when (channel.slug.trim().lowercase()) {
        "pop" -> RetroBannerSpec(
            accentColor = Color(0xFFB8432E),
            paperColor = RetroPaperColor,
            scrimColor = Color(0xFFF7EFE0),
            drawableRes = R.drawable.live_rangarang
        )
        "avang" -> RetroBannerSpec(
            accentColor = Color(0xFF23595D),
            paperColor = RetroSagePaperColor,
            scrimColor = Color(0xFFCBE0DA),
            drawableRes = R.drawable.live_avang
        )
        "classic" -> RetroBannerSpec(
            accentColor = Color(0xFF9A441A),
            paperColor = RetroPaperColor,
            scrimColor = Color(0xFFF6EBD4),
            drawableRes = R.drawable.live_harmoni
        )
        "aramesh" -> RetroBannerSpec(
            accentColor = Color(0xFF2D6B62),
            paperColor = RetroSagePaperColor,
            scrimColor = Color(0xFFE0ECE4),
            drawableRes = R.drawable.live_aramesh
        )
        "owj" -> RetroBannerSpec(
            accentColor = Color(0xFFB03224),
            paperColor = RetroPeachPaperColor,
            scrimColor = Color(0xFFF6EBD0),
            drawableRes = R.drawable.live_owj
        )
        "sarkhoshane-mast" -> RetroBannerSpec(
            accentColor = Color(0xFF8C2D2B),
            paperColor = RetroPaperColor,
            scrimColor = Color(0xFFF5EEDB),
            drawableRes = R.drawable.live_sarkhoshane
        )
        "sarzamin" -> RetroBannerSpec(
            accentColor = Color(0xFF9E4224),
            paperColor = RetroPaperColor,
            scrimColor = RetroPaperColor,
            variant = "sarzamin"
        )
        else -> null
    }
}

fun resolveRetroBannerSpec(channel: RadioChannel, isLive: Boolean = false): RetroBannerSpec {
    if (isLive) {
        resolveLiveRetroBannerSpec(channel)?.let { return it }
    }
    val slug = channel.slug.trim().lowercase()
    return when (slug) {
        // 6 Bespoke Generated Vintage Screenprint Sunburst & Swirl Sticker Posters
        "foreign" -> RetroBannerSpec(
            accentColor = Color(0xFF23595D),
            paperColor = RetroSagePaperColor,
            scrimColor = Color(0xFFDAE6DE),
            drawableRes = R.drawable.banner_foreign
        )
        "pap", "pop" -> RetroBannerSpec(
            accentColor = Color(0xFFB8432E),
            paperColor = RetroPaperColor,
            scrimColor = Color(0xFFF7EFE0),
            drawableRes = R.drawable.banner_pap
        )
        "aramsh", "aramesh" -> RetroBannerSpec(
            accentColor = Color(0xFF2D6B62),
            paperColor = RetroSagePaperColor,
            scrimColor = Color(0xFFE9EFE4),
            drawableRes = R.drawable.banner_aramsh
        )
        "kdymy", "classic" -> RetroBannerSpec(
            accentColor = Color(0xFF9A441A),
            paperColor = RetroPaperColor,
            scrimColor = Color(0xFFF6EBD4),
            drawableRes = R.drawable.banner_kdymy
        )
        "mhmony" -> RetroBannerSpec(
            accentColor = Color(0xFFB03224),
            paperColor = RetroPeachPaperColor,
            scrimColor = Color(0xFFF5E4C8),
            drawableRes = R.drawable.banner_mhmony
        )
        "snty-o-mhly", "sarzamin", "sarkhoshane-mast" -> RetroBannerSpec(
            accentColor = Color(0xFF1F6A64),
            paperColor = RetroPaperColor,
            scrimColor = Color(0xFFF7F0DE),
            drawableRes = R.drawable.banner_snty
        )

        // 19 Matching Vintage Sunburst & Swirl Die-Cut Sticker Vector Posters
        "bhtryn-hay-trkyh" -> RetroBannerSpec(Color(0xFFA83226), RetroPaperColor, RetroPaperColor, variant = "turkey")
        "newest-foreign" -> RetroBannerSpec(Color(0xFF23595D), RetroSagePaperColor, RetroSagePaperColor, variant = "newest-foreign")
        "podcast" -> RetroBannerSpec(Color(0xFFA64B1C), RetroPaperColor, RetroPaperColor, variant = "podcast")
        "newest-iranian-rs" -> RetroBannerSpec(Color(0xFF1F6A64), RetroPaperColor, RetroPaperColor, variant = "newest-iranian")
        "fylm-o-sryal" -> RetroBannerSpec(Color(0xFF8E3E22), RetroPeachPaperColor, RetroPeachPaperColor, variant = "cinema")
        "prtrfdar" -> RetroBannerSpec(Color(0xFF9C5C14), RetroPaperColor, RetroPaperColor, variant = "popular")
        "arabi" -> RetroBannerSpec(Color(0xFF8C4D16), RetroPeachPaperColor, RetroPeachPaperColor, variant = "arabic")
        "rak" -> RetroBannerSpec(Color(0xFF9E2A22), RetroPeachPaperColor, RetroPeachPaperColor, variant = "rock")
        "trkyby", "avang" -> RetroBannerSpec(Color(0xFF236661), RetroSagePaperColor, RetroSagePaperColor, variant = "mix")
        "aparat-music-hub" -> RetroBannerSpec(Color(0xFFA62D33), RetroPaperColor, RetroPaperColor, variant = "aparat")
        "anrzhy", "owj" -> RetroBannerSpec(Color(0xFFB0411E), RetroPeachPaperColor, RetroPeachPaperColor, variant = "energy")
        "tmrkz" -> RetroBannerSpec(Color(0xFF265E5E), RetroSagePaperColor, RetroSagePaperColor, variant = "focus")
        "aashk" -> RetroBannerSpec(Color(0xFF9E2B3E), RetroPeachPaperColor, RetroPeachPaperColor, variant = "love")
        "ghtha" -> RetroBannerSpec(Color(0xFFA63A24), RetroPaperColor, RetroPaperColor, variant = "food")
        "kodk-o-khrdsal" -> RetroBannerSpec(Color(0xFF2B6A75), RetroPaperColor, RetroPaperColor, variant = "kids")
        "گلچین" -> RetroBannerSpec(Color(0xFF2C694B), RetroPaperColor, RetroPaperColor, variant = "golchin")
        "mnasbty" -> RetroBannerSpec(Color(0xFF6B3B6E), RetroPaperColor, RetroPaperColor, variant = "occasion")
        "mood" -> RetroBannerSpec(Color(0xFF4F4975), RetroSagePaperColor, RetroSagePaperColor, variant = "mood")
        "hiphop" -> RetroBannerSpec(Color(0xFF5F3769), RetroPaperColor, RetroPaperColor, variant = "hiphop")
        else -> {
            val accents = listOf(
                Color(0xFF236661),
                Color(0xFFA64B1C),
                Color(0xFF9E2B3E),
                Color(0xFF9C5C14),
                Color(0xFF5F3769)
            )
            val variants = listOf("mix", "popular", "mood", "focus", "energy")
            val idx = abs((slug + channel.name).hashCode())
            RetroBannerSpec(accents[idx % accents.size], RetroPaperColor, RetroPaperColor, variant = variants[idx % variants.size])
        }
    }
}

@Composable
fun RetroBannerBackground(
    channel: RadioChannel,
    modifier: Modifier = Modifier,
    isLive: Boolean = false
) {
    val spec = resolveRetroBannerSpec(channel, isLive = isLive)
    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(spec.paperColor)
    ) {
        if (spec.drawableRes != null) {
            Image(
                painter = painterResource(id = spec.drawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.CenterStart,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            RetroGraphicCanvas(variant = spec.variant ?: "mix", modifier = Modifier.fillMaxSize())
        }

        // Subtle color-matched vintage paper scrim on the RTL title side so rays stay lively
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            spec.scrimColor.copy(alpha = 0.0f),
                            spec.scrimColor.copy(alpha = 0.08f),
                            spec.scrimColor.copy(alpha = 0.66f),
                            spec.scrimColor.copy(alpha = 0.90f)
                        )
                    )
                )
        )
    }
}

private fun DrawScope.drawSunburstBackdrop(
    base: Color,
    colors: List<Color>,
    rayCount: Int = 18,
    cx: Float = size.width * 0.26f,
    cy: Float = size.height * 0.50f
) {
    drawRect(base)
    val radius = size.width * 1.25f
    val step = (2.0 * PI) / rayCount
    for (i in 0 until rayCount) {
        val a1 = i * step
        val a2 = a1 + step * 0.5
        val path = Path().apply {
            moveTo(cx, cy)
            lineTo(cx + (cos(a1) * radius).toFloat(), cy + (sin(a1) * radius).toFloat())
            lineTo(cx + (cos(a2) * radius).toFloat(), cy + (sin(a2) * radius).toFloat())
            close()
        }
        drawPath(path, colors[i % colors.size].copy(alpha = 0.46f))
    }
    drawVintageGrain()
}

private fun DrawScope.drawSwirlBackdrop(
    base: Color,
    colors: List<Color>,
    rayCount: Int = 16,
    cx: Float = size.width * 0.26f,
    cy: Float = size.height * 0.50f,
    twist: Float = 0.95f
) {
    drawRect(base)
    val radius = size.width * 1.22f
    val step = (2.0 * PI) / rayCount
    val segs = 10
    for (i in 0 until rayCount) {
        val baseA = i * step
        val half = step * 0.48
        val path = Path().apply {
            moveTo(cx, cy)
            for (s in 1..segs) {
                val t = s.toFloat() / segs
                val r = t * radius
                val ang = baseA + t * t * twist
                lineTo(cx + (cos(ang) * r).toFloat(), cy + (sin(ang) * r).toFloat())
            }
            for (s in segs downTo 1) {
                val t = s.toFloat() / segs
                val r = t * radius
                val ang = baseA + half + t * t * twist
                lineTo(cx + (cos(ang) * r).toFloat(), cy + (sin(ang) * r).toFloat())
            }
            close()
        }
        drawPath(path, colors[i % colors.size].copy(alpha = 0.52f))
    }
    drawVintageGrain()
}

private fun DrawScope.drawVintageGrain() {
    val w = size.width
    val h = size.height
    val darkPoints = listOf(
        0.06f to 0.12f, 0.15f to 0.08f, 0.30f to 0.10f, 0.45f to 0.20f,
        0.58f to 0.14f, 0.72f to 0.26f, 0.85f to 0.18f, 0.94f to 0.35f,
        0.10f to 0.85f, 0.24f to 0.92f, 0.39f to 0.82f, 0.54f to 0.88f,
        0.68f to 0.76f, 0.82f to 0.84f, 0.92f to 0.72f
    )
    darkPoints.forEach { (fx, fy) ->
        drawCircle(RetroInkColor.copy(alpha = 0.065f), radius = w * 0.0025f, center = Offset(w * fx, h * fy))
    }
}

private fun DrawScope.drawSparkle(cx: Float, cy: Float, r: Float, fill: Color) {
    val ir = r * 0.28f
    val path = Path().apply {
        moveTo(cx, cy - r)
        quadraticTo(cx + ir, cy - ir, cx + r, cy)
        quadraticTo(cx + ir, cy + ir, cx, cy + r)
        quadraticTo(cx - ir, cy + ir, cx - r, cy)
        quadraticTo(cx - ir, cy - ir, cx, cy - r)
        close()
    }
    drawPath(path, fill)
    drawPath(path, RetroInkColor, style = Stroke(width = r * 0.22f, join = StrokeJoin.Round))
}

private fun DrawScope.drawStickerCircle(
    center: Offset,
    radius: Float,
    fill: Color,
    shadowOffset: Float,
    borderWidth: Float,
    inkWidth: Float
) {
    drawCircle(RetroInkColor, radius + borderWidth * 0.5f, center + Offset(shadowOffset, shadowOffset))
    drawCircle(RetroStickerCream, radius + borderWidth * 0.5f, center)
    drawCircle(fill, radius, center)
    drawCircle(RetroInkColor, radius, center, style = Stroke(width = inkWidth))
}

private fun DrawScope.drawStickerPath(
    path: Path,
    fill: Color,
    shadowOffset: Float,
    borderWidth: Float,
    inkWidth: Float
) {
    translate(shadowOffset, shadowOffset) {
        drawPath(path, RetroInkColor)
        drawPath(path, RetroInkColor, style = Stroke(width = borderWidth, join = StrokeJoin.Round, cap = StrokeCap.Round))
    }
    drawPath(path, RetroStickerCream)
    drawPath(path, RetroStickerCream, style = Stroke(width = borderWidth, join = StrokeJoin.Round, cap = StrokeCap.Round))
    drawPath(path, fill)
    drawPath(path, RetroInkColor, style = Stroke(width = inkWidth, join = StrokeJoin.Round, cap = StrokeCap.Round))
}

@Composable
private fun RetroGraphicCanvas(variant: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.clipToBounds()) {
        val w = size.width
        val h = size.height
        fun px(x: Float) = x / 640f * w
        fun py(y: Float) = y / 360f * h
        val sh = px(8f)
        val bw = px(20f)
        val ink = px(5.5f)
        val must = Color(0xFFF0B642)
        val coral = Color(0xFFDF6B52)
        val teal = Color(0xFF4FA89A)
        val plum = Color(0xFF8E5A94)

        when (variant) {
            "turkey" -> {
                drawSunburstBackdrop(RetroPaperColor, listOf(Color(0xFFE27C5E), Color(0xFFEBB85B), Color(0xFF72ABA2)), 16)
                val saucer = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(px(86f), py(256f), px(228f), py(296f)))
                }
                drawStickerPath(saucer, teal, sh, bw, ink)
                val glass = Path().apply {
                    moveTo(px(114f), py(96f))
                    cubicTo(px(94f), py(146f), px(118f), py(184f), px(104f), py(246f))
                    lineTo(px(210f), py(246f))
                    cubicTo(px(196f), py(184f), px(220f), py(146f), px(200f), py(96f))
                    close()
                }
                drawStickerPath(glass, Color(0xFFD14B3A), sh, bw, ink)
                drawStickerCircle(Offset(px(236f), py(146f)), py(28f), must, sh * 0.6f, bw * 0.65f, ink)
                drawSparkle(px(72f), py(126f), py(18f), must)
            }
            "newest-foreign" -> {
                drawSwirlBackdrop(RetroSagePaperColor, listOf(Color(0xFF5B9695), Color(0xFF82B3AB)), 16)
                drawStickerCircle(Offset(px(156f), py(176f)), py(88f), Color(0xFF469A96), sh, bw, ink)
                drawOval(RetroInkColor, Offset(px(118f), py(88f)), Size(px(76f), py(176f)), style = Stroke(ink))
                drawLine(RetroInkColor, Offset(px(68f), py(176f)), Offset(px(244f), py(176f)), strokeWidth = ink)
                val arc = Path().apply {
                    moveTo(px(58f), py(212f))
                    quadraticTo(px(164f), py(116f), px(266f), py(152f))
                }
                drawPath(arc, must, style = Stroke(px(16f), cap = StrokeCap.Round))
                drawPath(arc, RetroInkColor, style = Stroke(ink * 0.85f, cap = StrokeCap.Round))
                drawStickerCircle(Offset(px(240f), py(108f)), py(28f), coral, sh * 0.6f, bw * 0.7f, ink)
                drawSparkle(px(66f), py(94f), py(18f), must)
            }
            "podcast" -> {
                drawSunburstBackdrop(RetroPaperColor, listOf(Color(0xFFEBA44D), Color(0xFFDF7B57), Color(0xFF6CA9A0)), 18)
                val base = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(px(108f), py(258f), px(212f), py(296f)))
                }
                drawStickerPath(base, must, sh, bw, ink)
                val body = Path().apply {
                    addRoundRect(androidx.compose.ui.geometry.RoundRect(px(118f), py(66f), px(202f), py(192f), CornerRadius(px(42f), py(42f))))
                }
                drawStickerPath(body, RetroStickerCream, sh, bw, ink)
                listOf(100f, 120f, 140f, 160f).forEach { y ->
                    drawLine(RetroInkColor, Offset(px(128f), py(y)), Offset(px(192f), py(y)), strokeWidth = py(5f))
                }
                drawLine(teal, Offset(px(160f), py(216f)), Offset(px(160f), py(268f)), strokeWidth = px(18f), cap = StrokeCap.Round)
                drawLine(RetroInkColor, Offset(px(160f), py(216f)), Offset(px(160f), py(268f)), strokeWidth = ink * 0.8f)
                drawSparkle(px(252f), py(104f), py(19f), must)
            }
            "cinema" -> {
                drawSunburstBackdrop(RetroPeachPaperColor, listOf(Color(0xFFDF714B), Color(0xFFE8A847)), 20)
                drawStickerCircle(Offset(px(214f), py(118f)), py(54f), must, sh, bw, ink)
                val board = Path().apply {
                    addRoundRect(androidx.compose.ui.geometry.RoundRect(px(66f), py(138f), px(242f), py(270f), CornerRadius(px(14f), py(14f))))
                }
                drawStickerPath(board, Color(0xFF3B6E8C), sh, bw, ink)
                drawRoundRect(RetroStickerCream, Offset(px(66f), py(138f)), Size(px(176f), py(36f)), CornerRadius(px(8f), py(8f)))
                drawRoundRect(RetroInkColor, Offset(px(66f), py(138f)), Size(px(176f), py(36f)), CornerRadius(px(8f), py(8f)), style = Stroke(ink))
                val play = Path().apply { moveTo(px(134f), py(196f)); lineTo(px(184f), py(222f)); lineTo(px(134f), py(248f)); close() }
                drawPath(play, must)
                drawPath(play, RetroInkColor, style = Stroke(ink * 0.85f, join = StrokeJoin.Round))
                drawSparkle(px(76f), py(90f), py(17f), must)
            }
            "popular" -> {
                drawSunburstBackdrop(RetroPaperColor, listOf(Color(0xFFEEB647), Color(0xFFE27E5B), Color(0xFF73ABA2)), 18)
                drawStickerCircle(Offset(px(158f), py(182f)), py(86f), coral, sh, bw, ink)
                val star = Path().apply {
                    moveTo(px(158f), py(84f)); lineTo(px(184f), py(146f)); lineTo(px(250f), py(150f))
                    lineTo(px(198f), py(194f)); lineTo(px(214f), py(258f)); lineTo(px(158f), py(222f))
                    lineTo(px(102f), py(258f)); lineTo(px(118f), py(194f)); lineTo(px(66f), py(150f))
                    lineTo(px(132f), py(146f)); close()
                }
                drawStickerPath(star, must, sh * 0.6f, bw * 0.55f, ink)
                drawCircle(teal, py(22f), Offset(px(158f), py(176f)))
                drawCircle(RetroInkColor, py(22f), Offset(px(158f), py(176f)), style = Stroke(ink))
                drawSparkle(px(266f), py(98f), py(18f), must)
            }
            "rock" -> {
                drawSunburstBackdrop(RetroPeachPaperColor, listOf(Color(0xFFD84E3B), Color(0xFFE58A3C)), 22)
                drawStickerCircle(Offset(px(136f), py(212f)), py(70f), Color(0xFFCE4232), sh, bw, ink)
                drawCircle(RetroStickerCream, py(24f), Offset(px(136f), py(212f)))
                drawCircle(RetroInkColor, py(24f), Offset(px(136f), py(212f)), style = Stroke(ink))
                val bolt = Path().apply {
                    moveTo(px(212f), py(48f)); lineTo(px(158f), py(176f)); lineTo(px(208f), py(176f))
                    lineTo(px(172f), py(292f)); lineTo(px(278f), py(150f)); lineTo(px(226f), py(150f)); close()
                }
                drawStickerPath(bolt, must, sh, bw, ink)
            }
            "love" -> {
                drawSunburstBackdrop(RetroPeachPaperColor, listOf(Color(0xFFDF6B72), Color(0xFFECA25D)), 16)
                val heart = Path().apply {
                    moveTo(px(162f), py(274f))
                    cubicTo(px(76f), py(220f), px(56f), py(156f), px(84f), py(114f))
                    cubicTo(px(104f), py(82f), px(146f), py(86f), px(162f), py(122f))
                    cubicTo(px(178f), py(86f), px(220f), py(82f), px(240f), py(114f))
                    cubicTo(px(268f), py(156f), px(248f), py(220f), px(162f), py(274f))
                    close()
                }
                drawStickerPath(heart, Color(0xFFCF4F5F), sh, bw, ink)
                drawLine(must, Offset(px(72f), py(224f)), Offset(px(252f), py(124f)), strokeWidth = px(13f), cap = StrokeCap.Round)
                drawLine(RetroInkColor, Offset(px(72f), py(224f)), Offset(px(252f), py(124f)), strokeWidth = ink * 0.7f, cap = StrokeCap.Round)
                drawSparkle(px(256f), py(86f), py(17f), must)
            }
            "kids" -> {
                drawSunburstBackdrop(RetroPaperColor, listOf(Color(0xFF6BB4BF), Color(0xFFF0BD4C), Color(0xFFE6837A)), 16)
                val r1 = Path().apply { addArc(androidx.compose.ui.geometry.Rect(px(62f), py(150f), px(258f), py(346f)), 180f, 180f) }
                drawPath(r1, RetroStickerCream, style = Stroke(px(46f), cap = StrokeCap.Round))
                drawPath(r1, coral, style = Stroke(px(28f), cap = StrokeCap.Round))
                val r2 = Path().apply { addArc(androidx.compose.ui.geometry.Rect(px(90f), py(178f), px(230f), py(318f)), 180f, 180f) }
                drawPath(r2, must, style = Stroke(px(24f), cap = StrokeCap.Round))
                val r3 = Path().apply { addArc(androidx.compose.ui.geometry.Rect(px(116f), py(204f), px(204f), py(292f)), 180f, 180f) }
                drawPath(r3, teal, style = Stroke(px(20f), cap = StrokeCap.Round))
                drawPath(r1, RetroInkColor, style = Stroke(ink, cap = StrokeCap.Round))
                drawStickerCircle(Offset(px(88f), py(252f)), py(28f), RetroStickerCream, sh * 0.5f, bw * 0.5f, ink)
                drawStickerCircle(Offset(px(232f), py(252f)), py(28f), RetroStickerCream, sh * 0.5f, bw * 0.5f, ink)
                drawSparkle(px(242f), py(94f), py(19f), coral)
            }
            "hiphop" -> {
                drawSunburstBackdrop(RetroPaperColor, listOf(Color(0xFF916199), Color(0xFFE8A543), Color(0xFF5AA69D)), 18)
                val box = Path().apply {
                    addRoundRect(androidx.compose.ui.geometry.RoundRect(px(48f), py(114f), px(276f), py(262f), CornerRadius(px(18f), py(18f))))
                }
                drawStickerPath(box, Color(0xFF469A96), sh, bw, ink)
                drawCircle(RetroStickerCream, py(40f), Offset(px(102f), py(194f)))
                drawCircle(must, py(21f), Offset(px(102f), py(194f)))
                drawCircle(RetroInkColor, py(40f), Offset(px(102f), py(194f)), style = Stroke(ink))
                drawCircle(RetroStickerCream, py(40f), Offset(px(222f), py(194f)))
                drawCircle(coral, py(21f), Offset(px(222f), py(194f)))
                drawCircle(RetroInkColor, py(40f), Offset(px(222f), py(194f)), style = Stroke(ink))
                drawSparkle(px(68f), py(80f), py(17f), must)
            }
            "focus" -> {
                drawSwirlBackdrop(RetroSagePaperColor, listOf(Color(0xFF5C9B97), Color(0xFF94BCB0)), 14)
                drawStickerCircle(Offset(px(160f), py(184f)), py(82f), must, sh, bw, ink)
                drawCircle(RetroStickerCream, py(46f), Offset(px(160f), py(184f)))
                drawCircle(RetroInkColor, py(46f), Offset(px(160f), py(184f)), style = Stroke(ink))
                drawCircle(Color(0xFF468C8A), py(18f), Offset(px(160f), py(184f)))
                val band = Path().apply { addArc(androidx.compose.ui.geometry.Rect(px(78f), py(102f), px(242f), py(266f)), 180f, 180f) }
                drawPath(band, Color(0xFF365D66), style = Stroke(px(18f)))
                drawPath(band, RetroInkColor, style = Stroke(ink * 0.8f))
                drawRoundRect(coral, Offset(px(58f), py(162f)), Size(px(32f), py(62f)), CornerRadius(px(14f), py(14f)))
                drawRoundRect(coral, Offset(px(230f), py(162f)), Size(px(32f), py(62f)), CornerRadius(px(14f), py(14f)))
                drawSparkle(px(258f), py(90f), py(16f), teal)
            }
            "energy" -> {
                drawSunburstBackdrop(RetroPeachPaperColor, listOf(Color(0xFFE36835), Color(0xFFF0B642)), 20)
                drawStickerCircle(Offset(px(158f), py(180f)), py(86f), teal, sh, bw, ink)
                val bolt = Path().apply {
                    moveTo(px(182f), py(58f)); lineTo(px(98f), py(192f)); lineTo(px(158f), py(192f))
                    lineTo(px(126f), py(300f)); lineTo(px(238f), py(158f)); lineTo(px(176f), py(158f)); close()
                }
                drawStickerPath(bolt, must, sh * 0.6f, bw * 0.6f, ink)
                drawSparkle(px(264f), py(104f), py(19f), must)
            }
            "arabic" -> {
                drawSunburstBackdrop(RetroPeachPaperColor, listOf(Color(0xFFDE963B), Color(0xFFCA6B3E)), 16)
                drawStickerCircle(Offset(px(158f), py(182f)), py(84f), must, sh, bw, ink)
                val oud = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(px(92f), py(138f), px(204f), py(268f)))
                }
                drawStickerPath(oud, Color(0xFFC95A36), sh * 0.5f, bw * 0.5f, ink)
                drawRoundRect(RetroStickerCream, Offset(px(138f), py(70f)), Size(px(20f), py(86f)), CornerRadius(px(6f), py(6f)))
                drawCircle(RetroStickerCream, py(18f), Offset(px(148f), py(198f)))
                drawCircle(RetroInkColor, py(18f), Offset(px(148f), py(198f)), style = Stroke(ink))
                drawSparkle(px(256f), py(102f), py(17f), teal)
            }
            "food" -> {
                drawSunburstBackdrop(RetroPaperColor, listOf(Color(0xFFDF734B), Color(0xFFEAB552), Color(0xFF7DB08D)), 16)
                val saucer = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(px(74f), py(252f), px(248f), py(292f)))
                }
                drawStickerPath(saucer, teal, sh, bw, ink)
                val cup = Path().apply {
                    moveTo(px(96f), py(132f)); lineTo(px(226f), py(132f))
                    lineTo(px(210f), py(256f)); lineTo(px(112f), py(256f)); close()
                }
                drawStickerPath(cup, Color(0xFFD65C3A), sh, bw, ink)
                drawRect(RetroStickerCream, Offset(px(108f), py(168f)), Size(px(106f), py(32f)))
                drawRect(RetroInkColor, Offset(px(108f), py(168f)), Size(px(106f), py(32f)), style = Stroke(ink))
                drawLine(teal, Offset(px(130f), py(108f)), Offset(px(130f), py(66f)), strokeWidth = px(10f), cap = StrokeCap.Round)
                drawLine(must, Offset(px(164f), py(98f)), Offset(px(164f), py(54f)), strokeWidth = px(10f), cap = StrokeCap.Round)
                drawLine(coral, Offset(px(198f), py(108f)), Offset(px(198f), py(66f)), strokeWidth = px(10f), cap = StrokeCap.Round)
            }
            "aparat" -> {
                drawSunburstBackdrop(RetroPaperColor, listOf(Color(0xFFDE6358), Color(0xFFEBB24F), Color(0xFF72ABA2)), 16)
                drawLine(RetroInkColor, Offset(px(126f), py(96f)), Offset(px(88f), py(44f)), strokeWidth = px(7f), cap = StrokeCap.Round)
                drawLine(RetroInkColor, Offset(px(194f), py(96f)), Offset(px(234f), py(44f)), strokeWidth = px(7f), cap = StrokeCap.Round)
                val tv = Path().apply {
                    addRoundRect(androidx.compose.ui.geometry.RoundRect(px(64f), py(96f), px(260f), py(252f), CornerRadius(px(28f), py(28f))))
                }
                drawStickerPath(tv, teal, sh, bw, ink)
                drawRoundRect(RetroStickerCream, Offset(px(84f), py(116f)), Size(px(122f), py(116f)), CornerRadius(px(18f), py(18f)))
                drawRoundRect(RetroInkColor, Offset(px(84f), py(116f)), Size(px(122f), py(116f)), CornerRadius(px(18f), py(18f)), style = Stroke(ink))
                val play = Path().apply { moveTo(px(126f), py(144f)); lineTo(px(178f), py(174f)); lineTo(px(126f), py(204f)); close() }
                drawPath(play, Color(0xFFD84E4A))
                drawPath(play, RetroInkColor, style = Stroke(ink * 0.8f, join = StrokeJoin.Round))
            }
            "golchin" -> {
                drawSunburstBackdrop(RetroPaperColor, listOf(Color(0xFF68AD89), Color(0xFFEAB74E), Color(0xFFE07B68)), 16)
                drawLine(Color(0xFF2C694B), Offset(px(160f), py(284f)), Offset(px(160f), py(128f)), strokeWidth = px(14f), cap = StrokeCap.Round)
                drawLine(Color(0xFF2C694B), Offset(px(160f), py(238f)), Offset(px(98f), py(166f)), strokeWidth = px(12f), cap = StrokeCap.Round)
                drawLine(Color(0xFF2C694B), Offset(px(160f), py(232f)), Offset(px(226f), py(160f)), strokeWidth = px(12f), cap = StrokeCap.Round)
                drawStickerCircle(Offset(px(160f), py(108f)), py(42f), coral, sh * 0.7f, bw * 0.7f, ink)
                drawCircle(must, py(16f), Offset(px(160f), py(108f)))
                drawStickerCircle(Offset(px(96f), py(158f)), py(35f), teal, sh * 0.7f, bw * 0.7f, ink)
                drawStickerCircle(Offset(px(226f), py(154f)), py(36f), must, sh * 0.7f, bw * 0.7f, ink)
            }
            "occasion" -> {
                drawSwirlBackdrop(RetroPaperColor, listOf(Color(0xFF9D78AD), Color(0xFFEBB24E), Color(0xFFDF7569)), 16)
                val lantern = Path().apply {
                    moveTo(px(160f), py(66f)); lineTo(px(234f), py(174f)); lineTo(px(160f), py(284f)); lineTo(px(86f), py(174f)); close()
                }
                drawStickerPath(lantern, plum, sh, bw, ink)
                val inner = Path().apply {
                    moveTo(px(160f), py(98f)); lineTo(px(206f), py(174f)); lineTo(px(160f), py(252f)); lineTo(px(114f), py(174f)); close()
                }
                drawPath(inner, must)
                drawPath(inner, RetroInkColor, style = Stroke(ink))
                drawCircle(coral, py(26f), Offset(px(160f), py(174f)))
                drawCircle(RetroInkColor, py(26f), Offset(px(160f), py(174f)), style = Stroke(ink))
                drawSparkle(px(258f), py(104f), py(16f), teal)
            }
            "mood" -> {
                drawSwirlBackdrop(RetroSagePaperColor, listOf(Color(0xFF7C76AD), Color(0xFF5AA8A3)), 16)
                drawStickerCircle(Offset(px(174f), py(166f)), py(82f), must, sh, bw, ink)
                drawCircle(Color(0xFF7A72A8), py(58f), Offset(px(146f), py(166f)))
                val cloud = Path().apply {
                    addRoundRect(androidx.compose.ui.geometry.RoundRect(px(68f), py(214f), px(236f), py(266f), CornerRadius(px(26f), py(26f))))
                }
                drawStickerPath(cloud, RetroStickerCream, sh * 0.7f, bw * 0.7f, ink)
                drawSparkle(px(256f), py(98f), py(18f), must)
            }
            "newest-iranian" -> {
                drawSunburstBackdrop(RetroPaperColor, listOf(Color(0xFF5CA89C), Color(0xFFE8AE4C), Color(0xFFDF785A)), 18)
                drawStickerCircle(Offset(px(162f), py(194f)), py(86f), must, sh, bw, ink)
                drawCircle(coral, py(54f), Offset(px(162f), py(194f)))
                listOf(
                    Triple(92f, 132f, 114f) to teal,
                    Triple(128f, 88f, 158f) to RetroStickerCream,
                    Triple(164f, 114f, 132f) to teal,
                    Triple(200f, 148f, 98f) to must
                ).forEach { (geom, col) ->
                    val (x, y, bh) = geom
                    drawRoundRect(col, Offset(px(x), py(y)), Size(px(22f), py(bh)), CornerRadius(px(10f), py(10f)))
                    drawRoundRect(RetroInkColor, Offset(px(x), py(y)), Size(px(22f), py(bh)), CornerRadius(px(10f), py(10f)), style = Stroke(ink * 0.85f))
                }
                drawSparkle(px(258f), py(88f), py(18f), must)
            }
            "sarzamin" -> {
                drawSunburstBackdrop(RetroPaperColor, listOf(Color(0xFFD46F43), Color(0xFFEBB34E), Color(0xFF4CA398)), 16)
                drawStickerCircle(Offset(px(162f), py(182f)), py(92f), Color(0xFFCC6235), sh, bw, ink)
                drawCircle(RetroStickerCream, py(72f), Offset(px(162f), py(182f)))
                drawCircle(RetroInkColor, py(72f), Offset(px(162f), py(182f)), style = Stroke(ink))
                val d1 = Path().apply {
                    moveTo(px(162f), py(122f)); lineTo(px(218f), py(182f)); lineTo(px(162f), py(242f)); lineTo(px(106f), py(182f)); close()
                }
                drawPath(d1, Color(0xFF4CA398))
                drawPath(d1, RetroInkColor, style = Stroke(ink, join = StrokeJoin.Round))
                val d2 = Path().apply {
                    moveTo(px(162f), py(144f)); lineTo(px(196f), py(182f)); lineTo(px(162f), py(220f)); lineTo(px(128f), py(182f)); close()
                }
                drawPath(d2, must)
                drawPath(d2, RetroInkColor, style = Stroke(ink * 0.9f, join = StrokeJoin.Round))
                val d3 = Path().apply {
                    moveTo(px(162f), py(164f)); lineTo(px(176f), py(182f)); lineTo(px(162f), py(200f)); lineTo(px(148f), py(182f)); close()
                }
                drawPath(d3, Color(0xFFB83B33))
                drawSparkle(px(266f), py(94f), py(17f), teal)
            }
            else -> { // "mix"
                drawSwirlBackdrop(RetroSagePaperColor, listOf(Color(0xFF5AA59A), Color(0xFFE6AD4F), Color(0xFFDD745C)), 18)
                drawStickerCircle(Offset(px(126f), py(184f)), py(68f), teal, sh, bw, ink)
                drawStickerCircle(Offset(px(198f), py(166f)), py(72f), coral, sh, bw, ink)
                drawCircle(RetroStickerCream, py(26f), Offset(px(198f), py(166f)))
                drawCircle(RetroInkColor, py(26f), Offset(px(198f), py(166f)), style = Stroke(ink))
                drawCircle(RetroInkColor, py(9f), Offset(px(198f), py(166f)))
                drawSparkle(px(270f), py(94f), py(17f), must)
            }
        }
    }
}
