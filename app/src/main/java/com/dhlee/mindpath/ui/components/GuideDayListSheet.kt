package com.dhlee.mindpath.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dhlee.mindpath.data.GuideContent
import com.dhlee.mindpath.data.GuideDay
import kotlinx.coroutines.launch

private val SheetAccent = Color(0xFF6366F1) // Indigo 500
private val SheetDone = Color(0xFF0D9488)   // Teal 600 (기록 탭의 "가이드 Day N" 태그와 같은 색)

private enum class GuideDayStatus { DONE, NEXT, LOCKED }

/**
 * 7일 가이드 목록 (복습용).
 * - 마친 날: "다시 하기" -> 그날 안내 + 세션을 다시 진행. 진행도는 변하지 않음
 *   (SettingsRepository.completeGuideDay가 더 큰 값만 저장하므로 지난 날을 해도 뒤로 가지 않음)
 * - 다음 날: "오늘의 가이드" -> 카드를 누른 것과 같음
 * - 아직 안 연 날: 흐리게 보여주기만 하고 누를 수 없음
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideDayListSheet(
    completedDay: Int,
    onStartDay: (day: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    // 시트를 내리는 애니메이션이 끝난 뒤 이동 -> 시트가 남은 채 화면이 바뀌는 어색함 방지
    val startAfterHide: (Int) -> Unit = { day ->
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            onStartDay(day)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = "7일 가이드",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.Black,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "마친 날은 언제든 다시 할 수 있어요.",
                fontSize = 13.sp,
                color = Color.Gray,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))

            GuideContent.days.forEach { guide ->
                val status = when {
                    guide.day <= completedDay -> GuideDayStatus.DONE
                    guide.day == completedDay + 1 -> GuideDayStatus.NEXT
                    else -> GuideDayStatus.LOCKED
                }
                GuideDayRow(
                    guide = guide,
                    status = status,
                    onClick = { startAfterHide(guide.day) }
                )
            }
        }
    }
}

@Composable
private fun GuideDayRow(
    guide: GuideDay,
    status: GuideDayStatus,
    onClick: () -> Unit,
) {
    val (icon: ImageVector, iconTint: Color, actionLabel: String?) = when (status) {
        GuideDayStatus.DONE -> Triple(Icons.Default.Check, SheetDone, "다시 하기")
        GuideDayStatus.NEXT -> Triple(Icons.Default.PlayArrow, SheetAccent, "오늘의 가이드")
        GuideDayStatus.LOCKED -> Triple(Icons.Default.Lock, Color.Gray, null)
    }
    val enabled = status != GuideDayStatus.LOCKED

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = enabled,
                onClickLabel = actionLabel,
                role = Role.Button,
                onClick = onClick
            )
            .alpha(if (enabled) 1f else 0.45f)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = when (status) {
                GuideDayStatus.DONE -> "완료"
                GuideDayStatus.NEXT -> "다음 차례"
                GuideDayStatus.LOCKED -> "아직 열리지 않음"
            },
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Day ${guide.day}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (status == GuideDayStatus.NEXT) SheetAccent else Color.DarkGray
            )
            Text(
                text = "${guide.title} · ${guide.minutes}분",
                fontSize = 15.sp,
                color = Color.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (actionLabel != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = actionLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (status == GuideDayStatus.NEXT) SheetAccent else SheetDone
            )
        }
    }
}
