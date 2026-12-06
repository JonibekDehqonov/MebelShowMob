package com.mebelshow.core.domain

import kotlinx.coroutines.flow.StateFlow

/** Есть ли сейчас интернет. Спрашиваем систему, а не судим по упавшим запросам. */
interface Connectivity {
    val isOnline: StateFlow<Boolean>
}
