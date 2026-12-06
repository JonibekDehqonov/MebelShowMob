package com.mebelshow.app.main

import androidx.compose.ui.graphics.vector.ImageVector
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.resources.Res
import com.mebelshow.resources.tab_assistant
import com.mebelshow.resources.tab_catalog
import com.mebelshow.resources.tab_favorites
import com.mebelshow.resources.tab_home
import com.mebelshow.resources.tab_stores
import org.jetbrains.compose.resources.StringResource

/** Разделы нижней панели, в порядке показа. У помощника вместо иконки искры ИИ. */
internal enum class MainTab(val label: StringResource, val icon: ImageVector?) {
    Home(Res.string.tab_home, AppIcons.Home),
    Catalog(Res.string.tab_catalog, AppIcons.Grid),
    Assistant(Res.string.tab_assistant, null),
    Stores(Res.string.tab_stores, AppIcons.Store),
    Favorites(Res.string.tab_favorites, AppIcons.Heart),
}
