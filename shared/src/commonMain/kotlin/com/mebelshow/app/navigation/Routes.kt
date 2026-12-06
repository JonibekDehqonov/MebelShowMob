package com.mebelshow.app.navigation

import kotlinx.serialization.Serializable

/** Разделы с нижней панелью: главная, каталог и остальные. */
@Serializable
internal data object MainRoute

/** Страница товара поверх разделов. Нижней панели на ней нет — её место занимают звонок и мессенджер. */
@Serializable
internal data class ProductRoute(val slug: String)

/** Страница салона поверх разделов. */
@Serializable
internal data class StoreRoute(val slug: String)

/** Поиск. [query] — запрос из ссылки; пустой — поле ждёт ввода. */
@Serializable
internal data class SearchRoute(val query: String = "")
