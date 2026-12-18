package com.youngs.dailynet

import com.youngs.dailynet.util.saveLocalFirst
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class SaveLocalFirstTest {
    private var local: String? = "before"
    private var shown: String? = "before"

    private suspend fun save(value: String, timeoutMs: Long = 5_000, server: suspend () -> Unit) =
        saveLocalFirst(
            value = value,
            timeoutMs = timeoutMs,
            readLocal = { local },
            writeLocal = { local = it },
            deleteLocal = { local = null },
            writeServer = server,
            onLocalSaved = { shown = local }
        )

    private suspend fun expectRejected(value: String, server: suspend () -> Unit) {
        try {
            save(value, server = server)
        } catch (e: IllegalStateException) {
            return
        }
        fail("서버 거절이 예외로 나와야 한다")
    }

    @Test
    fun showsLocalValueBeforeServerResponds() = runBlocking {
        val response = CompletableDeferred<Unit>()
        val job = launch { save("after") { response.await() } }
        yield()
        assertTrue(job.isActive)
        assertEquals("after", local)
        assertEquals("after", shown)
        response.complete(Unit)
        job.join()
        assertEquals("after", local)
    }

    @Test
    fun offlineFinishesAndKeepsValue() = runBlocking {
        save("after", timeoutMs = 50) { awaitCancellation() }
        assertEquals("after", local)
    }

    @Test
    fun rejectionRestoresPreviousValue() = runBlocking {
        expectRejected("after") { error("거절") }
        assertEquals("before", local)
    }

    @Test
    fun rejectionDeletesWhenNothingWasThere() = runBlocking {
        local = null
        expectRejected("after") { error("거절") }
        assertNull(local)
    }

    @Test
    fun rejectionKeepsNewerEdit() = runBlocking {
        expectRejected("after") {
            local = "newer"
            error("거절")
        }
        assertEquals("newer", local)
    }
}