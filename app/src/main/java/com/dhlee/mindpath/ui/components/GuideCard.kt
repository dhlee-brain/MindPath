package com.dhlee.mindpath.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dhlee.mindpath.data.GuideContent

private val GuideCardAccent = Color(0xFF6366F1) // Indigo 500 (앱 공통 포인트 색)

/**
 * 명상 탭 상단의 "7일 가이드" 카드.
 * - 진행 중: 카드를 누르면 다음 날 바로 시작, 오른쪽 "전체 보기"로 7일 목록(복습) 열기
 * - 7일 완료: 카드를 누르면 7일 목록이 열려 원하는 날을 다시 할 수 있음
 * 다이얼/프리셋 영역을 덜 밀어내도록 두 줄짜리 얇은 카드로 유지.
 */
@Composable
fun GuideCard(
    completedDay: Int,
    onStart: (day: Int) -> Unit,
    onShowAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allDone = completedDay >= GuideContent.TOTAL_DAYS
    val nextDay = (completedDay + 1).coerceAtMost(GuideContent.TOTAL_DAYS)
    val guide = GuideContent.day(nextDay)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.85f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 카드 본문: 진행 중이면 다음 날 시작, 다 마쳤으면 목록 열기
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(
                    onClickLabel = if (allDone) "7일 가이드 목록 열기" else "Day $nextDay 시작하기"
                ) {
                    if (allDone) onShowAll() else onStart(nextDay)
                }
                .padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (allDone) "7일 가이드 완료" else "7일 가이드 · Day $nextDay",
                        color = GuideCardAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    GuideProgressDots(completedDay = completedDay)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (allDone) "지난 가이드 다시 보기" else "${guide.title} · ${guide.minutes}분",
                    color = Color.Black,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = GuideCardAccent
            )
        }

        // 진행 중일 때만 따로 누르는 "전체 보기" (다 마친 뒤엔 카드 전체가 목록 열기)
        if (!allDone) {
            TextButton(
                onClick = onShowAll,
                modifier = Modifier.padding(end = 4.dp)
            ) {
                Text("전체 보기", color = GuideCardAccent, fontSize = 13.sp)
            }
        }
    }
}

/** 진행도: 마친 날은 진하게, 남은 날은 연하게 */
@Composable
private fun GuideProgressDots(completedDay: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(GuideContent.TOTAL_DAYS) { i ->
            Spacer(
                modifier = Modifier
                    .size(width = 8.dp, height = 4.dp) // "전체 보기" 버튼과 한 줄에 들어가도록 좁게
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (i < completedDay) GuideCardAccent
                        else GuideCardAccent.copy(alpha = 0.18f)
                    )
            )
        }
    }
}
