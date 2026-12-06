package com.mebelshow.feature.assistant.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.feature.assistant.domain.AssistantRepository
import com.mebelshow.feature.assistant.domain.ChatMessage
import com.mebelshow.feature.assistant.domain.ChatRole
import com.mebelshow.feature.assistant.domain.MAX_QUESTION_LENGTH
import com.mebelshow.feature.catalog.domain.CatalogRepository
import com.mebelshow.feature.catalog.domain.Category
import com.mebelshow.feature.catalog.domain.City
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Названия разделов и городов по slug: ссылку подписываем «Диваны», а не адресом. */
data class LinkNames(
    val categories: Map<String, String> = emptyMap(),
    val cities: Map<String, String> = emptyMap(),
)

data class AssistantUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isWaiting: Boolean = false,
    /** Последний вопрос остался без ответа; его можно отправить ещё раз. */
    val error: AppError? = null,
    val names: LinkNames = LinkNames(),
)

/**
 * Переписка с помощником. Живёт, пока открыто приложение: сервер её не хранит,
 * а сохранять вопросы на телефоне незачем.
 */
class AssistantViewModel(
    private val assistant: AssistantRepository,
    private val catalog: CatalogRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AssistantUiState())
    val state: StateFlow<AssistantUiState> = _state.asStateFlow()

    private var asking: Job? = null

    init {
        viewModelScope.launch { loadNames() }
    }

    /** @return false — отправлять нечего или ответ ещё не пришёл; текст в поле нужно оставить. */
    fun send(text: String): Boolean {
        val question = text.trim().take(MAX_QUESTION_LENGTH)
        if (question.isEmpty() || _state.value.isWaiting) {
            return false
        }

        val history = _state.value.messages
        _state.update { it.copy(messages = history + ChatMessage(ChatRole.User, question), error = null) }
        ask(question, history)

        return true
    }

    /** Повторяет вопрос, на который не пришёл ответ. */
    fun retry() {
        val messages = _state.value.messages
        val question = messages.lastOrNull()
        if (_state.value.error == null || question?.role != ChatRole.User) {
            return
        }

        ask(question.text, messages.dropLast(1))
    }

    fun newChat() {
        asking?.cancel()
        _state.update { AssistantUiState(names = it.names) }
    }

    private fun ask(question: String, history: List<ChatMessage>) {
        asking = viewModelScope.launch {
            _state.update { it.copy(isWaiting = true, error = null) }

            when (val answer = assistant.ask(question, history)) {
                is Outcome.Success -> _state.update {
                    it.copy(messages = it.messages + ChatMessage(ChatRole.Assistant, answer.value.trim()), isWaiting = false)
                }
                is Outcome.Failure -> _state.update { it.copy(isWaiting = false, error = answer.error) }
            }
        }
    }

    private suspend fun loadNames() {
        val categories = (catalog.categories() as? Outcome.Success)?.value.orEmpty()
        val cities = (catalog.cities() as? Outcome.Success)?.value.orEmpty()

        _state.update {
            it.copy(
                names = LinkNames(
                    categories = categories.associate { category: Category -> category.slug to category.name },
                    cities = cities.associate { city: City -> city.slug to city.name },
                ),
            )
        }
    }
}
