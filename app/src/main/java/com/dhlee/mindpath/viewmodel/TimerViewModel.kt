package com.dhlee.mindpath.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dhlee.mindpath.MyApplication
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

// 🌟 1. ViewModel() 대신 AndroidViewModel(application)을 상속받아 Context를 안전하게 확보
class TimerViewModel(application: Application) : AndroidViewModel(application) {

    // 🌟 2. MyApplication(중앙 본부)에서 미리 만들어둔 settingsRepository를 가져옴
    private val settingsRepository = (application as MyApplication).settingsRepository

    // capacity를 CONFLATED로 주어, 받는 쪽(collect)이 당장 없어도 send()가 멈추지 않도록 함
    private val _timerFinishEvent = Channel<Unit>(capacity = Channel.CONFLATED)
    val timerFinishEvent = _timerFinishEvent.receiveAsFlow()

    private val _isTimerRunning = MutableStateFlow(false)
    val isTimerRunning: StateFlow<Boolean> = _isTimerRunning.asStateFlow()

    private val _totalTime = MutableStateFlow(60)
    val totalTime: StateFlow<Int> = _totalTime.asStateFlow()

    private val _timeLeft = MutableStateFlow(60)
    val timeLeft: StateFlow<Int> = _timeLeft.asStateFlow()

    // 타이머가 끝나는 시각 (System.currentTimeMillis 기준, 타이머가 안 돌면 null)
    // 진행 바가 이 값으로 남은 비율을 계산 -> 백그라운드에 다녀와도 숫자와 바가 같은 시계를 봄
    private val _timerEndAtMillis = MutableStateFlow<Long?>(null)
    val timerEndAtMillis: StateFlow<Long?> = _timerEndAtMillis.asStateFlow()

    // 세션 모드 (시간 모드 / 자유 모드)
    private val _sessionMode = MutableStateFlow(SessionMode.TIMED)
    val sessionMode: StateFlow<SessionMode> = _sessionMode.asStateFlow()

    // 7일 가이드로 진행 중인 날 (null이면 일반 세션)
    private val _guideDay = MutableStateFlow<Int?>(null)
    val guideDay: StateFlow<Int?> = _guideDay.asStateFlow()

    // 사용자가 마지막으로 고른 시간. 가이드가 끝나면 이 값으로 되돌림
    private var savedTotalTime = 60

    private var timerJob: Job? = null

    init {
        // 🌟 3. 뷰모델이 생성될 때(앱 켤 때) DataStore에서 마지막으로 설정한 시간을 불러옴
        viewModelScope.launch {
            settingsRepository.totalTimeFlow.collect { savedTime ->
                savedTotalTime = savedTime
                // 타이머가 작동 중이 아니고 가이드 진행 중도 아닐 때만 값을 갱신 (명상 중에 값이 바뀌는 오류 방지)
                if (!_isTimerRunning.value && _guideDay.value == null) {
                    _totalTime.value = savedTime
                    _timeLeft.value = savedTime
                }
            }
        }

        // 🌟 마지막으로 선택했던 세션 모드도 함께 불러옴
        viewModelScope.launch {
            settingsRepository.isFreeModeFlow.collect { isFree ->
                _sessionMode.value = if (isFree) SessionMode.FREE else SessionMode.TIMED
            }
        }
    }

    fun setSessionMode(mode: SessionMode) {
        _sessionMode.value = mode
        viewModelScope.launch {
            settingsRepository.saveFreeMode(mode == SessionMode.FREE)
        }
    }

    fun startTimer() {
        _isTimerRunning.value = true
        val startTime = System.currentTimeMillis()
        val totalTicks = _totalTime.value
        _timerEndAtMillis.value = startTime + totalTicks * 1000L

        // 타이머 시작 시 남은 시간을 전체 시간으로 초기화
        _timeLeft.value = _totalTime.value

        timerJob = viewModelScope.launch {
            for (tick in totalTicks downTo 1) {
                val targetTime = startTime + (totalTicks - tick + 1) * 1000L
                val currentTime = System.currentTimeMillis()
                val delayTime = targetTime - currentTime

                if (delayTime > 0) {
                    delay(delayTime)
                }
                _timeLeft.value = tick - 1
            }
            _isTimerRunning.value = false
            _timerEndAtMillis.value = null // 다음 세션에 지난 종료 시각이 남지 않도록
            _timerFinishEvent.send(Unit)
        }
    }

    fun stopTimer() {
        timerJob?.cancel()
        _timerEndAtMillis.value = null
        _isTimerRunning.value = false
    }

    /**
     * 가이드 세션 준비: 그날 정해진 시간으로 타이머를 맞춤.
     * DataStore에는 저장하지 않음 -> 사용자가 고른 시간/모드는 그대로 남음
     */
    fun prepareGuide(day: Int, minutes: Int) {
        _guideDay.value = day
        _totalTime.value = minutes * 60
        _timeLeft.value = minutes * 60
    }

    /** 가이드 세션이 끝나거나 취소되면 원래 사용자가 고른 시간으로 되돌림 */
    fun clearGuide() {
        if (_guideDay.value == null) return
        _guideDay.value = null
        if (!_isTimerRunning.value) {
            _totalTime.value = savedTotalTime
            _timeLeft.value = savedTotalTime
        }
    }

    fun setTime(seconds: Int) {
        _totalTime.value = seconds
        _timeLeft.value = seconds

        // 🌟 4. 유저가 화면에서 시간을 조절할 때마다 DataStore에 영구 저장
        viewModelScope.launch {
            settingsRepository.saveTotalTime(seconds)
        }
    }
}
