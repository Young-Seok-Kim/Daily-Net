package com.youngs.dailynet.util

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 기기에 먼저 저장하고 서버 응답은 [timeoutMs]까지만 기다린다.
 *
 * 서버가 그 안에 거절하면 기기 값을 되돌리고 예외를 던진다. 시간이 지나면 성공으로 본다.
 * 그래서 [writeServer]는 기다림이 끊겨도 쓰기가 대기열에 남는 것(Firestore set)이어야 한다.
 */
suspend fun <T : Any> saveLocalFirst(
    value: T,
    timeoutMs: Long,
    readLocal: suspend () -> T?,
    writeLocal: suspend (T) -> Unit,
    deleteLocal: suspend () -> Unit,
    writeServer: suspend () -> Unit,
    onLocalSaved: () -> Unit = {}
) {
    val previous = readLocal()
    writeLocal(value)
    onLocalSaved()

    try {
        withTimeoutOrNull(timeoutMs) { writeServer() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // 기다리는 사이 또 고쳤으면 그 값은 건드리지 않는다
        if (readLocal() == value) {
            if (previous != null) writeLocal(previous) else deleteLocal()
        }
        throw e
    }
}