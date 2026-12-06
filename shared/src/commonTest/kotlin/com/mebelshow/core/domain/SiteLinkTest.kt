package com.mebelshow.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class SiteLinkTest {
    @Test
    fun sitePagesOpenAsScreens() {
        assertEquals(SiteLink.Home, parseSiteLink("https://mebelshow.com"))
        assertEquals(SiteLink.Home, parseSiteLink("https://mebelshow.com/"))
        assertEquals(SiteLink.Product("divan-oslo"), parseSiteLink("https://mebelshow.com/mahsulot/divan-oslo"))
        assertEquals(SiteLink.Store("armon"), parseSiteLink("https://www.mebelshow.com/dokon/armon#contacts"))
        assertEquals(SiteLink.Stores, parseSiteLink("https://mebelshow.com/dokonlar"))
        assertEquals(SiteLink.Favorites, parseSiteLink("http://mebelshow.com/sevimlilar"))
        assertEquals(SiteLink.Catalog(onlyDiscounted = true), parseSiteLink("https://mebelshow.com/chegirmalar"))
    }

    @Test
    fun catalogKeepsTheCategoryAndTheCity() {
        assertEquals(SiteLink.Catalog(), parseSiteLink("https://mebelshow.com/katalog"))
        assertEquals(
            SiteLink.Catalog(category = "divany", city = "khujand"),
            parseSiteLink("https://mebelshow.com/katalog/divany/khujand"),
        )
        assertEquals(
            SiteLink.Catalog(category = "divany", city = "dushanbe"),
            parseSiteLink("https://mebelshow.com/katalog/divany?cities%5B%5D=dushanbe&page=2"),
        )
        assertEquals(SiteLink.Catalog(city = "dushanbe"), parseSiteLink("https://mebelshow.com/katalog?cities[0]=dushanbe"))
    }

    @Test
    fun searchQueryIsDecoded() {
        assertEquals(
            SiteLink.Search("угловой диван"),
            parseSiteLink("https://mebelshow.com/search?q=%D1%83%D0%B3%D0%BB%D0%BE%D0%B2%D0%BE%D0%B9+%D0%B4%D0%B8%D0%B2%D0%B0%D0%BD"),
        )
        assertEquals(SiteLink.Search(""), parseSiteLink("https://mebelshow.com/search"))
    }

    /** Чужой сайт и страница, которой в приложении нет, открываются в браузере как были. */
    @Test
    fun everythingElseOpensInTheBrowser() {
        listOf(
            "https://mebelshow.com.evil.test/mahsulot/divan",
            "https://example.test/katalog",
            "https://mebelshow.com/blog/news",
            "https://mebelshow.com/mahsulot/divan/extra",
            "mailto:info@mebelshow.com",
            "mebelshow.com/katalog",
        ).forEach { url -> assertEquals(SiteLink.External(url), parseSiteLink(url), url) }
    }
}
