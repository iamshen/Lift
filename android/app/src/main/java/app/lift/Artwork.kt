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
fun Stage(height: Dp, elapsed: Long? = null) {
    val motion = android.animation.ValueAnimator.areAnimatorsEnabled()
    val f = if (motion && elapsed != null) liftProgress(elapsed) else 0f
    val bob = if (motion && elapsed == null) rememberInfiniteTransition(label="待机")
        .animateFloat(0f,1f,infiniteRepeatable(tween(1600,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="浮动").value else 0f
    Box(Modifier.fillMaxWidth().height(height),contentAlignment=Alignment.Center) {
        Canvas(Modifier.align(Alignment.BottomCenter).offset(y=(-6).dp).fillMaxWidth(.48f)
            .height(14.dp).scale(1-.4f*f)) { drawOval(Color(0x2B7D5217)) }
        Image(painterResource(R.drawable.art_twinkle),null,Modifier.fillMaxSize())
        Image(painterResource(R.drawable.art_peach),null,Modifier.fillMaxSize().graphicsLayer {
            transformOrigin = TransformOrigin(.5f,1f)
            translationY = -(14+10*bob+30*f).dp.toPx()
            rotationZ = -3*bob
            scaleX = 1-.09f*f
            scaleY = 1+.035f*f
        })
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
