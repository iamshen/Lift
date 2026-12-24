package app.lift

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.core.content.edit
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.*
import java.io.File
import java.util.UUID

class Updates(private val context: Context, private val scope: CoroutineScope) {
    private val prefs = context.getSharedPreferences("updates", Context.MODE_PRIVATE)
    private val installed = context.packageManager.getPackageInfo(context.packageName, 0)
    val version = installed.versionName
    var auto by mutableStateOf(prefs.getBoolean("auto", true))
        private set
    var manual by mutableStateOf(false)
    var checking by mutableStateOf(false)
    internal var release by mutableStateOf<Release?>(null)
        private set
    var message by mutableStateOf("")
    var progress by mutableIntStateOf(-1)
    var ready by mutableStateOf<File?>(null)
    private var job: Job? = null

    fun toggle(enabled: Boolean) {
        auto = enabled
        prefs.edit { putBoolean("auto", enabled) }
        if (!auto && !manual) dismiss()
    }

    fun check(user: Boolean) {
        val now = System.currentTimeMillis()
        if (!user && (!auto || !checkDue(now, prefs.getLong("checked", 0)))) return
        dismiss()
        manual = user
        checking = true
        prefs.edit { putLong("checked", now) }
        job = scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { latestRelease() }
                if (result.shouldOffer(installed.code(), prefs.getLong("skip", 0), user)) release = result
                else if (user) message = "已是最新版本"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (user) message = if (e is java.io.FileNotFoundException) "最新发布尚未提供更新信息" else "无法获取更新，请检查网络后重试"
            }
            checking = false
        }
    }

    fun dismiss(skip: Boolean = false) {
        if (skip) release?.let { prefs.edit { putLong("skip", it.code) } }
        job?.cancel()
        ready?.delete()
        ready = null
        progress = -1
        release = null
        checking = false
        message = ""
    }

    fun start() {
        val target = release ?: return
        manual = true
        message = ""
        progress = 0
        job = scope.launch {
            val file = File(context.updateDir(), "${UUID.randomUUID()}.apk")
            var keep = false
            try {
                val transfer = currentCoroutineContext()
                withContext(Dispatchers.IO) {
                    download(context, target, file) { value ->
                        scope.launch { if (transfer.isActive && ready == null) progress = value }
                    }
                }
                ready = file
                keep = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = if (e is IllegalArgumentException) "安装包校验失败，已停止安装" else "下载失败，请检查网络和存储空间"
            } finally {
                if (!keep) file.delete()
            }
            progress = -1
        }
    }
}

@Composable
fun UpdateSettings(state: Updates) {
    Row(Modifier.fillMaxWidth().toggleable(state.auto, role = Role.Switch, onValueChange = state::toggle)
        .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("自动检查更新", fontWeight = FontWeight.Bold)
            Text(if (BuildConfig.CNB_REPO.isEmpty()) "启动时连接 GitHub，每天最多一次" else "启动时检查，每天最多一次（CNB、GitHub）", fontSize = 14.sp, color = quiet)
        }
        Switch(state.auto, onCheckedChange = null)
    }
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { state.check(true) }
        .padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("检查更新", Modifier.weight(1f), fontWeight = FontWeight.Bold)
        Text("v${state.version}", color = quiet)
        Glyph(R.drawable.art_chevron_right, 18)
    }
}

@Composable
fun rememberUpdates(home: Boolean): Updates {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { Updates(context.applicationContext, scope) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val foreground by lifecycle.currentStateFlow.collectAsState()
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            context.updateDir().listFiles()?.filter { it.lastModified() < System.currentTimeMillis() - 86_400_000L }
                ?.forEach { it.delete() }
        }
        if (!state.manual) state.check(false)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        state.message = if (context.packageManager.canRequestPackageInstalls()) "" else "需要允许轻提安装应用才能继续"
    }
    fun install(file: File) {
        try {
            if (!file.isFile) {
                state.ready = null
                state.message = "安装包已失效，请重新下载"
            } else if (!context.packageManager.canRequestPackageInstalls()) {
                state.message = "请在系统设置中允许轻提安装应用"
                permission.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri()))
            } else {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
                context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                state.ready = null // The system installer still needs to read the file.
                state.dismiss()
            }
        } catch (_: RuntimeException) {
            state.message = "无法打开安装程序，请检查系统安装权限"
        }
    }
    val file = state.ready
    LaunchedEffect(file, foreground, state.message) {
        if (file != null && foreground == Lifecycle.State.RESUMED && state.message.isEmpty()) install(file)
    }
    val target = state.release
    val busy = state.progress >= 0
    if ((state.manual || home) && (target != null || state.message.isNotEmpty() || state.manual && state.checking)) {
        val title = when {
            state.checking -> "正在检查更新"
            busy -> if (state.progress == 100) "正在校验安装包" else "正在下载更新"
            file != null -> "准备安装"
            target != null -> "发现新版本 v${target.name}"
            else -> "检查更新"
        }
        AlertDialog(onDismissRequest = { state.dismiss() }, title = { Heading(title) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.message.isNotEmpty()) Text(state.message)
                    else if (target != null) {
                        if (busy) {
                            LinearProgressIndicator(progress = { state.progress / 100f }, modifier = Modifier.fillMaxWidth())
                            Text("${state.progress}%")
                        } else Text(target.notes)
                        Text("%.1f MB".format(target.size / 1_000_000.0), color = quiet)
                    }
                }
            },
            confirmButton = {
                when {
                    busy || state.checking -> TextButton(onClick = { state.dismiss() }) { Text("取消") }
                    file != null -> Button(onClick = { state.message = "" }) { Text("继续安装") }
                    target != null -> Button(onClick = state::start) { Text(if (state.message.isEmpty()) "立即更新" else "重新下载") }
                    else -> TextButton(onClick = { state.dismiss() }) { Text("知道了") }
                }
            },
            dismissButton = {
                if (target != null && !busy) {
                    if (file == null) TextButton(onClick = { state.dismiss(true) }) { Text("跳过此版本") }
                    TextButton(onClick = { state.dismiss() }) { Text("稍后再说") }
                }
            })
    }
    return state
}
