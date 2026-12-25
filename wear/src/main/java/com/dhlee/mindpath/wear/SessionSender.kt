package com.dhlee.mindpath.wear

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable

/**
 * 워치에서 끝난 세션 한 건을 폰으로 보냄 (워치 -> 폰 일방향).
 *
 * DataClient를 쓰는 이유: 폰과 연결이 끊겨 있어도 워치에 보관해 뒀다가 연결되면 자동으로 전송됨.
 * (MessageClient는 연결 안 돼 있으면 그냥 사라짐)
 * 폰이 받아서 DB에 저장한 뒤 이 데이터를 지우면, 워치 쪽에서도 같이 지워짐 -> 워치에 따로 DB가 필요 없음.
 *
 * 경로와 키 이름은 폰 앱의 WatchSessionListenerService와 반드시 같아야 함.
 */
object SessionSender {
    const val PATH_PREFIX = "/session/"
    const val KEY_START = "start"
    const val KEY_END = "end"
    const val KEY_FREE = "free"
    const val KEY_COMPLETED = "completed"
    const val KEY_TOUCHES = "touches"

    fun send(context: Context, session: FinishedSession) {
        val request = PutDataMapRequest.create(PATH_PREFIX + session.startTime).apply {
            dataMap.putLong(KEY_START, session.startTime)
            dataMap.putLong(KEY_END, session.endTime)
            dataMap.putBoolean(KEY_FREE, session.isFreeMode)
            dataMap.putBoolean(KEY_COMPLETED, session.isCompleted)
            dataMap.putLongArray(KEY_TOUCHES, session.touches.toLongArray())
        }.asPutDataRequest().setUrgent() // 연결돼 있으면 바로 보내기

        Wearable.getDataClient(context)
            .putDataItem(request)
            .addOnFailureListener { Log.w("SessionSender", "세션 저장 실패", it) }
    }
}

/** 워치에서 끝난 세션 (소감은 워치에서 받지 않음) */
data class FinishedSession(
    val startTime: Long,
    val endTime: Long,
    val isFreeMode: Boolean,
    val isCompleted: Boolean,
    val touches: List<Long>,
)
