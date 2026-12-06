package com.mebelshow.feature.catalog.domain

data class Category(
    val id: Long,
    val name: String,
    val slug: String,
    val parentId: Long?,
    val imageUrl: String?,
    /** Имя иконки (sofa, bed…) для плитки без картинки. */
    val icon: String?,
) {
    val isTopLevel: Boolean get() = parentId == null
}
