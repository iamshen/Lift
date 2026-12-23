package app.lift

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import java.time.LocalDate
import kotlin.math.*

@Composable
fun Glyph(id: Int, size: Int = 22, tint: Color = ink) {
    Icon(painterResource(id), null, Modifier.size(size.dp), tint)
}

@Composable
fun Sticker(i: Int, size: Int, locked: Boolean = false, angle: Float = 0f) {
    val res = listOf(R.drawable.art_badge_1,R.drawable.art_badge_2,R.drawable.art_badge_3,
        R.drawable.art_badge_4,R.drawable.art_badge_5,R.drawable.art_badge_6,
        R.drawable.art_badge_7,R.drawable.art_badge_8)
    Image(painterResource(res[i]), null, Modifier.size(size.dp).rotate(angle)
        .alpha(if (locked) .48f else 1f).shadow(2.dp,CircleShape,clip=false).background(paper,CircleShape),
        colorFilter = if (locked) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(.1f) }) else null)
}

@Composable
fun Stage(height: Dp, elapsed: Long? = null, paused: Boolean = false, rhythm: Rhythm = Rhythm()) {
    val motion = android.animation.ValueAnimator.areAnimatorsEnabled()
    val animatedMs = if (motion && !paused) elapsed else null
    val f = animatedMs?.let(rhythm::liftProgress) ?: 0f
    val bob = if (motion && elapsed == null) rememberInfiniteTransition(label="待机")
        .animateFloat(0f,1f,infiniteRepeatable(tween(1600,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="浮动").value else 0f
    Box(Modifier.fillMaxWidth().height(height),contentAlignment=Alignment.Center) {
        Canvas(Modifier.align(Alignment.BottomCenter).offset(y=(-6).dp).fillMaxWidth(.48f)
            .height(14.dp).scale(1-.4f*f)) { drawOval(Color(0x2B7D5217)) }
        Image(painterResource(R.drawable.art_twinkle),null,Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().graphicsLayer {
            transformOrigin = TransformOrigin(.5f,1f)
            translationY = -(14+10*bob+30*f).dp.toPx()
            rotationZ = -3*bob
            if (animatedMs != null) {
                scaleX = 1.12f - .36f * f
                scaleY = .90f + .16f * f
            }
        }) {
            Image(painterResource(R.drawable.art_peach), null, Modifier.fillMaxSize())
            if (animatedMs != null)
                PeachFace(rhythm.expressionProgress(animatedMs))
        }
    }
}

@Composable
private fun PeachFace(t: Float) {
    Canvas(Modifier.fillMaxSize()) {
        // 与底图的 ContentScale.Fit 共用 300 × 230 画布。
        val fit = min(size.width / 300, size.height / 230)
        translate((size.width - 300 * fit) / 2, (size.height - 230 * fit) / 2) {
            scale(fit, fit, Offset.Zero) {
                drawRect(Color(0xFFFFB28D), Offset(89f, 114f), Size(127f, 39f))
                val coral = Color(0xFFF67459)
                val radius = 6 + 2 * t
                for (cheek in listOf(Offset(103f, 142f), Offset(201f, 138f))) {
                    drawOval(coral, cheek - Offset(13f, radius), Size(26f, radius * 2))
                }
                val line = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val eyes = Path().apply {
                    moveTo(114f, 131 - 11 * t)
                    quadraticTo(119 + 3 * t, 124f, 124 + 6 * t, 124 + 4 * t)
                    quadraticTo(130 - 7 * t, 124 + 7 * t, 135 - 20 * t, 130 + 4 * t)
                    moveTo(188 - t, 126 - 9 * t)
                    quadraticTo(183 - 4 * t, 120 + 2 * t, 177 - 6 * t, 120 + 7 * t)
                    quadraticTo(172 + 7 * t, 120 + 10 * t, 167 + 20 * t, 128 + 4 * t)
                }
                drawPath(eyes, ink, style = line)
                val mouth = Path().apply {
                    moveTo(139 + 6 * t, 138 + 4 * t)
                    quadraticTo(146 + 3 * t, 140 - 3 * t, 153f, 139 + 2 * t)
                    quadraticTo(160 - 3 * t, 139 - 3 * t, 167 - 6 * t, 136 + 4 * t)
                    quadraticTo(165 - 8 * t, 150 - 14 * t, 154 - t, 151 - 10 * t)
                    quadraticTo(144 + 5 * t, 151 - 14 * t, 139 + 6 * t, 138 + 4 * t)
                    close()
                }
                drawPath(mouth, ink)
                drawPath(mouth, ink, style = line)
                scale(1 - t, 1 - t, Offset(153f, 140f)) {
                    drawPath(Path().apply {
                        moveTo(146f, 147f)
                        quadraticTo(153f, 141f, 161f, 146f)
                        quadraticTo(154f, 154f, 146f, 147f)
                    }, coral)
                }
            }
        }
    }
}

@Composable
fun Celebration() {
    if (!android.animation.ValueAnimator.areAnimatorsEnabled()) return
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f,tween(1800,easing=LinearOutSlowInEasing)) }
    val colors = listOf(Color.White,Color(0xFFFF7346),Color(0xFF9870FF),Color(0xFFFFDB46))
    Canvas(Modifier.fillMaxSize()) {
        val t = progress.value
        val scale = .05f+1.3f*t
        repeat(52) { i ->
            val pt = center + Offset((i*113%360-180)*size.width/360,(70+i*67%480-370)*size.height/740)*scale + Offset(0f,40.dp.toPx()*t)
            rotate(i*23f,pt) {
                drawRect(colors[i%4],pt,Size(6.dp.toPx()*scale,14.dp.toPx()*scale),min(1f,(1-t)/.3f))
            }
        }
    }
}
