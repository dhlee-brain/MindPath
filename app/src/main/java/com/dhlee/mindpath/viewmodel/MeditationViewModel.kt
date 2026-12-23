package com.dhlee.mindpath.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.dhlee.mindpath.MyApplication
import com.dhlee.mindpath.data.MeditationRepository
import com.dhlee.mindpath.data.MeditationSessionEntity
import com.dhlee.mindpath.data.TouchRecordEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.collections.emptyMap

class MeditationViewModel(private val repository: MeditationRepository) : ViewModel() {
    private var startTime: Long = 0
    private val currentTouchRecords = mutableListOf<Long>()

    private val _currentTouchCount = MutableStateFlow(0)
    val currentTouchCount: StateFlow<Int> = _currentTouchCount.asStateFlow()

    // 💡 Room Flow를 그대로 StateFlow로 변환. 저장/삭제 시 자동 갱신됨
    val allSessions: StateFlow<List<MeditationSessionEntity>> =
        repository.getAllSessions()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 총 명상 시간 (ms) */
    val totalMeditationMillis: StateFlow<Long> = allSessions
        .map { sessions -> sessions.sumOf { (it.endTime - it.startTime).coerceAtLeast(0L) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    /** 명상한 날짜 집합 — 달력 점 표시용 */
    val meditatedDates: StateFlow<Set<LocalDate>> = allSessions
        .map { sessions -> sessions.map { it.startTime.toLocalDate() }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** 총 명상 일수 */
    val totalMeditationDays: StateFlow<Int> = meditatedDates
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)


    // MeditationViewModel
    val touchRecordsBySession: StateFlow<Map<Long, List<TouchRecordEntity>>> =
        allSessions
            .flatMapLatest { sessions ->
                if (sessions.isEmpty()) flowOf(emptyMap())
                else repository.getTouchRecordsForSessions(sessions.map { it.id })
                    .map { records -> records.groupBy { it.sessionId } }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())
    fun startMeditation() {
        startTime = System.currentTimeMillis()
        currentTouchRecords.clear()
        _currentTouchCount.value = 0
    }

    fun addTouchRecord() {
        currentTouchRecords.add(System.currentTimeMillis())
        _currentTouchCount.value = currentTouchRecords.size
    }

    fun finishMeditation(
        feelingRecord: String?,
        isCompleted: Boolean,
        completedDurationSeconds: Int? = null,
        isFreeMode: Boolean = false,
        guideDay: Int? = null
    ) {
        val endTime = if (completedDurationSeconds != null) {
            startTime + (completedDurationSeconds * 1000L)
        } else {
            System.currentTimeMillis()
        }
        viewModelScope.launch {
            val session = MeditationSessionEntity(
                startTime = startTime,
                endTime = endTime,
                feelingRecord = feelingRecord,
                isCompleted = isCompleted,
                isFreeMode = isFreeMode,
                guideDay = guideDay
            )
            val sessionId = repository.insertMeditationSession(session)
            val records = currentTouchRecords.map { time ->
                TouchRecordEntity(sessionId = sessionId, touchedTime = time)
            }
            repository.insertTouchRecords(records)
            // 💡 updateAllSessions() 호출 삭제 — Room Flow가 알아서 갱신
        }
    }

    /** 삭제한 세션을 되돌리기 위해 들고 있는 스냅샷 (한 건만 보관) */
    private var lastDeletedSession: DeletedSessionSnapshot? = null

    fun deleteSession(session: MeditationSessionEntity) {
        lastDeletedSession = DeletedSessionSnapshot(
            session = session,
            touchRecords = touchRecordsBySession.value[session.id].orEmpty()
        )
        viewModelScope.launch {
            repository.deleteSession(session.id)
        }
    }

    /** 토스트의 '되돌리기' — 직전에 삭제한 세션을 원래 id 그대로 복구 */
    fun undoDeleteSession() {
        val snapshot = lastDeletedSession ?: return
        lastDeletedSession = null
        viewModelScope.launch {
            repository.restoreSession(snapshot.session, snapshot.touchRecords)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val application = checkNotNull(extras[APPLICATION_KEY])
                val repository = (application as MyApplication).repository
                return MeditationViewModel(repository) as T
            }
        }
    }
}

private data class DeletedSessionSnapshot(
    val session: MeditationSessionEntity,
    val touchRecords: List<TouchRecordEntity>
)

fun Long.toLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()