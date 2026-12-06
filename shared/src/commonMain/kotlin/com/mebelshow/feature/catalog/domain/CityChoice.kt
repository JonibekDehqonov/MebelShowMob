package com.mebelshow.feature.catalog.domain

import kotlinx.coroutines.flow.Flow

/** Город, в котором покупатель ищет мебель: один для всего приложения. Хранится на телефоне. */
interface CityChoice {
    /** slug города. null — все города. */
    val slug: Flow<String?>

    suspend fun choose(slug: String?)
}
