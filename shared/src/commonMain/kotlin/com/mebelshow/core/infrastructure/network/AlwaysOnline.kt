package com.mebelshow.core.infrastructure.network

import com.mebelshow.core.domain.Connectivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Где следить за сетью пока не умеем (компьютер, iOS до этапа 9): считаем, что она есть. */
internal object AlwaysOnline : Connectivity {
    override val isOnline: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()
}
