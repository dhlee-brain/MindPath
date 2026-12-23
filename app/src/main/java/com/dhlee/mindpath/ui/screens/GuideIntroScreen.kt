package com.dhlee.mindpath.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.dhlee.mindpath.data.GuideContent
import com.dhlee.mindpath.data.GuideExample
import com.dhlee.mindpath.data.GuidePage
import com.dhlee.mindpath.ui.theme.NanumHandwriting
import kotlinx.coroutines.launch

// 마지막 장("눈을 감고…")에서 자동으로 세션으로 넘어가기까지 기다리는 시간
private const val LAST_PAGE_AUTO_MS = 4000

private val GuideTopColor = Color(0xFF0A6E99)
private val GuideBottomColor = Color(0xFF053A5C)
private val GuideAccent = Color(0xFF9EE8F7)   // 강조 단어 / "이때 터치해요" 예시
private val GuideWarm = Color(0xFFFFD7A8)     // "터치하지 않아요" 예시

/**
 * 7일 가이드의 하루치 안내 화면.
 * 직접 넘기는 방식: 오른쪽 탭/왼쪽으로 밀기 = 다음, 왼쪽 탭/오른쪽으로 밀기 = 이전.
 * 마지막 장에서만 LAST_PAGE_AUTO_MS 뒤 자동으로 onFinish (눈 감기는 전환 -> 세션).
 */
@Composable
fun GuideIntroScreen(
    day: Int,
    onFinish: () -> Unit,
    onClose: () -> Unit,
) {
    val guide = remember(day) { GuideContent.day(day) }
    val pages = guide.pages
    val lastIndex = pages.lastIndex
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    // 마지막 장 자동 시작까지의 진행도 (0 -> 1). 진행 막대 마지막 칸에 그대로 보여줌
    val countdown = remember { Animatable(0f) }

    // 탭과 자동 시작이 겹쳐 onFinish가 두 번 불리는 것(세션 화면이 두 번 쌓임)을 막음
    var finished by remember { mutableStateOf(false) }
    val finishOnce: () -> Unit = {
        if (!finished) {
            finished = true
            onFinish()
        }
    }

    BackHandler { onClose() }

    // 장이 완전히 멈춘 뒤에만 판단 -> 마지막 장에서 이전 장으로 밀면 key가 바뀌며 카운트가 자동 취소됨
    LaunchedEffect(pagerState.settledPage) {
        countdown.snapTo(0f)
        if (pagerState.settledPage == lastIndex) {
            countdown.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = LAST_PAGE_AUTO_MS, easing = LinearEasing)
            )
            finishOnce()
        }
    }

    val currentPage = pagerState.currentPage

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(GuideTopColor, GuideBottomColor)))
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { index ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    // 화면 왼쪽 35% 탭 = 이전 장, 나머지 = 다음 장 (마지막 장에서 다음 = 바로 시작)
                    // 밀기(드래그)는 Pager가 처리하고, 탭은 여기서 처리 -> 둘이 충돌하지 않음
                    .pointerInput(index) {
                        detectTapGestures { offset ->
                            val target = if (offset.x < size.width * 0.35f) index - 1 else index + 1
                            when {
                                target > lastIndex -> finishOnce()
                                target >= 0 -> scope.launch { pagerState.animateScrollToPage(target) }
                            }
                        }
                    }
                    .safeDrawingPadding()
                    .padding(top = 88.dp, bottom = 110.dp)
            ) {
                // 글꼴을 크게 키운 기기에서도 잘리지 않도록 넘치면 세로 스크롤
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = maxHeight)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 28.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    GuidePageContent(page = pages[index])
                }
            }
        }

        // 상단: 진행 막대 + 닫기 / 오늘 표시 / 건너뛰기
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(top = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                pages.indices.forEach { i ->
                    val fill = when {
                        i < currentPage -> 1f
                        i == currentPage -> if (i == lastIndex) countdown.value else 1f
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.28f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fill)
                                .background(Color.White)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "닫기", tint = Color.White)
                }
                Text(
                    text = "7일 가이드 · Day ${guide.day}",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = finishOnce) {
                    Text("건너뛰기", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                }
            }
        }

        // 하단 안내 (장 설명 한 줄 + 조작 방법)
        val controlHint = if (currentPage == lastIndex) "잠시 후 눈이 감기며 시작해요" else "오른쪽을 탭하거나 밀어서 넘겨요"
        Text(
            text = listOfNotNull(pages[currentPage].sub, controlHint).joinToString("\n"),
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 13.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 36.dp)
        )
    }
}

@Composable
private fun GuidePageContent(page: GuidePage) {
    Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Text(
            text = page.eyebrow,
            color = GuideAccent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.06.em
        )

        Text(
            text = buildAnnotatedString {
                append(page.lead)
                withStyle(SpanStyle(color = GuideAccent)) { append(page.emphasis) }
                append(page.tail)
            },
            color = Color.White,
            fontFamily = NanumHandwriting,
            fontSize = if (page.large) 36.sp else 26.sp,
            lineHeight = if (page.large) 50.sp else 38.sp,
            // 한국어를 어절 단위로 줄바꿈 (단어 중간에서 끊기지 않게)
            style = TextStyle(lineBreak = LineBreak.Heading)
        )

        page.example?.let { GuideExampleCard(it) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuideExampleCard(example: GuideExample) {
    val tone = if (example.isGood) GuideAccent else GuideWarm
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, tone.copy(alpha = 0.5f), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(example.label, color = tone, fontSize = 13.sp, fontWeight = FontWeight.Bold)

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            example.chain.forEachIndexed { i, thought ->
                if (i > 0) {
                    Text(
                        text = "→",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 13.sp,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
                Text(
                    text = thought,
                    color = Color.White,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        Text(
            text = example.result,
            color = Color.White.copy(alpha = 0.88f),
            fontSize = 14.sp,
            lineHeight = 21.sp,
            style = TextStyle(lineBreak = LineBreak.Paragraph)
        )
    }
}
