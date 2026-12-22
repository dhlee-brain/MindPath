package com.dhlee.mindpath.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.dhlee.mindpath.viewmodel.EndAlert

// 1. DataStore 싱글톤 인스턴스 생성 (앱 전체에서 공유할 설정 파일 이름)
val Context.dataStore by preferencesDataStore(name = "app_settings")

class SettingsRepository(private val context: Context) {

    companion object {
        // 2. 저장할 설정들의 Key(이름표)를 각각 독립적으로 생성
        // [레거시] 1.0.x의 종료 소리 음소거 여부. 이제 END_ALERT_KEY로 대체됨
        // 기존 사용자가 처음 1.1.0을 켰을 때 값을 이어받는 용도로만 읽음 (새로 쓰지 않음)
        val IS_BOWL_MUTED_KEY = booleanPreferencesKey("is_bowl_muted")
        val END_ALERT_KEY = stringPreferencesKey("end_alert")            // 종료 알림 방식 (EndAlert.name)
        val TOTAL_TIME_KEY = intPreferencesKey("total_time")             // 타이머 설정 시간
        val IS_ONBOARDING_COMPLETED_KEY = booleanPreferencesKey("onboarding_completed") // 온보딩 최초 완료 여부
        val IS_FREE_MODE_KEY = booleanPreferencesKey("is_free_mode")             // 마지막에 선택한 세션 모드 (시간/자유)
        val GUIDE_COMPLETED_DAY_KEY = intPreferencesKey("guide_completed_day")   // 7일 가이드에서 마친 마지막 날 (0: 시작 전)
    }

    // ==========================================
    // [ 읽기 (Read) - 상태 변화를 실시간 감지하는 Flow ]
    // ==========================================

    // 1. 종료 알림 방식 (소리 / 진동 / 소리+진동 / 없음)
    val endAlertFlow: Flow<EndAlert> = context.dataStore.data
        .map { preferences ->
            // 저장된 이름이 지금 enum에 없으면(이름 변경/삭제 등) 크래시 대신 아래 기본값으로
            preferences[END_ALERT_KEY]?.let { name -> EndAlert.entries.firstOrNull { it.name == name } }
                // 아직 새 설정을 저장한 적 없는 기존 사용자: 예전 음소거 값으로 결정
                ?: if (preferences[IS_BOWL_MUTED_KEY] == true) EndAlert.NONE else EndAlert.SOUND
        }

    // 2. 타이머 설정 시간 (기본값: 60초)
    val totalTimeFlow: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[TOTAL_TIME_KEY] ?: 60
        }

    // 3. 온보딩 완료 여부 (기본값: false - 아직 안 봄)
    val isOnboardingCompletedFlow: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[IS_ONBOARDING_COMPLETED_KEY] ?: false
        }

    // 4. 마지막으로 선택한 세션 모드 (기본값: false - 시간 모드)
    val isFreeModeFlow: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[IS_FREE_MODE_KEY] ?: false
        }


    // 5. 7일 가이드에서 마친 마지막 날 (기본값: 0 - 아직 시작 전, 7이면 모두 완료)
    //    다음에 할 날 = 이 값 + 1 (마치는 즉시 다음 날이 열림)
    val guideCompletedDayFlow: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[GUIDE_COMPLETED_DAY_KEY] ?: 0
        }


    // ==========================================
    // [ 쓰기 (Write) - 상태를 영구 저장하는 함수 ]
    // ==========================================

    // 1. 종료 알림 방식 저장 (설정 화면)
    suspend fun saveEndAlert(alert: EndAlert) {
        context.dataStore.edit { preferences ->
            preferences[END_ALERT_KEY] = alert.name
            preferences.remove(IS_BOWL_MUTED_KEY) // 새 설정으로 옮겨졌으니 레거시 값은 정리
        }
    }

    // 2. 타이머 시간 저장
    suspend fun saveTotalTime(time: Int) {
        context.dataStore.edit { preferences ->
            preferences[TOTAL_TIME_KEY] = time
        }
    }

    // 3. 온보딩 완료 표시 (건너뛰기/시작하기 둘 다 여기로 옴)
    suspend fun completeOnboarding() {
        context.dataStore.edit { preferences ->
            preferences[IS_ONBOARDING_COMPLETED_KEY] = true
        }
    }

    // 4. 온보딩 리셋 (디버그 전용 — 개발 중 온보딩을 다시 보기 위함)
    suspend fun resetOnboarding() {
        context.dataStore.edit { preferences ->
            preferences[IS_ONBOARDING_COMPLETED_KEY] = false
        }
    }

    // 5. 세션 모드 저장 (다음에 앱을 열어도 마지막에 고른 모드로 시작하도록)
    suspend fun saveFreeMode(isFreeMode: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[IS_FREE_MODE_KEY] = isFreeMode
        }
    }

    // 6. 가이드 하루를 마침 (이미 마친 날을 다시 해도 진행도가 뒤로 가지 않게 큰 값만 저장)
    suspend fun completeGuideDay(day: Int) {
        context.dataStore.edit { preferences ->
            val current = preferences[GUIDE_COMPLETED_DAY_KEY] ?: 0
            preferences[GUIDE_COMPLETED_DAY_KEY] = maxOf(current, day)
        }
    }

    // 7. 가이드를 처음부터 다시 (설정 화면)
    suspend fun resetGuide() {
        context.dataStore.edit { preferences ->
            preferences[GUIDE_COMPLETED_DAY_KEY] = 0
        }
    }
}
