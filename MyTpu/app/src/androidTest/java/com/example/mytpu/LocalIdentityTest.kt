package com.example.mytpu

import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.lifecycle.ViewModelProvider
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalIdentityTest {
    private val browser = OkHttpClient.Builder().followRedirects(false).build()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun mockLoginReturnOpensProfileAndAllowsChatAndLogout() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("localIdentity") == "true")
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var startUrl: Uri
            scenario.withAuth { startUrl = it.loginUrl() }

            val (approval, browserBinding) = browser.newCall(Request.Builder().url(startUrl.toString()).build())
                .execute().use { response ->
                    assertEquals(303, response.code())
                    val next = response.request().url().resolve(checkNotNull(response.header("Location")))
                    val binding = checkNotNull(response.header("Set-Cookie")).substringBefore(';')
                    checkNotNull(next) to binding
                }

            val state = checkNotNull(approval.queryParameter("state"))
            val form = FormBody.Builder().add("state", state).build()
            val approvalRequest = Request.Builder().url(approval.newBuilder().query(null).build()).post(form).build()
            val callback = browser.newCall(approvalRequest).execute().use { response ->
                assertEquals(303, response.code())
                checkNotNull(response.request().url().resolve(checkNotNull(response.header("Location"))))
            }

            val callbackRequest = Request.Builder().url(callback).header("Cookie", browserBinding).build()
            val appLink = browser.newCall(callbackRequest).execute().use { response ->
                assertEquals(303, response.code())
                Uri.parse(checkNotNull(response.header("Location")))
            }

            assertEquals("mytpu-demo", appLink.scheme)
            instrumentation.targetContext.startActivity(Intent(Intent.ACTION_VIEW, appLink).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            scenario.awaitAuth { (it.uiState as? UiState.SignedIn)?.profile?.id == "demo-student" }

            scenario.withAuth {
                it.updateMLInput("Где аудитория 403?")
                it.sendToNeuralNetwork()
            }
            scenario.awaitAuth { it.mlResponse.contains("https://rasp.tpu.ru") }
            scenario.withAuth { it.logout {} }
            scenario.awaitAuth { it.uiState == UiState.SignIn() && it.mlResponse.isEmpty() }
        }
    }

    private fun ActivityScenario<MainActivity>.withAuth(action: (AuthViewModel) -> Unit) {
        onActivity { activity -> action(ViewModelProvider(activity)[AuthViewModel::class.java]) }
    }

    private fun ActivityScenario<MainActivity>.awaitAuth(condition: (AuthViewModel) -> Boolean) {
        val deadline = System.nanoTime() + 10_000_000_000
        while (System.nanoTime() < deadline) {
            var ready = false
            withAuth { ready = condition(it) }
            if (ready) return
            Thread.sleep(50)
        }
        withAuth { assertTrue(condition(it)) }
    }
}
