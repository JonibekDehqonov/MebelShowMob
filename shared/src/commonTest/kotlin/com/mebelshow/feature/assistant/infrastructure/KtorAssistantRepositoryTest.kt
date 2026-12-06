package com.mebelshow.feature.assistant.infrastructure

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.feature.assistant.domain.ChatMessage
import com.mebelshow.feature.assistant.domain.ChatRole
import com.mebelshow.feature.assistant.domain.MAX_HISTORY_MESSAGES
import com.mebelshow.testing.TEST_API_URL
import com.mebelshow.testing.fakeApi
import com.mebelshow.testing.json
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

class KtorAssistantRepositoryTest {
    private val sent = mutableListOf<JsonObject>()

    @Test
    fun questionGoesWithTheConversationInServerRoles() = runTest {
        val repository = KtorAssistantRepository(
            fakeApi { request ->
                assertEquals(HttpMethod.Post, request.method)
                assertEquals("$TEST_API_URL/catalog/assistant", request.url.toString())
                sent += Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
                json("""{"data":{"reply":"Есть, смотрите https://mebelshow.com/katalog/divany"}}""")
            },
        )

        val result = repository.ask(
            message = "А дешевле?",
            history = listOf(ChatMessage(ChatRole.User, "Есть диваны?"), ChatMessage(ChatRole.Assistant, "Есть")),
        )

        assertEquals(Outcome.Success("Есть, смотрите https://mebelshow.com/katalog/divany"), result)
        val body = sent.single()
        assertEquals("А дешевле?", body.getValue("message").jsonPrimitive.content)
        assertEquals(
            listOf("user" to "Есть диваны?", "model" to "Есть"),
            body.getValue("history").jsonArray.map {
                it.jsonObject.getValue("role").jsonPrimitive.content to it.jsonObject.getValue("text").jsonPrimitive.content
            },
        )
    }

    @Test
    fun onlyTheLatestConversationIsSent() = runTest {
        val repository = KtorAssistantRepository(
            fakeApi { request ->
                sent += Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
                json("""{"data":{"reply":"Да"}}""")
            },
        )
        val history = (1..MAX_HISTORY_MESSAGES + 4).map { ChatMessage(ChatRole.User, "вопрос $it") }

        repository.ask("ещё", history)

        val texts = sent.single().getValue("history").jsonArray.map { it.jsonObject.getValue("text").jsonPrimitive.content }
        assertEquals(history.takeLast(MAX_HISTORY_MESSAGES).map { it.text }, texts)
    }

    @Test
    fun tooManyQuestionsMeanBusy() = runTest {
        val repository = KtorAssistantRepository(
            fakeApi { json("""{"message":"Too Many Attempts."}""", HttpStatusCode.TooManyRequests) },
        )

        assertEquals(Outcome.Failure(AppError.Busy), repository.ask("Привет", emptyList()))
    }
}
