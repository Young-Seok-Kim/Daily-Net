package com.youngs.dailynet.util

/**
 * [attempt]가 실패하면 간격을 두 배씩 늘려 가며 최대 [retries]번 더 시도한다.
 * 기다리는 방법은 [schedule]로 받는다 (앱은 Handler, 테스트는 바로 실행).
 */
fun retryWithBackoff(
    retries: Int,
    baseDelayMs: Long,
    schedule: (delayMs: Long, action: () -> Unit) -> Unit,
    attempt: (onResult: (Boolean) -> Unit) -> Unit,
    onSuccess: () -> Unit
) {
    attempt { ok ->
        if (ok) {
            onSuccess()
        } else if (retries > 0) {
            schedule(baseDelayMs) {
                retryWithBackoff(retries - 1, baseDelayMs * 2, schedule, attempt, onSuccess)
            }
        }
    }
}