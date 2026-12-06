package com.mebelshow.feature.assistant.domain

import com.mebelshow.core.domain.Outcome

/** Кто написал сообщение. */
enum class ChatRole { User, Assistant }

data class ChatMessage(val role: ChatRole, val text: String)

/**
 * ИИ-помощник сайта. Сервер переписку не помнит: каждый раз вместе с вопросом
 * приходят последние сообщения.
 */
interface AssistantRepository {
    /** @return ответ помощника: обычный текст со ссылками на сайт. */
    suspend fun ask(message: String, history: List<ChatMessage>): Outcome<String>
}

/** Длиннее вопрос сервер не примет. */
const val MAX_QUESTION_LENGTH = 500

/** Столько прошлых сообщений сервер принимает вместе с вопросом. */
const val MAX_HISTORY_MESSAGES = 10

/** Длиннее одно сообщение истории сервер не примет; ответы помощника короче. */
const val MAX_HISTORY_TEXT_LENGTH = 2000
