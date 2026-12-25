package com.dhlee.mindpath.wear

import android.content.Context
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MindPathWearApp() }
    }
}

private enum class Mode { TIMED, FREE }

/** 고를 수 있는 시간 (분) */
private val MINUTE_STEPS = listOf(1, 3, 5, 10, 15, 20, 30)

/** 진행 중인 세션 한 건 */
private class SessionRun(val startTime: Long, val isFreeMode: Boolean, totalMinutes: Int) {
    val endAt: Long = startTime + totalMinutes * 60_000L
    val touches = mutableStateListOf<Long>()
    var finished = false
        private set

    fun finish(completed: Boolean): FinishedSession {
        finished = true
        // 시간 모드를 끝까지 채웠으면 정한 종료 시각, 그 외엔 지금
        val end = if (!isFreeMode && completed) endAt else System.currentTimeMillis()
        return FinishedSession(startTime, end, isFreeMode, completed, touches.toList())
    }
}

@Composable
private fun MindPathWearApp() {
    val context = LocalContext.current
    var mode by rememberSaveable { mutableStateOf(Mode.TIMED) }
    var minuteIndex by rememberSaveable { mutableIntStateOf(MINUTE_STEPS.indexOf(10)) }
    var run by remember { mutableStateOf<SessionRun?>(null) }
    var lastSent by remember { mutableStateOf<FinishedSession?>(null) }

    MaterialTheme {
        AppScaffold {
            val current = run
            val sent = lastSent
            when {
                current != null -> SessionScreen(
                    run = current,
                    onFinish = { completed ->
                        val session = current.finish(completed)
                        SessionSender.send(context, session)
                        run = null
                        lastSent = session
                    }
                )

                sent != null -> SentScreen(session = sent, onDone = { lastSent = null })

                else -> SetupScreen(
                    mode = mode,
                    minutes = MINUTE_STEPS[minuteIndex],
                    onModeChange = { mode = it },
                    onMinus = { minuteIndex = (minuteIndex - 1).coerceAtLeast(0) },
                    onPlus = { minuteIndex = (minuteIndex + 1).coerceAtMost(MINUTE_STEPS.lastIndex) },
                    onStart = {
                        run = SessionRun(
                            startTime = System.currentTimeMillis(),
                            isFreeMode = mode == Mode.FREE,
                            totalMinutes = MINUTE_STEPS[minuteIndex]
                        )
                    }
                )
            }
        }
    }
}

/** 1. 모드와 시간 고르기 */
@Composable
private fun SetupScreen(
    mode: Mode,
    minutes: Int,
    onModeChange: (Mode) -> Unit,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onStart: () -> Unit,
) {
    val listState = rememberScalingLazyListState()
    ScreenScaffold(scrollState = listState) { contentPadding ->
        ScalingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            modifier = Modifier.fillMaxSize()
        ) {
            item { ListHeader { Text("마음의 길") } }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ModeButton("시간", mode == Mode.TIMED, Modifier.weight(1f)) { onModeChange(Mode.TIMED) }
                    ModeButton("자유", mode == Mode.FREE, Modifier.weight(1f)) { onModeChange(Mode.FREE) }
                }
            }
            if (mode == Mode.TIMED) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalButton(onClick = onMinus, modifier = Modifier.width(52.dp)) { Text("−") }
                        Text(
                            text = "${minutes}분",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(onClick = onPlus, modifier = Modifier.width(52.dp)) { Text("+") }
                    }
                }
            }
            item {
                Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) {
                    Text("시작", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun ModeButton(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val content: @Composable () -> Unit = {
        Text(label, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
    if (selected) {
        Button(onClick = onClick, modifier = modifier) { content() }
    } else {
        FilledTonalButton(onClick = onClick, modifier = modifier) { content() }
    }
}

/** 2. 명상 중: 화면 아무 데나 톡 = 알아차림 +1 */
@Composable
private fun SessionScreen(run: SessionRun, onFinish: (completed: Boolean) -> Unit) {
    val context = LocalContext.current
    // 제스처(나중에 넣을 더블 핀치 포함)는 화면이 켜져 있어야 들어오므로 명상 중엔 화면을 켜 둠
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var confirmEnd by remember { mutableStateOf(false) }

    // 타이머: 폰 앱과 같이 '끝나는 시각 - 지금'으로 계산 (잠깐 멈췄다 와도 어긋나지 않음)
    LaunchedEffect(run) {
        while (true) {
            now = System.currentTimeMillis()
            if (!run.isFreeMode && now >= run.endAt) {
                vibrateEnd(context)
                onFinish(true)
                break
            }
            delay(200)
        }
    }

    // 종료 버튼을 한 번 누르면 3초 동안만 "한 번 더" 상태 (실수로 끝나지 않게)
    LaunchedEffect(confirmEnd) {
        if (confirmEnd) {
            delay(3000)
            confirmEnd = false
        }
    }

    // 앱이 갑자기 닫혀도(스와이프로 나가기 등) 기록을 잃지 않게 중도 종료로 보냄
    DisposableEffect(run) {
        onDispose {
            if (!run.finished) SessionSender.send(context, run.finish(completed = false))
        }
    }

    // 모든 알아차림 입력은 여기 한 곳으로 모음.
    // TODO: Wear Compose 1.7로 올리면 아래 Box에 Modifier.oneHandedGesture(...)를 달고
    //       onGesture = onNoticed 로 연결 (픽셀 워치 3 이후: 더블 핀치)
    val onNoticed: () -> Unit = {
        run.touches.add(System.currentTimeMillis())
        vibrateClick(context)
    }

    val seconds = if (run.isFreeMode) {
        ((now - run.startTime) / 1000).coerceAtLeast(0)
    } else {
        ((run.endAt - now + 999) / 1000).coerceAtLeast(0)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = "알아차림 기록",
                onClick = onNoticed
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "%d:%02d".format(seconds / 60, seconds % 60),
                style = MaterialTheme.typography.displayMedium
            )
            Text(
                text = "돌아온 ${run.touches.size}번",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "알아차리면 화면을 톡",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        FilledTonalButton(
            onClick = { if (confirmEnd) onFinish(run.isFreeMode) else confirmEnd = true },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
        ) {
            Text(if (confirmEnd) "한 번 더 누르면 종료" else "종료")
        }
    }
}

/** 3. 끝난 뒤: 폰으로 보냈다고 알려 줌 */
@Composable
private fun SentScreen(session: FinishedSession, onDone: () -> Unit) {
    ScreenScaffold {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("명상을 마쳤어요", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "돌아온 ${session.touches.size}번",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "폰 앱 기록에 저장돼요.\n소감은 폰에서 남길 수 있어요.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = onDone) { Text("확인") }
        }
    }
}

private fun vibrateClick(context: Context) {
    context.getSystemService(Vibrator::class.java)
        ?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
}

private fun vibrateEnd(context: Context) {
    context.getSystemService(Vibrator::class.java)
        ?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 300, 200, 300), -1))
}
