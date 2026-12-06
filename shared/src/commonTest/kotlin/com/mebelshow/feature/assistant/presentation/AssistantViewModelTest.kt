package com.mebelshow.feature.assistant.presentation

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.feature.assistant.domain.ChatMessage
import com.mebelshow.feature.assistant.domain.ChatRole
import com.mebelshow.feature.assistant.domain.MAX_QUESTION_LENGTH
import com.mebelshow.testing.FakeAssistant
import com.mebelshow.testing.FakeCatalog
import com.mebelshow.testing.MainDispatcherTest
import com.mebelshow.testing.category
import com.mebelshow.testing.city
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AssistantViewModelTest : MainDispatcherTest() {
    private val assistant = FakeAssistant(answer = { question -> Outcome.Success("  Ответ на «$question»\n") })
    private val catalog = FakeCatalog()

    @Test
    fun conversationIsSentWithEachQuestion() = runTest {
        val viewModel = AssistantViewModel(assistant, catalog)

        assertTrue(viewModel.send("  Есть диваны?  "))
        advanceUntilIdle()
        viewModel.send("А в Худжанде?")
        advanceUntilIdle()

        val first = listOf(ChatMessage(ChatRole.User, "Есть диваны?"), ChatMessage(ChatRole.Assistant, "Ответ на «Есть диваны?»"))
        assertEquals(listOf("Есть диваны?" to emptyList(), "А в Худжанде?" to first), assistant.questions)
        assertEquals(4, viewModel.state.value.messages.size)
        assertFalse(viewModel.state.value.isWaiting)
    }

    @Test
    fun nothingIsSentWhileWaitingOrWhenEmpty() = runTest {
        val reply = CompletableDeferred<Outcome<String>>()
        assistant.answer = { reply.await() }
        val viewModel = AssistantViewModel(assistant, catalog)

        assertFalse(viewModel.send("   "))
        assertTrue(viewModel.send("Привет"))
        advanceUntilIdle()
        assertTrue(viewModel.state.value.isWaiting)
        assertFalse(viewModel.send("Ещё вопрос"), "пока ответа нет, текст остаётся в поле")

        reply.complete(Outcome.Success("Здравствуйте"))
        advanceUntilIdle()
        assertEquals(1, assistant.questions.size)
    }

    @Test
    fun longQuestionIsCut() = runTest {
        val viewModel = AssistantViewModel(assistant, catalog)

        viewModel.send("а".repeat(MAX_QUESTION_LENGTH + 50))
        advanceUntilIdle()

        assertEquals(MAX_QUESTION_LENGTH, assistant.questions.single().first.length)
    }

    @Test
    fun failedQuestionIsAskedAgainWithTheSameConversation() = runTest {
        assistant.answer = { Outcome.Failure(AppError.Busy) }
        val viewModel = AssistantViewModel(assistant, catalog)
        viewModel.send("Есть диваны?")
        advanceUntilIdle()
        assertEquals(AppError.Busy, viewModel.state.value.error)

        assistant.answer = { Outcome.Success("Да") }
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(listOf("Есть диваны?" to emptyList<ChatMessage>(), "Есть диваны?" to emptyList()), assistant.questions)
        assertNull(viewModel.state.value.error)
        assertEquals(
            listOf(ChatMessage(ChatRole.User, "Есть диваны?"), ChatMessage(ChatRole.Assistant, "Да")),
            viewModel.state.value.messages,
        )
    }

    @Test
    fun retryWithoutAnErrorAsksNothing() = runTest {
        val viewModel = AssistantViewModel(assistant, catalog)
        viewModel.send("Привет")
        advanceUntilIdle()

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(1, assistant.questions.size)
    }

    @Test
    fun newChatForgetsTheConversationButKeepsLinkNames() = runTest {
        catalog.categories = Outcome.Success(listOf(category("divany", name = "Диваны")))
        catalog.cities = Outcome.Success(listOf(city("khujand", name = "Худжанд")))
        val reply = CompletableDeferred<Outcome<String>>()
        assistant.answer = { reply.await() }
        val viewModel = AssistantViewModel(assistant, catalog)
        viewModel.send("Привет")
        advanceUntilIdle()

        viewModel.newChat()
        reply.complete(Outcome.Success("Поздний ответ"))
        advanceUntilIdle()

        assertEquals(AssistantUiState(names = LinkNames(mapOf("divany" to "Диваны"), mapOf("khujand" to "Худжанд"))), viewModel.state.value)
    }
}
