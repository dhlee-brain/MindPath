package com.dhlee.mindpath.data

import kotlinx.coroutines.flow.Flow

class MeditationRepository(private val meditationDao: MeditationDao) {
    suspend fun insertMeditationSession(session: MeditationSessionEntity): Long {
        return meditationDao.insertMeditationSession(session)
    }

    suspend fun insertTouchRecords(records: List<TouchRecordEntity>) {
        meditationDao.insertDistractionRecords(records)
    }

    fun getAllSessions(): Flow<List<MeditationSessionEntity>>
    = meditationDao.getAllSessions()
    fun getTouchRecordsForSessions(sessionIds: List<Long>): Flow<List<TouchRecordEntity>> =
        meditationDao.getTouchRecordsForSessions(sessionIds)

    suspend fun deleteSession(sessionId: Long) {
        meditationDao.deleteSessionById(sessionId)
    }

    /**
     * 워치에서 받은 세션 저장. 같은 세션이 두 번 와도 한 번만 저장됨 (시작 시각으로 구분)
     * @return 새로 저장했으면 true
     */
    suspend fun insertWatchSession(
        session: MeditationSessionEntity,
        touchTimes: List<Long>
    ): Boolean {
        if (meditationDao.countSessionsStartedAt(session.startTime) > 0) return false
        val sessionId = meditationDao.insertMeditationSession(session)
        if (touchTimes.isNotEmpty()) {
            meditationDao.insertDistractionRecords(
                touchTimes.map { TouchRecordEntity(sessionId = sessionId, touchedTime = it) }
            )
        }
        return true
    }

    /** 삭제 되돌리기 — 원래 id 그대로 세션과 터치 기록을 다시 넣음 */
    suspend fun restoreSession(
        session: MeditationSessionEntity,
        touchRecords: List<TouchRecordEntity>
    ) {
        meditationDao.insertMeditationSession(session)
        if (touchRecords.isNotEmpty()) {
            meditationDao.insertDistractionRecords(touchRecords)
        }
    }
}