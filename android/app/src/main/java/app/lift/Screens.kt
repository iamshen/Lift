package app.lift

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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

val tabs = listOf("练习","记录","勋章")
val quiet = Color(0xFF565E55)

@Composable
fun Heading(label: String, size: Int = 27) {
    Text(label,fontSize=size.sp,lineHeight=(size*1.32).sp,fontWeight=FontWeight.Black,
        textAlign=TextAlign.Center,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
}

@Composable
fun Action(label: String, icon: Int? = null, click: () -> Unit) {
    Button(onClick=click, modifier=Modifier.fillMaxWidth().heightIn(min=58.dp),
        shape=RoundedCornerShape(19.dp),colors=ButtonDefaults.buttonColors(containerColor=ink,contentColor=Color.White)) {
        if(icon!=null) { Glyph(icon,20,Color.White); Spacer(Modifier.width(10.dp)) }
        Text(label,fontWeight=FontWeight.Bold,fontSize=18.sp)
    }
}

@Composable
fun Line(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,
        verticalAlignment=Alignment.CenterVertically,content=content)
}

@Composable
fun Navigation(screen: String, select: (String)->Unit) {
    val icons = listOf(
        R.drawable.art_nav_practice to R.drawable.art_nav_practice_filled,
        R.drawable.art_nav_history to R.drawable.art_nav_history_filled,
        R.drawable.art_nav_medal to R.drawable.art_nav_medal_filled
    )
    HorizontalDivider(color = ink.copy(.08f))
    Row(Modifier.fillMaxWidth().background(paper).selectableGroup()) {
        tabs.forEachIndexed { i, name ->
            val active = screen == name
            val tint = if (active) ink else quiet
            Column(
                Modifier.weight(1f).selectable(selected = active, role = Role.Tab) { select(name) }
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val (outline, filled) = icons[i]
                Box(Modifier.padding(vertical = 4.dp)) {
                    Glyph(if (active) filled else outline, 24, tint)
                }
                Text(name, fontSize = 12.sp, lineHeight = 17.sp, color = tint,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
fun Home(rhythm: Rhythm, today: LocalDate, count: Int, time: Int, height: Dp, settings: ()->Unit, guide: ()->Unit, start: ()->Unit) {
    Line {
        Text("轻提 LIFT!",fontSize=25.sp,fontWeight=FontWeight.Black,fontStyle=FontStyle.Italic)
        Row(Modifier.clip(CircleShape).background(Color.White.copy(.52f)).clickable(role=Role.Button,onClick=settings)
            .semantics { contentDescription="设置" }.padding(12.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Glyph(R.drawable.art_settings,24)
            if(time>=0) Text(" %02d:%02d".format(time/60,time%60))
        }
    }
    Column(horizontalAlignment=Alignment.CenterHorizontally) {
        Heading(if(count==0) "今天提了么？" else "今天，提过啦！",34)
        Text("${today.monthValue}月${today.dayOfMonth}日　·　今日已完成 ${count/reps} 组",fontSize=14.sp)
    }
    Stage(height)
    Line {
        listOf(R.drawable.art_timer to "${rhythm.duration} 秒",R.drawable.art_repeat_2 to "$reps 次",
            R.drawable.art_wind to "提${rhythm.lift} 松${rhythm.relax}").forEachIndexed { index,(icon,label) ->
            if(index!=0) VerticalDivider(Modifier.height(42.dp),color=ink.copy(.2f))
            val weight = when (index) { 0 -> 1f; 1 -> .8f; else -> 1.4f }
            Column(Modifier.weight(weight),horizontalAlignment=Alignment.CenterHorizontally) {
                Glyph(icon,19)
                Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
    }
    Column(horizontalAlignment=Alignment.CenterHorizontally) {
        Action("开始练习",R.drawable.art_play,start)
        TextButton(onClick=guide) { Glyph(R.drawable.art_circle_question_mark,16); Text(" 第一次怎么练？") }
    }
}

@Composable
fun SettingsScreen(
    time: Int, haptics: Boolean, updates: Updates, denied: Boolean, back: () -> Unit,
    rhythm: Rhythm, customRhythm: Rhythm, changeRhythm: (Rhythm, Boolean) -> Unit,
    changeHaptics: (Boolean) -> Unit, disableReminder: () -> Unit, confirmTime: (Int) -> Unit
) {
    var choosingTime by remember { mutableStateOf(false) }
    if (choosingTime) {
        ReminderTimeSheet(if (time < 0) 20 * 60 else time, dismiss = { choosingTime = false }) {
            choosingTime = false
            confirmTime(it)
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Line {
            IconButton(onClick = back, modifier = Modifier.semantics { contentDescription = "返回首页" }) {
                Glyph(R.drawable.art_arrow_left)
            }
            Heading("设置")
            Spacer(Modifier.width(48.dp))
        }
        RhythmSetting(rhythm, customRhythm, changeRhythm)
        HorizontalDivider(color = ink.copy(.1f))
        Row(Modifier.fillMaxWidth().toggleable(haptics, role = Role.Switch, onValueChange = changeHaptics)
            .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("阶段震动", fontWeight = FontWeight.Bold)
                Text("提起、放松时轻震", fontSize = 14.sp, color = quiet)
            }
            Switch(checked = haptics, onCheckedChange = null)
        }
        HorizontalDivider(color = ink.copy(.1f))
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "选择时间", onClick = { choosingTime = true })
            .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("每日提醒", fontWeight = FontWeight.Bold)
                Text("留一分钟给自己", fontSize = 14.sp, color = quiet)
            }
            Text(if (time < 0) "选择时间" else "%02d:%02d".format(time / 60, time % 60))
            Glyph(R.drawable.art_chevron_right, 18)
        }
        if (denied) Text("请在系统设置中允许通知")
        if (time >= 0) TextButton(onClick = disableReminder) { Text("关闭提醒") }
        HorizontalDivider(color = ink.copy(.1f))
        UpdateSettings(updates)
    }
}

@Composable
fun Training(rhythm: Rhythm, ms: Long, running: Boolean, height: Dp, toggle: ()->Unit, exit: ()->Unit) {
    val p = rhythm.phase((ms/1000).toInt()) ?: return
    Line {
        IconButton(onClick={ if(running) toggle() else exit() },
            modifier=Modifier.background(Color.White.copy(.55f),CircleShape)
                .semantics { contentDescription=if(running) "暂停" else "结束且不记录" }) { Glyph(R.drawable.art_arrow_left) }
        Text("第 ${p.round} / $reps 次",fontWeight=FontWeight.Bold)
        Spacer(Modifier.width(48.dp))
    }
    Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        repeat(reps) { Box(Modifier.weight(1f).height(7.dp).background(if(it<p.round) ink else ink.copy(.15f),CircleShape)) }
    }
    Column(horizontalAlignment=Alignment.CenterHorizontally) {
        Heading(if(!running) "已暂停，请放松" else if(p.lifting) "轻轻提起" else "完全放松")
        Row(verticalAlignment=Alignment.Bottom) {
            Text(p.left.toString(),fontSize=64.sp,lineHeight=75.sp,fontWeight=FontWeight.Black)
            Text(" 秒",Modifier.padding(bottom=10.dp))
        }
    }
    Stage(height, ms, paused = !running, rhythm = rhythm)
    Text("自然呼吸，不要憋气")
    Column(horizontalAlignment=Alignment.CenterHorizontally) {
        Action(if(running) "暂停" else "继续",if(running) R.drawable.art_pause else R.drawable.art_play,toggle)
        TextButton(onClick=exit) { Text("结束且不记录") }
    }
}

@Composable
fun Finished(rhythm: Rhythm, total: Int, height: Dp, home: ()->Unit, history: ()->Unit) {
    Column(horizontalAlignment=Alignment.CenterHorizontally) {
        Heading("提得漂亮！",34)
        Text("$reps 次轻提 · ${rhythm.duration} 秒")
    }
    Stage(height)
    Column(horizontalAlignment=Alignment.CenterHorizontally) {
        if(unlocked(total)>unlocked(total-reps)) Heading("新勋章 · "+names[unlocked(total)-1],20)
        Text(tips[(total/reps-1)%tips.size])
    }
    Column(horizontalAlignment=Alignment.CenterHorizontally) {
        Action("完成",click=home)
        TextButton(onClick=history) { Text("查看记录"); Glyph(R.drawable.art_chevron_right,18) }
    }
}

@Composable
fun Book(total: Int, size: Int) {
    var selected by remember { mutableIntStateOf(-1) }
    Line {
        Heading("勋章贴纸册")
        Row(Modifier.background(Color.White.copy(.62f),CircleShape).padding(12.dp,7.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Glyph(R.drawable.art_trophy,17)
            Text(" ${unlocked(total)} / ${limits.size}",fontWeight=FontWeight.Bold)
        }
    }
    repeat(4) { row ->
        Line {
            repeat(2) { col ->
                val i=row*2+col
                val locked=total<limits[i]
                Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable { selected=i },
                    horizontalAlignment=Alignment.CenterHorizontally) {
                    Sticker(i,size,locked,if(col==0) -6f else 7f)
                    Text(names[i],fontWeight=FontWeight.Bold)
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Glyph(if(locked) R.drawable.art_lock_keyhole else R.drawable.art_check,13)
                        Text(if(locked) " 累计 ${limits[i]} 次" else " 已获得",fontSize=12.sp,color=Color(0xFF534B6A))
                    }
                }
            }
        }
    }
    if(selected>=0) {
        val i=selected
        AlertDialog(onDismissRequest={selected=-1},title={ Heading(names[i]) },
            text={
                Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,
                    verticalArrangement=Arrangement.spacedBy(16.dp)) {
                    Sticker(i,160)
                    Heading(jokes[i],18)
                    Text(if(total>=limits[i]) "已获得 · 累计 ${limits[i]} 次解锁" else "累计 ${limits[i]} 次解锁 · 目前 $total 次")
                }
            },confirmButton={ TextButton(onClick={selected=-1}) { Text("关闭") } })
    }
}
