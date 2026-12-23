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
fun History(today: LocalDate, log: Map<String,Int>, seconds: Long, clear: ()->Unit) {
    val total = log.values.sum()
    var selected by remember(today) { mutableStateOf(today) }
    var menu by remember { mutableStateOf(false) }
    val start = firstDay(today)
    fun groups(day: LocalDate) = (log["d:$day"] ?: 0)/reps
    val week = (6 downTo 0).map { today.minusDays(it.toLong()) }
    Line {
        Heading("练习记录")
        Box {
            IconButton(onClick={menu=true},modifier=Modifier.semantics { contentDescription="记录管理" }) {
                Glyph(R.drawable.art_calendar_days)
            }
            DropdownMenu(expanded=menu,onDismissRequest={menu=false}) {
                DropdownMenuItem(text={Text("回到今天")},onClick={selected=today;menu=false})
                DropdownMenuItem(text={Text("清除记录")},onClick={menu=false;clear()})
            }
        }
    }
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp)).background(mint)) {
        Box(Modifier.align(Alignment.BottomEnd).offset((-8).dp,9.dp)) { Sticker(4,102,angle=12f) }
        Column(Modifier.padding(18.dp)) {
            Text("累计轻提",fontWeight=FontWeight.Bold)
            Row(verticalAlignment=Alignment.Bottom) {
                Text("$total",fontSize=48.sp,lineHeight=54.sp,fontWeight=FontWeight.Black)
                Text(" 次",Modifier.padding(bottom=5.dp))
            }
            val elapsed = if (seconds in 1..59) "$seconds 秒" else "${(seconds/60.0).roundToInt()} 分钟"
            Text("练了 ${log.size} 天　·　共 $elapsed",fontSize=13.sp)
        }
    }
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Line {
            Heading("近 13 周",18)
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                Text("少",fontSize=11.sp)
                gridColors.forEach { Box(Modifier.size(10.dp).background(it,RoundedCornerShape(3.dp))) }
                Text("多",fontSize=11.sp)
            }
        }
        Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
            repeat(7) { r ->
                Row(horizontalArrangement=Arrangement.spacedBy(4.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text("一 三 五 日"[r].toString(),Modifier.width(17.dp),fontSize=11.sp,lineHeight=13.sp,color=quiet)
                    repeat(13) { c ->
                        val day=start.plusDays(c*7L+r)
                        val n=groups(day)
                        val base=Modifier.weight(1f).aspectRatio(1f)
                        if(day>today) Spacer(base) else {
                            val shape=RoundedCornerShape(4.dp)
                            Box(base.background(gridColors[min(n,3)],shape)
                                .then(if(day==selected) Modifier.border(2.dp,ink,shape) else Modifier)
                                .semantics { contentDescription="$day $n 组" }.clickable { selected=day })
                        }
                    }
                }
            }
        }
        Text("${selected.monthValue}月${selected.dayOfMonth}日　${groups(selected)} 组 · ${groups(selected)*reps} 次",fontSize=13.sp,color=quiet)
    }
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Line {
            Heading("近 7 天",18)
            Text("共 ${week.sumOf { groups(it) }} 组",fontSize=13.sp,color=quiet)
        }
        val peak=max(3,week.maxOf { groups(it) })
        Row(verticalAlignment=Alignment.Bottom) {
            week.forEach { day ->
                val n=groups(day)
                Column(Modifier.weight(1f).clickable { selected=day },horizontalAlignment=Alignment.CenterHorizontally) {
                    if(n>0) Text("$n",fontSize=12.sp)
                    Box(Modifier.fillMaxWidth(.65f).height(max(4,60*n/peak).dp)
                        .background(if(day==selected)gridColors.last() else mint,RoundedCornerShape(6.dp,6.dp,2.dp,2.dp)))
                    Text(if(day==today)"今" else day.dayOfMonth.toString(),fontSize=13.sp)
                }
            }
        }
    }
}
