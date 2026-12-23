package app.lift

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimeSheet(initial: Int, dismiss: () -> Unit, confirm: (Int) -> Unit) {
    val hours = rememberLazyListState(24 * 1000 + initial / 60)
    val minutes = rememberLazyListState(60 * 1000 + initial % 60)
    ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = paper, contentColor = ink, dragHandle = null
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
            val row = with(LocalDensity.current) { maxOf(48.dp, 38.sp.toDp()) }
            val radius = if (maxHeight >= row * 5 + 160.dp) 2 else 1
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Heading("每日提醒", 22)
                Spacer(Modifier.height(12.dp))
                Box(Modifier.widthIn(max = 320.dp).fillMaxWidth().height(row * (2 * radius + 1)),
                    contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxWidth().height(row).background(butter, RoundedCornerShape(16.dp)))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TimeWheel(hours, 24, "小时", row, radius)
                        Text(":", fontSize = 28.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clearAndSetSemantics {})
                        TimeWheel(minutes, 60, "分钟", row, radius)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = dismiss, modifier = Modifier.weight(1f).heightIn(min = 58.dp),
                        shape = RoundedCornerShape(19.dp)) {
                        Text("取消", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.weight(1f)) {
                        Action("确定") { confirm(hours.centerIndex % 24 * 60 + minutes.centerIndex % 60) }
                    }
                }
            }
        }
    }
}

// Equal padding above and below leaves exactly one row in the unpadded viewport.
private val LazyListState.centerIndex: Int
    get() {
        val size = layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: return firstVisibleItemIndex
        return firstVisibleItemIndex + if (firstVisibleItemScrollOffset * 2 >= size) 1 else 0
    }

@Composable
private fun RowScope.TimeWheel(state: LazyListState, count: Int, label: String, row: Dp, radius: Int) {
    val selected by remember(state) { derivedStateOf { state.centerIndex } }
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    fun choose(index: Int) {
        scope.launch { state.animateScrollToItem(index) }
    }
    LaunchedEffect(state) {
        snapshotFlow { selected }.drop(1).collect {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }
    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxHeight().clearAndSetSemantics {
            contentDescription = label
            stateDescription = "${selected % count}$label"
            customActions = listOf(
                CustomAccessibilityAction("增加$label") { choose(selected + 1); true },
                CustomAccessibilityAction("减少$label") { choose(selected - 1); true }
            )
        },
        state = state, contentPadding = PaddingValues(vertical = row * radius),
        flingBehavior = rememberSnapFlingBehavior(state)
    ) {
        items(count * 2001) { index ->
            val distance = abs(index - selected)
            Box(Modifier.fillMaxWidth().height(row).clickable { choose(index) },
                contentAlignment = Alignment.Center) {
                Text((index % count).toString().padStart(2, '0'),
                    fontSize = if (distance == 0) 30.sp else 22.sp,
                    fontWeight = if (distance == 0) FontWeight.Black else FontWeight.Medium,
                    color = when (distance) { 0 -> ink; 1 -> quiet; else -> quiet.copy(alpha = .55f) })
            }
        }
    }
}
