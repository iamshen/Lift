package app.lift

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

private val presets = listOf("轻松" to Rhythm(2, 5), "标准" to Rhythm(), "进阶" to Rhythm(5, 5))
private val Rhythm.summary get() = "提起 ${lift} 秒 · 放松 ${relax} 秒"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RhythmSetting(current: Rhythm, custom: Rhythm, change: (Rhythm, Boolean) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val name = presets.firstOrNull { it.second == current }?.first
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { open = true }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("练习节奏", fontWeight = FontWeight.Bold)
            Text(current.summary, fontSize = 14.sp, color = quiet)
        }
        Text(name ?: "自定义")
        Glyph(R.drawable.art_chevron_right, 18)
    }
    if (!open) return
    var editing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(if (name == null) current else custom) }
    ModalBottomSheet(onDismissRequest = { open = false }, containerColor = paper, contentColor = ink,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), dragHandle = null) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            if (editing) {
                Line {
                    IconButton(onClick = { editing = false }, modifier = Modifier.semantics {
                        contentDescription = "返回节奏选择"
                    }) { Glyph(R.drawable.art_arrow_left) }
                    Heading("自定义节奏", 22)
                    Spacer(Modifier.width(48.dp))
                }
                Text("$reps 次 · ${draft.duration} 秒", color = quiet)
                Spacer(Modifier.height(12.dp))
                SecondsControl("提起", draft.lift) { draft = draft.copy(lift = it) }
                SecondsControl("放松", draft.relax) { draft = draft.copy(relax = it) }
                Spacer(Modifier.height(12.dp))
                Action("确定") { change(draft, true); open = false }
                return@Column
            }
            Heading("练习节奏", 22)
            Spacer(Modifier.height(12.dp))
            presets.forEach { (label, rhythm) ->
                val selected = current == rhythm
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        .selectable(selected, role = Role.RadioButton) {
                            change(rhythm, false)
                            open = false
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) butter else ink.copy(alpha = .05f), contentColor = ink
                ) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Line {
                                Text(label, fontWeight = FontWeight.Bold)
                                Text("${rhythm.duration} 秒", fontSize = 14.sp)
                            }
                            Text(rhythm.summary, fontSize = 14.sp)
                        }
                        RadioButton(selected, onClick = null, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { editing = true }
                .padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("自定义", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                if (name == null) Text("已选", color = quiet)
                Glyph(R.drawable.art_chevron_right, 18)
            }
        }
    }
}

@Composable
private fun SecondsControl(label: String, value: Int, change: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        IconButton(onClick = { change(value - 1) }, enabled = value > 1,
            modifier = Modifier.semantics { contentDescription = "减少${label}时间" }) {
            Text("−", fontSize = 24.sp)
        }
        Text("$value 秒", Modifier.widthIn(min = 68.dp).semantics {
            liveRegion = LiveRegionMode.Polite
        }, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
        IconButton(onClick = { change(value + 1) }, enabled = value < 10,
            modifier = Modifier.semantics { contentDescription = "增加${label}时间" }) {
            Text("+", fontSize = 24.sp)
        }
    }
}
