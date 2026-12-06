package com.mebelshow.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher.Companion.keyIsDefined
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.mebelshow.app.di.appModules
import com.mebelshow.core.design.glass.GlassSupport
import com.mebelshow.core.design.glass.LocalGlassSupport
import com.mebelshow.core.presentation.LocalPlatformActions
import com.mebelshow.core.presentation.PlatformActions
import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Connectivity
import com.mebelshow.core.domain.ContactType
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Page
import com.mebelshow.core.domain.TrackedEvent
import com.mebelshow.core.domain.Tracker
import com.mebelshow.feature.assistant.domain.AssistantRepository
import com.mebelshow.feature.assistant.domain.ChatMessage
import com.mebelshow.feature.catalog.domain.CatalogRepository
import com.mebelshow.feature.catalog.domain.CityChoice
import com.mebelshow.feature.catalog.domain.FilterOptions
import com.mebelshow.feature.favorites.domain.FavoriteProducts
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.feature.product.domain.ProductRepository
import com.mebelshow.feature.product.domain.ProductSort
import com.mebelshow.feature.search.domain.PhotoSearch
import com.mebelshow.feature.search.domain.SearchHistory
import com.mebelshow.feature.store.domain.StoreRepository
import com.mebelshow.core.domain.ProductStore
import com.mebelshow.testing.FakeAssistant
import com.mebelshow.testing.FakeCatalog
import com.mebelshow.testing.FakeCityChoice
import com.mebelshow.testing.FakeConnectivity
import com.mebelshow.testing.FakeFavorites
import com.mebelshow.testing.FakePhotoSearch
import com.mebelshow.testing.FakeProducts
import com.mebelshow.testing.FakeSearchHistory
import com.mebelshow.testing.FakeStores
import com.mebelshow.testing.FakeTracker
import com.mebelshow.testing.UiTest
import com.mebelshow.testing.category
import com.mebelshow.testing.city
import com.mebelshow.testing.contact
import com.mebelshow.testing.product
import com.mebelshow.testing.productDetails
import com.mebelshow.testing.productPage
import com.mebelshow.testing.store
import com.mebelshow.testing.storeDetails
import com.mebelshow.testing.storePage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Всё приложение целиком: настоящие экраны и ViewModel, только сервер и файлы заменены. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class AppUiTest : UiTest() {
    private val cityChoice = FakeCityChoice()
    private val catalog = FakeCatalog(
        categories = Outcome.Success(listOf(category("sofas", name = "Диваны"), category("beds", name = "Кровати"))),
        cities = Outcome.Success(listOf(city("dushanbe", "Душанбе-город"), city("khujand", "Худжанд-город"))),
        options = Outcome.Success(FilterOptions(listOf("Дуб"), listOf("Белый"), prices = null)),
    )
    private val favorites = FakeFavorites()
    private val stores = FakeStores(
        details = { slug -> Outcome.Success(storeDetails(store(1, "Армон").copy(slug = slug))) },
        answer = { _, page -> storePage(page, lastPage = 2) },
    )
    private val phone = FakePhone()
    private val searchHistory = FakeSearchHistory()
    private val assistant = FakeAssistant()
    private val tracker = FakeTracker()
    private val connectivity = FakeConnectivity()
    private val incomingLinks = IncomingLinks()
    private val products = FakeProducts(
        details = { slug ->
            val id = slug.removePrefix("product-").toLong()

            Outcome.Success(productDetails(product(id), related = listOf(product(41, "Кресло из салона"))))
        },
    ) { filter, page ->
        if (filter.onlyDiscounted) {
            Outcome.Success(Page(listOf(product(900, "Товар со скидкой")), nextPage = null, total = 1))
        } else {
            productPage(page, lastPage = 3)
        }
    }

    /** Кнопка «Назад». Если приложение её не обработало, система его закрывает. */
    private val back = DirectNavigationEventInput()
    private var appExits = 0
    private val system = object : NavigationEventDispatcherOwner {
        override val navigationEventDispatcher =
            NavigationEventDispatcher(onBackCompletedFallback = { appExits++ }).apply { addInput(back) }
    }

    @BeforeTest
    fun setUp() {
        startKoin {
            modules(
                appModules + module {
                    single<CatalogRepository> { catalog }
                    single<ProductRepository> { products }
                    single<CityChoice> { cityChoice }
                    single<FavoriteProducts> { favorites }
                    single<StoreRepository> { stores }
                    single<SearchHistory> { searchHistory }
                    single<PhotoSearch> { FakePhotoSearch() }
                    single<AssistantRepository> { assistant }
                    single<Tracker> { tracker }
                    single<Connectivity> { connectivity }
                    single { incomingLinks }
                },
            )
        }
    }

    @AfterTest
    fun tearDown() = stopKoin()

    /** Эффекты выполняются сразу, ещё до раскладки: так список однажды принял старый конец за новый. */
    @Test
    fun nextPageIsNotLoadedUntilScrolled() = runApp(UnconfinedTestDispatcher()) {
        openTab("Каталог")

        assertEquals(listOf(1, 1), feedRequests().map { it.second })
    }

    @Test
    fun homeFeedIsEndless() = runApp {
        onNodeWithText("Рекомендуем").assertIsDisplayed()

        scrollToLastProduct()

        assertEquals(listOf(1, 2, 3), feedRequests().map { it.second })
    }

    @Test
    fun categoryFiltersTheHomeFeedAndHidesDiscounts() = runApp {
        onNodeWithText("Товар со скидкой").assertIsDisplayed()

        onNodeWithText("Диваны").performClick()
        waitForIdle()

        assertEquals(setOf("sofas"), feedRequests().last().first.categories)
        onNodeWithText("Товар со скидкой").assertDoesNotExist()
    }

    @Test
    fun allDiscountsOpenInTheCatalog() = runApp {
        // Первое «Все» — категории, второе — скидки.
        onAllNodesWithText("Все")[1].performClick()
        waitForIdle()

        onNodeWithText("Фильтр · 1").assertIsDisplayed()
        onNodeWithText("Товаров: 1").assertIsDisplayed()
        onNode(hasText("Скидки") and isToggleable()).assertIsOn()
        assertEquals(
            ProductFilter(onlyDiscounted = true, sort = ProductSort.Discount),
            products.requests.last().first,
        )

        onNodeWithText("Сбросить").performClick()
        waitForIdle()
        onNodeWithText("Товаров: 60").assertIsDisplayed()
        onNode(hasText("Скидки") and isToggleable()).assertIsOff()
    }

    @Test
    fun chosenCityAppliesToBothTabs() = runApp {
        onNodeWithContentDescription("Выберите город").performClick()
        onNodeWithText("Худжанд-город").performClick()
        waitForIdle()

        onNodeWithContentDescription("Город: Худжанд-город").assertIsDisplayed()
        onNodeWithText("Выберите город").assertDoesNotExist()
        assertEquals("khujand", cityChoice.slug.value)
        assertEquals(setOf("khujand"), feedRequests().last().first.cities)

        val before = products.requests.size
        openTab("Каталог")
        assertEquals(before + 1, products.requests.size)
        assertEquals(setOf("khujand"), products.requests.last().first.cities)
        onNodeWithText("Худжанд-город").assertIsDisplayed()
    }

    @Test
    fun filterIsAppliedOnlyAfterShow() = runApp {
        openTab("Каталог")
        val before = products.requests.size

        onNodeWithText("Фильтр").performClick()
        onNode(hasText("Кровати") and isToggleable()).performScrollTo().performClick()
        onNode(hasText("Дуб") and isSelectable()).performScrollTo().performClick()
        onNode(hasSetTextAction() and hasContentDescription("Цена от")).performScrollTo().performTextInput("5 000")
        waitForIdle()
        assertEquals(before, products.requests.size)

        onNodeWithText("Показать").performClick()
        waitForIdle()

        assertEquals(
            ProductFilter(setOf("beds"), minPrice = 5000, material = "Дуб", sort = ProductSort.Recommended),
            products.requests.last().first,
        )
        onNodeWithText("Показать").assertDoesNotExist()
        onNodeWithText("Фильтр · 3").assertIsDisplayed()
    }

    @Test
    fun sortOrderIsChosenFromTheSheet() = runApp {
        openTab("Каталог")

        onNodeWithText("Рекомендуем").performClick()
        onNodeWithText("Сначала дешёвые").performClick()
        waitForIdle()

        assertEquals(ProductSort.Cheap, products.requests.last().first.sort)
        onNodeWithText("Сортировка").assertDoesNotExist()
        onNodeWithText("Сначала дешёвые").assertIsDisplayed()
    }

    @Test
    fun newCityStartsTheListFromTheTop() = runApp {
        scrollToLastProduct()

        onNodeWithContentDescription("Выберите город").performClick()
        onNodeWithText("Худжанд-город").performClick()
        waitForIdle()

        // Товаров снова 60, но смотреть их нужно с начала, а не с прежнего места.
        onNodeWithText("Диваны").assertIsDisplayed()
        onNodeWithText("Товар 60").assertDoesNotExist()
    }

    @Test
    fun openedTabKeepsItsPlaceAndIsNotLoadedAgain() = runApp {
        openTab("Каталог")
        scrollToLastProduct()
        val before = products.requests.size

        openTab("Главная")
        onNodeWithText("Товар 60").assertDoesNotExist()

        openTab("Каталог")
        onNodeWithText("Товар 60").assertIsDisplayed()
        assertEquals(before, products.requests.size)
    }

    @Test
    fun backLeadsHomeAndOnlyThenOutOfTheApp() = runApp {
        openTab("Магазины")
        openTab("Каталог")

        runOnIdle { back.backCompleted() }
        waitForIdle()
        onNode(hasText("Главная") and isSelectable()).assertIsSelected()
        assertEquals(0, appExits)

        runOnIdle { back.backCompleted() }
        waitForIdle()
        assertEquals(1, appExits)
    }

    @Test
    fun secondTapOnTheTabScrollsToTheTop() = runApp {
        scrollToLastProduct()

        openTab("Главная")

        onNodeWithText("Диваны").assertIsDisplayed()
    }

    @Test
    fun pullingDownRefreshesTheList() = runApp {
        openTab("Каталог")
        val before = products.requests.size

        onNodeWithText("Товар 1").performTouchInput { swipeDown(endY = bottom + 1500f) }
        waitForIdle()

        assertEquals(before + 1, products.requests.size)
        onNodeWithText("Товар 1").assertIsDisplayed()
    }

    @Test
    fun productOpensFromTheFeedAndBackReturnsToTheSamePlace() = runApp {
        scrolledTo("Товар 12").performClick()
        waitForIdle()

        assertEquals(listOf("product-12"), products.detailRequests)
        scrolledTo("Товар 12").assertIsDisplayed()
        onNodeWithText("Написать").assertIsDisplayed()

        runOnIdle { back.backCompleted() }
        waitForIdle()

        // Лента на том же месте: начала не видно, товар — виден.
        onNodeWithText("Товар 12").assertIsDisplayed()
        onNodeWithText("Рекомендуем").assertDoesNotExist()
        assertEquals(0, appExits)
    }

    @Test
    fun siteLinkOpensItsScreenInTheApp() = runApp {
        incomingLinks.open("https://mebelshow.com/mahsulot/product-5")
        waitForIdle()

        assertEquals(listOf("product-5"), products.detailRequests)
        onNodeWithText("Написать").assertIsDisplayed()

        // Раздел из ссылки закрывает открытые страницы и показывает себя.
        incomingLinks.open("https://www.mebelshow.com/chegirmalar")
        waitForIdle()

        onNodeWithText("Товаров: 1").assertIsDisplayed()
        onNodeWithText("Написать").assertDoesNotExist()

        runOnIdle { back.backCompleted() }
        waitForIdle()
        onNodeWithText("Рекомендуем").assertIsDisplayed()
    }

    @Test
    fun relatedProductOpensOnTopAndBackReturnsToThePrevious() = runApp {
        onNodeWithText("Товар 1").performClick()
        waitForIdle()

        scrolledTo("Кресло из салона").performClick()
        waitForIdle()
        assertEquals(listOf("product-1", "product-41"), products.detailRequests)

        // Прежняя страница на том же месте, а не загружена заново.
        runOnIdle { back.backCompleted() }
        waitForIdle()
        onNodeWithText("Кресло из салона").assertIsDisplayed()
        assertEquals(listOf("product-1", "product-41"), products.detailRequests)

        // Ещё один шаг назад — уже лента: значит, первый шаг вернул на «Товар 1», а не остался на кресле.
        onNodeWithContentDescription("Назад").performClick()
        waitForIdle()
        onNode(hasText("Главная") and isSelectable()).assertIsSelected()
    }

    @Test
    fun doubleBackTapDoesNotCloseTheTabs() = runApp {
        onNodeWithText("Товар 1").performClick()
        waitForIdle()

        // Второе нажатие приходит, пока страница ещё уезжает.
        onNodeWithContentDescription("Назад").performTouchInput {
            click()
            advanceEventTime(100)
            click()
        }
        waitForIdle()

        onNode(hasText("Главная") and isSelectable()).assertIsSelected()
    }

    @Test
    fun removedProductSaysItIsGone() = runApp {
        products.details = { Outcome.Failure(AppError.NotFound) }

        onNodeWithText("Товар 1").performClick()
        waitForIdle()

        onNodeWithText("Товар не найден").assertIsDisplayed()
        onAllNodesWithText("Позвонить").assertCountEquals(0)
    }

    @Test
    fun callWriteAndRouteOpenTheRightApps() = runApp {
        onNodeWithText("Товар 1").performClick()
        waitForIdle()

        visible("Позвонить").performClick()
        onNodeWithText("Написать").performClick()
        onNodeWithContentDescription("Маршрут").performClick()

        assertEquals(listOf("tel:+992900000001", "https://t.me/armon", "https://maps.example.test/1"), phone.opened)
        // Маршрут — не контакт: в статистику салона попадают только звонок и сообщение.
        assertEquals(
            listOf<TrackedEvent>(
                TrackedEvent.ProductViewed(1, "product-1", 19),
                TrackedEvent.ContactClicked(ContactType.Phone, 19, 1),
                TrackedEvent.ContactClicked(ContactType.Telegram, 19, 1),
            ),
            tracker.events,
        )
    }

    @Test
    fun screenWithoutInternetReloadsItselfWhenTheInternetIsBack() = runApp {
        connectivity.isOnline.value = false
        products.details = { Outcome.Failure(AppError.Offline) }
        onNodeWithText("Товар 1").performClick()
        waitForIdle()
        onNodeWithText("Нет интернета").assertIsDisplayed()
        onNodeWithText("Нет связи", substring = true).assertIsDisplayed()

        products.details = { Outcome.Success(productDetails(product(1))) }
        connectivity.isOnline.value = true
        waitForIdle()

        onNodeWithText("Нет связи", substring = true).assertDoesNotExist()
        onNodeWithText("Нет интернета").assertDoesNotExist()
        visible("Позвонить").assertIsDisplayed()
    }

    @Test
    fun missingAppIsExplained() = runApp {
        phone.canOpen = false
        onNodeWithText("Товар 1").performClick()
        waitForIdle()

        visible("Позвонить").performClick()
        waitForIdle()

        onNodeWithText("Не удалось открыть: на телефоне нет подходящего приложения.").assertIsDisplayed()
    }

    @Test
    fun allContactsAreListedWhenThereIsNoMessenger() = runApp {
        products.details = { slug ->
            Outcome.Success(
                productDetails(
                    product = product(slug.removePrefix("product-").toLong()).copy(store = ProductStore("armon", "Армон", null)),
                    contacts = listOf(
                        contact(1, ContactType.Phone, "tel:+992900000001"),
                        contact(2, ContactType.Email, "mailto:shop@example.test", label = "Отдел продаж"),
                    ),
                ),
            )
        }
        onNodeWithText("Товар 1").performClick()
        waitForIdle()

        onNodeWithText("Все контакты").performClick()
        waitForIdle()
        onNodeWithText("Контакты «Армон»").assertIsDisplayed()
        onNodeWithText("shop@example.test · Отдел продаж").performClick()

        assertEquals(listOf("mailto:shop@example.test"), phone.opened)
    }

    @Test
    fun skuIsCopiedAndProductShared() = runApp {
        onNodeWithText("Товар 1").performClick()
        waitForIdle()

        scrolledTo("MV994291").performClick()
        waitForIdle()
        onNodeWithText("Артикул скопирован").assertIsDisplayed()

        onNodeWithContentDescription("Поделиться").performClick()

        assertEquals(listOf("MV994291"), phone.copied)
        assertEquals(listOf("Товар 1\nhttps://example.test/product-1"), phone.shared)
    }

    @Test
    fun photoOpensFullScreenAndBackClosesOnlyIt() = runApp {
        onNodeWithText("Товар 1").performClick()
        waitForIdle()

        onNodeWithContentDescription("Фото 1 из 2").performClick()
        waitForIdle()
        onNodeWithContentDescription("Увеличить фото").performClick()
        waitForIdle()
        onNodeWithContentDescription("Уменьшить фото").assertIsDisplayed()

        runOnIdle { back.backCompleted() }
        waitForIdle()

        onNodeWithContentDescription("Уменьшить фото").assertDoesNotExist()
        onNodeWithText("Написать").assertIsDisplayed()
    }

    @Test
    fun heartSavesTheProductToFavorites() = runApp {
        heartOf("Товар 2", "В избранное").performClick()
        heartOf("Товар 1", "В избранное").performClick()
        waitForIdle()
        assertEquals(listOf("product-1", "product-2"), favorites.slugs.value)

        openTab("Избранное")
        onNodeWithText("Избранное · 2").assertIsDisplayed()

        heartOf("Товар 1", "Убрать из избранного").performClick()
        waitForIdle()
        onNodeWithText("Товар 1").assertDoesNotExist()
        onNodeWithText("Избранное · 1").assertIsDisplayed()

        heartOf("Товар 2", "Убрать из избранного").performClick()
        waitForIdle()
        onNodeWithText("Перейти в каталог").performClick()
        waitForIdle()
        onNode(hasText("Каталог") and isSelectable()).assertIsSelected()
    }

    @Test
    fun heartOnTheProductPageIsSeenInTheList() = runApp {
        onNodeWithText("Товар 1").performClick()
        waitForIdle()

        onNodeWithContentDescription("В избранное").performClick()
        runOnIdle { back.backCompleted() }
        waitForIdle()

        heartOf("Товар 1", "Убрать из избранного").assertIsDisplayed()
    }

    @Test
    fun storeOpensFromTheProductPage() = runApp {
        products.details = { slug ->
            Outcome.Success(
                productDetails(
                    product = product(slug.removePrefix("product-").toLong()).copy(store = ProductStore("armon", "Армон", null)),
                ),
            )
        }
        onNodeWithText("Товар 1").performClick()
        waitForIdle()

        scrolledTo("Армон").performClick()
        waitForIdle()

        assertEquals(listOf("armon"), stores.detailRequests)
        assertEquals(ProductFilter(store = "armon"), products.requests.last().first)
        onNodeWithText("Мебель на заказ с 2010 года.").assertIsDisplayed()

        runOnIdle { back.backCompleted() }
        waitForIdle()
        onNodeWithText("Написать").assertIsDisplayed()
    }

    @Test
    fun storesTabFollowsTheCityAndOpensAStore() = runApp {
        onNodeWithContentDescription("Выберите город").performClick()
        onNodeWithText("Худжанд-город").performClick()
        waitForIdle()

        openTab("Магазины")
        onNodeWithText("Салонов: 48").assertIsDisplayed()
        assertEquals(setOf("khujand") to 1, stores.requests.last())

        onNodeWithText("Салон 1").performClick()
        waitForIdle()

        assertEquals(listOf("store-1"), stores.detailRequests)
        onNodeWithText("Армон").assertIsDisplayed()

        // Адреса и контакты — в окне за одной кнопкой, а не на самой странице.
        onNodeWithText("Худжанд").assertDoesNotExist()
        onNodeWithText("Связаться").performClick()
        waitForIdle()
        onNodeWithText("Контакты «Армон»").assertIsDisplayed()
        onNodeWithText("Адреса (2)").assertIsDisplayed()
        onAllNodesWithContentDescription("Маршрут")[1].performClick()

        assertEquals(listOf("https://maps.example.test/2"), phone.opened)
    }

    @Test
    fun searchFindsAsYouTypeAndRemembersTheOpenedQuery() = runApp {
        onNodeWithText("Диван, шкаф-купе, кухня…").performClick()
        waitForIdle()

        onNode(hasSetTextAction() and hasContentDescription("Поиск")).performTextInput("Товар")
        waitUntil(timeoutMillis = 5_000) { products.requests.any { (filter, _) -> filter.query == "Товар" } }
        waitForIdle()

        assertEquals(ProductFilter(query = "Товар"), products.requests.last().first)
        onNodeWithText("Товаров: 60").assertIsDisplayed()

        onNodeWithText("Товар 1").performClick()
        waitForIdle()
        assertEquals(listOf("Товар"), searchHistory.queries.value)
    }

    @Test
    fun categoryFromSearchOpensTheCatalog() = runApp {
        searchHistory.queries.value = listOf("шкаф")
        onNodeWithText("Диван, шкаф-купе, кухня…").performClick()
        waitForIdle()
        onNodeWithText("шкаф").assertIsDisplayed()

        onNodeWithText("Кровати").performClick()
        waitForIdle()

        onNode(hasText("Каталог") and isSelectable()).assertIsSelected()
        assertEquals(ProductFilter(setOf("beds"), sort = ProductSort.Recommended), products.requests.last().first)
    }

    @Test
    fun assistantLinkOpensTheCatalogInTheLinkedCity() = runApp {
        assistant.answer = { Outcome.Success("https://mebelshow.com/katalog/sofas/khujand") }
        openTab("Помощник")

        onNode(hasSetTextAction() and hasContentDescription("Напишите вопрос…")).performTextInput("Есть диваны?")
        onNodeWithContentDescription("Отправить").performClick()
        waitForIdle()

        assertEquals(listOf("Есть диваны?" to emptyList<ChatMessage>()), assistant.questions)
        onNodeWithText("Есть диваны?").assertIsDisplayed()

        // Ссылка подписана названием раздела и города, а не адресом.
        onNodeWithText("Диваны · Худжанд-город").performClick()
        waitForIdle()

        onNode(hasText("Каталог") and isSelectable()).assertIsSelected()
        assertEquals("khujand", cityChoice.slug.value)
        assertEquals(
            ProductFilter(setOf("sofas"), cities = setOf("khujand"), sort = ProductSort.Recommended),
            products.requests.last().first,
        )
    }

    /** Ничего не открывает и не отправляет: только записывает, что попросили. */
    private class FakePhone : PlatformActions {
        val opened = mutableListOf<String>()
        val shared = mutableListOf<String>()
        val copied = mutableListOf<String>()
        var canOpen = true

        override fun open(url: String): Boolean {
            if (canOpen) opened += url
            return canOpen
        }

        override fun share(text: String) {
            shared += text
        }

        override fun copy(text: String) {
            copied += text
        }
    }

    private fun runApp(
        effects: CoroutineContext = EmptyCoroutineContext,
        test: ComposeUiTest.() -> Unit,
    ) = runComposeUiTest(effects) {
        setContent {
            // Стекло здесь не проверяем, а на процессоре оно рисуется очень долго.
            CompositionLocalProvider(
                LocalGlassSupport provides GlassSupport.None,
                LocalNavigationEventDispatcherOwner provides system,
                LocalPlatformActions provides phone,
            ) {
                App()
            }
        }
        waitForIdle()
        test()
    }

    private fun ComposeUiTest.openTab(name: String) {
        onNode(hasText(name) and isSelectable()).performClick()
        waitForIdle()
        onNode(hasText(name) and isSelectable()).assertIsSelected()
    }

    /** Проходит ленту до конца, как покупатель: страницы догружаются по пути. */
    private fun ComposeUiTest.scrollToLastProduct() {
        val grid = onNode(hasScrollToIndexAction() and keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))

        listOf(15, 35, 55, 60).forEach { index ->
            grid.performScrollToIndex(index)
            waitForIdle()
        }
        onNodeWithText("Товар 60").assertIsDisplayed()
    }

    /** «Позвонить» есть и внизу экрана, и у адреса: берём ту кнопку, что видна. */
    /**
     * Окно теста 1024×768, и фото 4:3 занимает его целиком: всё, что ниже, ещё не построено.
     * Сначала докручиваем список до надписи, как сделал бы покупатель.
     */
    private fun ComposeUiTest.scrolledTo(text: String): SemanticsNodeInteraction {
        onNode(hasScrollToNodeAction() and keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .performScrollToNode(hasText(text))
        waitForIdle()

        return onNodeWithText(text)
    }

    private fun ComposeUiTest.visible(text: String): SemanticsNodeInteraction {
        val nodes = onAllNodesWithText(text)

        return List(nodes.fetchSemanticsNodes().size) { nodes[it] }
            .first { node -> runCatching { node.assertIsDisplayed() }.isSuccess }
    }

    /** Сердечко на карточке товара; [label] говорит, отмечен ли он. */
    private fun ComposeUiTest.heartOf(name: String, label: String): SemanticsNodeInteraction =
        onNode(hasContentDescription(label) and hasAnySibling(hasText(name)))

    /** Без запросов ряда скидок на главной. */
    private fun feedRequests() = products.requests.filterNot { (filter, _) -> filter.onlyDiscounted }
}
