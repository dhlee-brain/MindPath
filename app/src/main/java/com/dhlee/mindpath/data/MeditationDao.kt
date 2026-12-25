package com.dhlee.mindpath.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MeditationDao {
    @Insert
    suspend fun insertMeditationSession(session: MeditationSessionEntity): Long

    @Insert
    suspend fun insertDistractionRecords(records: List<TouchRecordEntity>)

    @Query("SELECT * FROM meditation_sessions ORDER BY startTime DESC")
    fun getAllSessions(): Flow<List<MeditationSessionEntity>>

    @Query("SELECT * FROM touch_records WHERE sessionId IN (:sessionIds)")
    fun getTouchRecordsForSessions(sessionIds: List<Long>): Flow<List<TouchRecordEntity>>

    // 세션 삭제. touch_records는 FK CASCADE로 함께 지워짐
    /** 워치에서 온 세션이 이미 저장됐는지 확인용 (같은 시작 시각 = 같은 세션) */
    @Query("SELECT COUNT(*) FROM meditation_sessions WHERE startTime = :startTime")
    suspend fun countSessionsStartedAt(startTime: Long): Int

    @Query("DELETE FROM meditation_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)
}