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
 * 명상 탭 상단의 "7일 가이드 · Day N" 카드.
 * 다이얼/프리셋 영역을 밀어내지 않도록 두 줄짜리 얇은 카드로 만듦.
 * 7일을 모두 마치면 보이지 않음 (설정 > 7일 가이드에서 처음부터 다시 할 수 있음).
 */
@Composable
fun GuideCard(
    completedDay: Int,
    onStart: (day: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (completedDay >= GuideContent.TOTAL_DAYS) return

    val nextDay = completedDay + 1
    val guide = GuideContent.day(nextDay)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.85f))
            .clickable(onClickLabel = "Day $nextDay 시작하기") { onStart(nextDay) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "7일 가이드 · Day $nextDay",
                    color = GuideCardAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(8.dp))
                // 진행도: 마친 날은 진하게, 남은 날은 연하게
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(GuideContent.TOTAL_DAYS) { i ->
                        Spacer(
                            modifier = Modifier
                                .size(width = 12.dp, height = 4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (i < completedDay) GuideCardAccent
                                    else GuideCardAccent.copy(alpha = 0.18f)
                                )
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${guide.title} · ${guide.minutes}분",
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
}
