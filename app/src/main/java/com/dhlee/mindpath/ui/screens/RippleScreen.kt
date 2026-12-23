package com.dhlee.mindpath.ui.screens

import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.mutableFloatStateOf
import com.dhlee.mindpath.R
import com.dhlee.mindpath.data.GuideContent
import com.dhlee.mindpath.ui.theme.NanumHandwriting
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.media.MediaPlayer
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dhlee.mindpath.ui.components.FinishMeditationDialog
import com.dhlee.mindpath.ui.components.vibrateEndAlert
import com.dhlee.mindpath.ui.components.FeelingInputDialog
import com.dhlee.mindpath.ui.components.MeditationTimerBar
import com.dhlee.mindpath.viewmodel.MeditationViewModel
import com.dhlee.mindpath.viewmodel.SessionMode
import com.dhlee.mindpath.viewmodel.SettingsViewModel
import com.dhlee.mindpath.viewmodel.TimerViewModel
import kotlinx.coroutines.launch
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dhlee.mindpath.ui.components.IMG_SHADER_SRC

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun RippleScreen(
    timerViewModel: TimerViewModel,
    meditationViewModel: MeditationViewModel = viewModel(factory = MeditationViewModel.Factory),
    settingsViewModel: SettingsViewModel = viewModel(),
    onNavigateBack: () -> Unit
) {
    val timeLeft by timerViewModel.timeLeft.collectAsState()
    // StateFlow의 변화를 지속적으로 관찰함
    val totalTime by timerViewModel.totalTime.collectAsState()
    val selectedMode by timerViewModel.sessionMode.collectAsState()

    // 7일 가이드 세션이면 그날 정보 (일반 세션이면 null)
    val guideDay by timerViewModel.guideDay.collectAsState()
    val guide = guideDay?.let { GuideContent.day(it) }
    // 가이드는 항상 정해진 시간만큼 진행 (마지막에 고른 모드가 자유 모드여도)
    val sessionMode = if (guide != null) SessionMode.TIMED else selectedMode
    // Day 1처럼 터치를 기록하지 않는 날
    val touchEnabled = guide?.touchEnabled ?: true
    val reflectionPrompt = guide?.reflectionPrompt ?: GuideContent.DEFAULT_REFLECTION_PROMPT

    val touchCount by meditationViewModel.currentTouchCount.collectAsState()

    var showExitDialog by remember { mutableStateOf(false) }
    // 마치기 창에 쓰던 소감 (창을 닫았다 다시 열거나, 쓰는 도중 타이머가 끝나도 내용 유지)
    var feelingDraft by remember { mutableStateOf("") }
    var showFeelingDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val bowlPlayer = remember {
        MediaPlayer.create(context, R.raw.singing_bowl)
    }

    // 1) 명상 중 화면 꺼짐 방지
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // 2) 종료 소리(싱잉볼) 리소스 해제 + 가이드 세션이었다면 원래 고른 시간으로 되돌림
    DisposableEffect(Unit) {
        onDispose {
            bowlPlayer?.release()
            timerViewModel.clearGuide()
        }
    }

    // 3) 앱이 백그라운드로 가면(전화, 다른 앱 전환 등) 싱잉볼 소리가 나지 않도록 함
    var isAppInForeground by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> isAppInForeground = true
                Lifecycle.Event.ON_STOP -> {
                    isAppInForeground = false
                    // 백그라운드로 가는 순간 이미 재생 중이던 소리도 즉시 멈춤
                    bowlPlayer?.let { player -> if (player.isPlaying) player.pause() }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 1. 타이머 시작
    // 자유 모드는 시간 제한이 없으므로 카운트다운 자체를 시작하지 않음
    // (안 그러면 마지막에 설정했던 totalTime이 지나는 순간 몰래 자동 종료되어 버림)
    LaunchedEffect(Unit) {
        meditationViewModel.startMeditation()
        if (sessionMode == SessionMode.TIMED) {
            timerViewModel.startTimer()
        }
    }

    // 2-1. 백 버튼 또는 스와이프 제스쳐를 통한 종료
    BackHandler {
        showExitDialog = true
    }

    // 시간 모드 중도 종료 / 자유 모드 종료 모두 "마치기 + 소감" 창 하나로 처리
    if (showExitDialog) {
        FinishMeditationDialog(
            feeling = feelingDraft,
            onFeelingChange = { feelingDraft = it },
            prompt = reflectionPrompt,
            onFinish = {
                showExitDialog = false
                val feeling = feelingDraft.takeIf { it.isNotBlank() } // 비워두고 마치면 소감 없음으로 저장
                if (sessionMode == SessionMode.TIMED) {
                    timerViewModel.stopTimer() // 타이머 중지
                    // 정한 시간을 다 채우지 않았으므로 isCompleted = false (중도 종료)
                    meditationViewModel.finishMeditation(
                        feeling, false, totalTime - timeLeft, guideDay = guideDay
                    )
                } else {
                    // 자유 모드는 원래 끝나는 시간이 없으니 직접 마치는 것이 정상 완료
                    // completedDurationSeconds를 null로 넘기면 '지금 이 순간'을 종료 시각으로 써서
                    // 시작부터 실제로 흐른 시간이 그대로 기록됨
                    meditationViewModel.finishMeditation(feeling, true, null, isFreeMode = true)
                }
                onNavigateBack()// 메인으로 돌아가기
            },
            onContinue = {
                showExitDialog = false // 창만 닫고 명상 계속 (쓰던 소감은 feelingDraft에 남아 있음)
            }
        )
    }

    // 2-2. 타이머가 시간이 다 되어 종료되었을 때의 종료
    LaunchedEffect(Unit) {
        timerViewModel.timerFinishEvent.collect {
            // 마치기 창을 띄워둔 채 시간이 다 된 경우: 그 창은 닫고 정상 완료 소감 창으로 넘어감
            showExitDialog = false
            showFeelingDialog = true

            // 7일 가이드: 정한 시간을 끝까지 채웠을 때만 그날을 마친 것으로 기록 (바로 다음 날이 열림)
            guideDay?.let { settingsViewModel.completeGuideDay(it) }

            // 설정 화면의 종료 알림 방식 (끝나는 순간의 저장값을 직접 읽음)
            val endAlert = settingsViewModel.currentEndAlert()
            // 앱이 백그라운드 상태(예: 통화 중)라면 소리를 내지 않음
            if (endAlert.hasSound && isAppInForeground) {
                bowlPlayer?.start()
            }
            // 진동은 통화를 방해하지 않으므로 백그라운드여도 울림 (시스템이 막는 경우는 무시됨)
            if (endAlert.hasVibration) {
                vibrateEndAlert(context)
            }
        }
    }

    if (showFeelingDialog) {
        FeelingInputDialog(
            onConfirm = { inputFeeling ->
                showFeelingDialog = false
                meditationViewModel.finishMeditation(inputFeeling, true, totalTime, guideDay = guideDay) // 입력한 소감으로 DB 저장
                onNavigateBack() // 메인으로 돌아가기
            },
            onDismiss = {
                // 소감을 안 적고 닫은 경우: 완료 처리는 하되 feelingRecord는 비워둠
                showFeelingDialog = false
                meditationViewModel.finishMeditation(null, true, totalTime, guideDay = guideDay)
                onNavigateBack()
            },
            enabled = true,
            initialFeeling = feelingDraft, // 마치기 창에 쓰던 내용 이어받기
            prompt = reflectionPrompt,
        )
    }

    // 3. 타이머 바 진행률 (1.0 = 100%)
    // Compose 애니메이션(animateTo)은 화면이 그려질 때만 흘러서, 앱이 백그라운드에 있는 동안 멈춤
    // -> 돌아오면 바가 그만큼 뒤처져 숫자와 어긋났음
    // 그래서 매 프레임 "끝나는 시각 - 지금"으로 직접 계산: 숫자 타이머와 같은 시계를 보므로
    //    백그라운드에 다녀와도 돌아오는 순간 바로 맞는 위치로 이어짐
    // 자유 모드는 깎아낼 '전체 시간'이 없으므로 timerEndAtMillis가 null -> 100%로 그대로 둠
    val timerEndAtMillis by timerViewModel.timerEndAtMillis.collectAsState()
    var barProgress by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(timerEndAtMillis) {
        val endAt = timerEndAtMillis ?: return@LaunchedEffect
        val totalMillis = totalTime * 1000L
        while (true) {
            withFrameMillis { } // 다음 프레임까지 대기 (백그라운드에선 여기서 멈췄다가 돌아오면 재개)
            val remaining = (endAt - System.currentTimeMillis()).coerceAtLeast(0L)
            barProgress = remaining.toFloat() / totalMillis
            if (remaining == 0L) break
        }
    }

    val gradientColors = listOf(
        Color(0xFF00B4DB), // 상단
        Color(0xFF005C97)  // 하단
    )
    val shader = remember { RuntimeShader(IMG_SHADER_SRC) }
    val coroutineScope = rememberCoroutineScope()

    // 진동을 위한 hapticFeedback 객체 가져오기
    val haptic = LocalHapticFeedback.current

    val touchTime = remember { Animatable(-1f) }
    var touchOffset by remember { mutableStateOf(Offset.Unspecified) }


    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(touchEnabled) {
                detectTapGestures(
                    onTap = { offset ->
                        // 터치를 기록하지 않는 날(Day 1)은 물결/진동/기록 모두 없음
                        if (!touchEnabled) return@detectTapGestures
                        // 1. 진동 발생 (짧고 가벼운 터치감)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        // 2. 터치 기록 추가
                        meditationViewModel.addTouchRecord()
                        // 3. 파동 애니메이션 로직
                        touchOffset = offset
                        coroutineScope.launch {
                            touchTime.snapTo(0f)
                            touchTime.animateTo(
                                targetValue = 2f,
                                animationSpec = tween(durationMillis = 2000, easing = LinearEasing)
                            )
                        }
                    }
                )
            }
    ) {
        // 2. 셰이더가 적용되는 배경 레이어
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    shader.setFloatUniform("size", size.width, size.height)
                    // 애니메이션 되는 시간 값을 전달 (안 누른 상태면 -1.0 전달됨)
                    shader.setFloatUniform("touchTime", touchTime.value)

                    val touchX = if (touchOffset.isSpecified) touchOffset.x else size.width / 2f
                    val touchY = if (touchOffset.isSpecified) touchOffset.y else size.height / 2f
                    shader.setFloatUniform("touchPoint", touchX, touchY)

                    renderEffect = RenderEffect
                        .createRuntimeShaderEffect(shader, "composable")
                        .asComposeRenderEffect()
                }
                .background(Brush.verticalGradient(gradientColors))
        )

        // 🌟 [추가된 레이어] 알아차림 횟수 텍스트 (중앙에서 약간 상단)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-60).dp), // 중앙 기준에서 위로 60dp 끌어올림
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (touchEnabled) {
                Text(
                    text = "알아차림 횟수",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 20.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$touchCount", // 뷰모델에서 가져온 실시간 횟수
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 66.sp, // 숫자는 크고 얇게 표현해 명상적인 분위기 연출
                    fontWeight = FontWeight.Light
                )
            } else {
                // 터치 없는 날: 숫자 대신 호흡 안내
                Text(
                    text = "숨을 느껴 보세요",
                    color = Color.White.copy(alpha = 0.9f),
                    fontFamily = NanumHandwriting,
                    fontSize = 34.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "오늘은 터치가 기록되지 않아요",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 14.sp
                )
            }
        }

        // 3. 셰이더 영향을 받지 않는 깨끗한 텍스트 UI
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = when {
                    guide != null -> "7일 가이드 · Day ${guide.day}"
                    sessionMode == SessionMode.TIMED -> "시간 모드"
                    else -> "자유 모드"
                },
                color = Color(0xFFE0F7FA),
                fontSize = 14.sp,
                lineHeight = 14.sp
            )

            // 뒤로가기(버튼/스와이프 공통 용어) 안내를 맨 아래에 배치
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "뒤로가기로 마칠 수 있어요",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth(0.8f) // 1. 여기서 타이머 바와 텍스트가 공유할 '80% 너비'를 확정 짓습니다.
                    .padding(vertical = 5.dp)
            ) {
                // 2. 시간 텍스트 (우측 정렬) - 자유 모드에선 시간 대신 무한대 기호
                Text(
                    text = if (sessionMode == SessionMode.TIMED) {
                        String.format("%02d:%02d", timeLeft / 60, timeLeft % 60)
                    } else {
                        "∞" // ∞
                    },
                    fontSize = 18.sp, // 직접 크기 지정
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium, // 굵기 지정
                    color = Color.White, // 💡 주의: 현재 배경이 어두운 블루 계열이라 안 보일 수 있습니다.
                    modifier = Modifier.align(Alignment.End) // 이 속성으로 우측 끝에 붙입니다.
                )

                Spacer(modifier = Modifier.height(4.dp)) // 텍스트와 선 사이의 미세한 간격

                // 3. 타이머 바 (부모의 80% 너비를 100% 꽉 채움)
                // 자유 모드에선 barProgress가 깎이지 않고 1f(=100%)로 고정된 채 유지됨
                MeditationTimerBar(
                    progress = barProgress,
                    modifier = Modifier.fillMaxWidth() // 내부에 있던 0.8f 제약은 빼고 꽉 채우기만 합니다.
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text( // 나중에 노트에 적힌 문구로 바꾸기.
                text = guide?.sessionHint ?: "생각에 빠졌음을 알아차렸을 때\n화면을 터치하여 돌아와 보세요",
                color = Color(0xFFE0F7FA),
                fontSize = 17.sp,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center
            )
        }
    }
}