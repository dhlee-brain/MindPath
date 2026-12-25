package com.dhlee.mindpath.wear

import android.util.Log
import com.dhlee.mindpath.MyApplication
import com.dhlee.mindpath.data.MeditationSessionEntity
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.runBlocking

/**
 * 워치 앱에서 끝난 세션을 받아 폰 DB에 저장.
 *
 * - 워치가 폰과 떨어져 있던 동안의 세션도, 다시 연결되면 시스템이 이 서비스를 깨워서 전달함
 * - 저장한 뒤 데이터 항목을 지우면 워치 쪽에서도 지워짐 (= "받았어요" 확인 역할)
 * - 경로와 키 이름은 워치 앱의 SessionSender와 반드시 같아야 함
 */
class WatchSessionListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        // 버퍼는 이 함수가 끝나면 닫히므로 필요한 값만 먼저 꺼내 둠
        val received = dataEvents
            .filter { it.type == DataEvent.TYPE_CHANGED }
            .map { it.dataItem }
            .filter { it.uri.path?.startsWith(PATH_PREFIX) == true }
            .map { item -> item.uri to DataMapItem.fromDataItem(item).dataMap }

        if (received.isEmpty()) return
        val repository = (application as MyApplication).repository
        val dataClient = Wearable.getDataClient(this)

        // onDataChanged는 백그라운드 스레드에서 불리므로 여기서 기다려도 화면이 멈추지 않음
        runBlocking {
            received.forEach { (uri, map) ->
                val session = MeditationSessionEntity(
                    startTime = map.getLong(KEY_START),
                    endTime = map.getLong(KEY_END),
                    feelingRecord = null, // 워치에선 소감을 받지 않음
                    isCompleted = map.getBoolean(KEY_COMPLETED),
                    isFreeMode = map.getBoolean(KEY_FREE),
                )
                val touches = map.getLongArray(KEY_TOUCHES)?.toList().orEmpty()
                val saved = repository.insertWatchSession(session, touches)
                Log.d(TAG, "워치 세션 ${if (saved) "저장" else "이미 있음"}: ${session.startTime}")
                dataClient.deleteDataItems(uri)
            }
        }
    }

    private companion object {
        const val TAG = "WatchSession"
        const val PATH_PREFIX = "/session/"
        const val KEY_START = "start"
        const val KEY_END = "end"
        const val KEY_FREE = "free"
        const val KEY_COMPLETED = "completed"
        const val KEY_TOUCHES = "touches"
    }
}
