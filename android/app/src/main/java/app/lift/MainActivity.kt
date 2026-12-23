package app.lift

import android.app.NotificationManager
import android.os.*
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.math.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = ink, background = paper, onBackground = ink, surface = paper, surfaceContainerHigh = paper, onSurface = ink)) {
                Surface(color = paper, contentColor = ink) { App() }
            }
        }
    }

    @Composable
    fun App() {
        val db = remember { storage() }
        var today by remember { mutableStateOf(LocalDate.now()) }
        var log by remember { mutableStateOf(db.all.filterKeys { it.startsWith("d:") }.mapValues { it.value as Int }) }
        var screen by remember { mutableStateOf("练习") }
        var running by remember { mutableStateOf(false) }
        var ms by remember { mutableLongStateOf(0L) }
        var guide by remember { mutableStateOf(!db.getBoolean("read",false)) }
        var clear by remember { mutableStateOf(false) }
        var time by remember { mutableIntStateOf(db.getInt("time",-1)) }
        var haptics by remember { mutableStateOf(db.getBoolean("haptics", true)) }
        var rhythm by remember {
            mutableStateOf(Rhythm(db.getInt("lift", hold), db.getInt("relax", rest)))
        }
        var customRhythm by remember {
            mutableStateOf(Rhythm(db.getInt("customLift", hold), db.getInt("customRelax", rest)))
        }
        var seconds by remember {
            mutableLongStateOf(recordedSeconds(if (db.contains("seconds")) db.getLong("seconds", 0) else null, log.values.sum()))
        }
        fun cue(previousMs: Long?, currentMs: Long) {
            if (!haptics) return
            val lifting = rhythm.stageCue(previousMs, currentMs) ?: return
            window.decorView.performHapticFeedback(
                if (lifting) HapticFeedbackConstants.VIRTUAL_KEY else HapticFeedbackConstants.CLOCK_TICK
            )
        }
        var denied by remember { mutableStateOf(false) }
        var pending by remember { mutableIntStateOf(-1) }
        val total = log.values.sum()
        fun setTime(m: Int) {
            time = m
            db.edit().putInt("time",m).apply()
            schedule(m)
        }
        val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            if (it && pending >= 0) setTime(pending) else denied = true
        }
        DisposableEffect(Unit) {
            val observer = LifecycleEventObserver { _, e ->
                if (e == Lifecycle.Event.ON_PAUSE) running = false
                if (e == Lifecycle.Event.ON_RESUME) today = LocalDate.now()
            }
            lifecycle.addObserver(observer)
            onDispose { lifecycle.removeObserver(observer) }
        }
        DisposableEffect(running) {
            val flag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            if (running) window.addFlags(flag)
            onDispose { window.clearFlags(flag) }
        }
        LaunchedEffect(running) {
            if (!running) return@LaunchedEffect
            val origin = SystemClock.elapsedRealtime() - ms
            while (running) {
                val next = SystemClock.elapsedRealtime() - origin
                if (next / 1000 != ms / 1000) cue(ms, next)
                ms = next
                if (ms >= rhythm.duration * 1000) {
                    running = false
                    today = LocalDate.now()
                    val key = "d:$today"
                    val count = (log[key] ?: 0) + reps
                    seconds += rhythm.duration
                    db.edit().putInt(key,count).putLong("seconds", seconds).apply()
                    log = log + (key to count)
                    screen = "完成"
                    ms = 0
                    break
                }
                delay(32)
            }
        }
        fun home() { running = false; ms = 0; screen = "练习"; today = LocalDate.now() }
        BackHandler(screen != "练习") { if (running) running = false else home() }
        if (guide || clear) AlertDialog(
            onDismissRequest = { guide = false; clear = false },
            title = { Text(if (clear) "清除全部记录和勋章？" else "第一次练习") },
            text = { Text(if (clear) "清除后无法恢复，提醒时间保留。" else
                "像忍住排气一样轻轻向内上方提起，再完全放松。自然呼吸，不要夹臀。节奏仅作示例，疼痛时请停止并咨询专业人员。") },
            confirmButton = { TextButton(onClick = {
                if (clear) {
                    val edit = db.edit()
                    log.keys.forEach { edit.remove(it) }
                    seconds = 0
                    edit.remove("seconds").apply()
                    log = emptyMap()
                    clear = false
                } else { guide = false; db.edit().putBoolean("read",true).apply() }
            }) { Text(if (clear) "确认清除" else "知道了") } },
            dismissButton = { if (clear) TextButton(onClick = { clear = false }) { Text("取消") } }
        )
        val updates = rememberUpdates(screen == "练习" && !guide && !clear)
        val background = when(screen) {
            "练习","节奏" -> butter
            "勋章" -> lilac
            "完成" -> mint
            else -> paper
        }
        Column(Modifier.fillMaxSize().background(background).statusBarsPadding()
            .background(if(screen in tabs) paper else background).navigationBarsPadding()) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().background(background).drawBehind {
                if (screen == "练习") drawRect(Brush.radialGradient(
                    listOf(Color(0xFFFFF6B9),Color.Transparent), Offset(size.width*.5f,size.height*.38f), size.width*.66f))
            },
                contentAlignment=Alignment.TopCenter) {
                val viewport = maxHeight
                val stageHeight = minOf(maxWidth*.72f,viewport*.36f,268.dp).coerceAtLeast(170.dp)
                key(screen) {
                    Column(Modifier.widthIn(max=480.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                        .heightIn(min=viewport).padding(horizontal=20.dp,vertical=18.dp),
                        horizontalAlignment=Alignment.CenterHorizontally,
                        verticalArrangement=Arrangement.SpaceBetween) {
                        when (screen) {
                            "练习" -> Home(rhythm,today,log["d:$today"] ?: 0,time,stageHeight,
                                { screen="设置" },{guide=true},{
                                    screen="节奏"
                                    running=true
                                    cue(null, 0)
                                })
                            "记录" -> History(today,log,seconds) { clear=true }
                            "勋章" -> Book(total,((viewport.value-96)/4-48).toInt().coerceIn(70,106))
                            "节奏" -> Training(rhythm,ms,running,stageHeight,{running=!running},{home()})
                            "完成" -> Finished(rhythm,total,stageHeight,{home()},{screen="记录"})

                            "设置" -> SettingsScreen(
                                time, haptics, updates,
                                denied || (time >= 0 && !getSystemService(NotificationManager::class.java).areNotificationsEnabled()),
                                rhythm = rhythm,
                                customRhythm = customRhythm,
                                changeRhythm = { selected, custom ->
                                    rhythm = selected
                                    val edit = db.edit().putInt("lift", selected.lift).putInt("relax", selected.relax)
                                    if (custom) {
                                        customRhythm = selected
                                        edit.putInt("customLift", selected.lift).putInt("customRelax", selected.relax)
                                    }
                                    edit.apply()
                                },
                                back = { home() },
                                changeHaptics = {
                                    haptics = it
                                    db.edit().putBoolean("haptics", it).apply()
                                },
                                disableReminder = { setTime(-1); denied = false }
                            ) { selected ->
                                pending = selected
                                denied = false
                                if (Build.VERSION.SDK_INT >= 33) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                else if (getSystemService(NotificationManager::class.java).areNotificationsEnabled()) setTime(pending)
                                else denied = true
                            }
                        }
                    }
                }
                if (screen=="完成") Celebration()
            }
            if(screen in tabs) Navigation(screen) { today=LocalDate.now();screen=it }
        }
    }
}
