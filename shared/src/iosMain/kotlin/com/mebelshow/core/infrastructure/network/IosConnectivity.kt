package com.mebelshow.core.infrastructure.network

import com.mebelshow.core.domain.Connectivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.Network.nw_path_get_status
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_satisfied
import platform.darwin.dispatch_get_main_queue

/**
 * Сеть по данным системы (NWPathMonitor) — как AndroidConnectivity на Android.
 * Первый ответ приходит сразу после запуска; до него считаем, что сеть есть,
 * чтобы не мигнуть плашкой «Нет интернета».
 */
internal class IosConnectivity : Connectivity {
    private val online = MutableStateFlow(true)

    override val isOnline: StateFlow<Boolean> = online.asStateFlow()

    // Живёт всё время работы приложения, поэтому останавливать не нужно.
    private val monitor = nw_path_monitor_create()

    init {
        nw_path_monitor_set_update_handler(monitor) { path ->
            online.value = nw_path_get_status(path) == nw_path_status_satisfied
        }
        nw_path_monitor_set_queue(monitor, dispatch_get_main_queue())
        nw_path_monitor_start(monitor)
    }
}
