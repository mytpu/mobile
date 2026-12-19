package com.example.mytpu

import java.io.IOException
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class SessionCheckTest {
    @Test
    fun onlyDefiniteUnauthorizedRejectsSession() = runBlocking {
        assertTrue(sessionRejectedByServer { Response.error(401, ResponseBody.create(null, "")) })
        assertFalse(sessionRejectedByServer { Response.error(500, ResponseBody.create(null, "")) })
        assertFalse(sessionRejectedByServer {
            Response.success(UserProfile("1", "Студент", "student@example.org"))
        })
        assertFalse(sessionRejectedByServer { throw IOException() })
    }
}
