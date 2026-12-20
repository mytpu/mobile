package com.example.mytpu

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalIdentityTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val browser = OkHttpClient.Builder().followRedirects(false).build()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun mockLoginReturnOpensProfileAndAllowsChatAndLogout() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("localIdentity") == "true")
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val launches = LinkedBlockingQueue<Uri>()
            scenario.withAuth { auth -> auth.startLogin(launches::offer) }
            val startUrl = checkNotNull(launches.poll(15, TimeUnit.SECONDS))
            assertTrue(startUrl.getQueryParameter("challenge") == null)
            val unrelatedReturn = Uri.parse("mytpu-demo://auth/return?attempt=unrelated&error=login_failed")
            scenario.withAuth { it.finishLogin(unrelatedReturn) }
            scenario.withAuth { assertEquals(UiState.SignIn(), it.uiState) }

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
            val arguments = InstrumentationRegistry.getArguments()
            val design = arguments.getString("demoDesign")
            if (design != null) verifyDemoDesign(scenario, design)

            scenario.withAuth {
                it.updateMLInput("Где аудитория 403?")
                it.sendToNeuralNetwork()
            }
            scenario.awaitAuth {
                it.mlResponse.contains("https://rasp.tpu.ru") ||
                    it.mlSources.any { source -> source.safeUrl()?.let(Uri::parse)?.host == "rasp.tpu.ru" }
            }
            if (arguments.getString("demoFaults") == "true") {
                verifyFailureAndExpiry(scenario)
            } else {
                scenario.withAuth { it.logout {} }
                scenario.awaitAuth { it.uiState == UiState.SignIn() && it.mlResponse.isEmpty() }
            }
        }
    }

    private fun verifyDemoDesign(scenario: ActivityScenario<MainActivity>, design: String) {
        tab("Главная").assertIsSelected()
        capture("home", design)
        tab("Сервисы").performClick().assertIsSelected()
        capture("services", design)
        compose.onNodeWithText("Расписание").performClick()
        awaitText("Открыть демо-расписание")
        compose.onNodeWithText("Группа, преподаватель или аудитория").performTextInput("403")
        compose.onNodeWithText("Найти расписание").performClick()
        awaitText("Аудитория 403")
        compose.onNodeWithText("Открыть расписание ТПУ").assertIsDisplayed()
        compose.onNodeWithText("Открыть демо-расписание").performClick()
        awaitText("Введение в учебный проект")
        compose.onNodeWithContentDescription("Пред. неделя").assertIsDisplayed()
        compose.onNodeWithContentDescription("След. неделя").assertIsDisplayed()
        val monday = scenario.calendarMonday()
        (0..6).forEach { offset ->
            val day = CalendarDates.label(CalendarDates.shift(monday, offset))
            compose.onNodeWithContentDescription(day).assertIsDisplayed()
        }
        capture("calendar", design)
        compose.onNodeWithText("Неделя", substring = false).performClick()
        scenario.awaitAuth { it.calendarState?.result?.days?.size == 7 }
        compose.onNodeWithContentDescription(CalendarDates.label(CalendarDates.shift(monday, 1))).performClick()
        awaitText("Пар нет")
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        awaitText("Аудитория 403")
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        tab("Сервисы").assertIsSelected()
        tab("Главная").performClick()
        compose.onNodeWithText("Расписание").performClick()
        awaitText("Открыть демо-расписание")
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        tab("Главная").assertIsSelected()

        tab("Профиль").performClick()
        compose.onNodeWithText("Светлая").performClick()
        capture("profile", design)
        compose.onNodeWithText("Графит").performClick()
        scenario.recreate()
        compose.onNodeWithText("Графит").assertIsSelected()
        capture("graphite", design)
        compose.onNodeWithText("Тёмная").performClick()
        capture("dark", design)
        compose.onNodeWithText("Светлая").performClick()
        tab("Помощник").performClick()
        compose.onNodeWithText("Сообщение…").performClick().performTextInput("Где аудитория 403?")
        compose.onNodeWithContentDescription("Отправить запрос").assertIsDisplayed().performClick()
        awaitText("Аудитория 403", substring = true)
        capture("assistant", design)
    }

    private fun tab(label: String) = compose.onNode(
        hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
    )

    private fun verifyFailureAndExpiry(scenario: ActivityScenario<MainActivity>) {
        tab("Помощник").performClick()
        compose.onNodeWithText("Сообщение…").performTextInput("Сбой проверки")
        compose.onNodeWithContentDescription("Отправить запрос").performClick()
        awaitText("Ответ не получен. Попробуйте ещё раз.")
        compose.onNodeWithText("Повторить").performClick()
        awaitText("Аудитория 403", substring = true)
        compose.onNodeWithText("Сообщение…").performTextInput("Истечение проверки")
        compose.onNodeWithContentDescription("Отправить запрос").performClick()
        awaitText("Сессия истекла. Войдите через ТПУ.")
        tab("Помощник").assertDoesNotExist()
        scenario.awaitAuth { it.mlResponse.isEmpty() && it.mlQuestion.isEmpty() && it.calendarState == null }
    }

    private fun ActivityScenario<MainActivity>.calendarMonday(): String {
        lateinit var monday: String
        withAuth { monday = checkNotNull(it.calendarState?.result?.weekStart) }
        return monday
    }

    private fun awaitText(text: String, substring: Boolean = false) {
        compose.waitUntil(12_000) {
            compose.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun capture(name: String, size: String) {
        if (size != "390" && size != "320") return
        compose.waitForIdle()
        instrumentation.uiAutomation.waitForIdle(350, 5_000)
        val image = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        instrumentation.targetContext.openFileOutput("design-$size-$name.png", 0).use { output ->
            check(image.compress(Bitmap.CompressFormat.PNG, 100, output))
        }
        image.recycle()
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
