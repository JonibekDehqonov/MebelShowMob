package com.mebelshow.feature.catalog.domain

/**
 * Из чего можно выбрать в фильтре товаров. Материалы и цвета продавцы пишут
 * сами, поэтому они не переводятся.
 */
data class FilterOptions(
    val materials: List<String>,
    val colors: List<String>,
    /** null — товаров с ценой пока нет. */
    val prices: PriceLimits?,
)

/** Самая низкая и самая высокая цена. Сервер считает их по всем странам сразу, без учёта валюты. */
data class PriceLimits(val min: Int, val max: Int)
