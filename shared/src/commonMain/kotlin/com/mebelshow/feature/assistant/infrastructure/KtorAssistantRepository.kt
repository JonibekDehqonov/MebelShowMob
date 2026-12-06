package com.mebelshow.feature.assistant.infrastructure

import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.infrastructure.network.DataEnvelope
import com.mebelshow.core.infrastructure.network.apiCall
import com.mebelshow.feature.assistant.domain.AssistantRepository
import com.mebelshow.feature.assistant.domain.ChatMessage
import com.mebelshow.feature.assistant.domain.ChatRole
import com.mebelshow.feature.assistant.domain.MAX_HISTORY_MESSAGES
import com.mebelshow.feature.assistant.domain.MAX_HISTORY_TEXT_LENGTH
import com.mebelshow.feature.assistant.domain.MAX_QUESTION_LENGTH
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Ответы не хранятся: каждый вопрос стоит запроса к ИИ, и повторять их незачем. */
internal class KtorAssistantRepository(private val client: HttpClient) : AssistantRepository {
    override suspend fun ask(message: String, history: List<ChatMessage>): Outcome<String> = apiCall(
        request = {
            client.post("catalog/assistant") {
                contentType(ContentType.Application.Json)
                setBody(
                    QuestionDto(
                        message = message.take(MAX_QUESTION_LENGTH),
                        history = history.takeLast(MAX_HISTORY_MESSAGES).map { it.toDto() },
                    ),
                )
            }
        },
        parse = { response -> response.body<DataEnvelope<ReplyDto>>().data.reply },
    )
}

@Serializable
internal data class QuestionDto(val message: String, val history: List<HistoryMessageDto>)

/** Роли — как у Gemini на сервере: user и model. */
@Serializable
internal data class HistoryMessageDto(val role: String, val text: String)

@Serializable
internal data class ReplyDto(@SerialName("reply") val reply: String)

private fun ChatMessage.toDto() = HistoryMessageDto(
    role = when (role) {
        ChatRole.User -> "user"
        ChatRole.Assistant -> "model"
    },
    text = text.take(MAX_HISTORY_TEXT_LENGTH),
)
