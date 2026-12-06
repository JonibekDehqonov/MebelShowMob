package com.mebelshow.feature.product.infrastructure

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Branch
import com.mebelshow.core.domain.Contact
import com.mebelshow.core.domain.ContactType
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Page
import com.mebelshow.core.domain.Discount
import com.mebelshow.core.domain.Price
import com.mebelshow.core.domain.Product
import com.mebelshow.feature.product.domain.ProductDetails
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.feature.product.domain.ProductSort
import com.mebelshow.feature.product.domain.ProductSpec
import com.mebelshow.core.domain.ProductStore
import com.mebelshow.testing.TEST_API_URL
import com.mebelshow.testing.fakeApi
import com.mebelshow.testing.json
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class KtorProductRepositoryTest {
    private val urls = mutableListOf<Url>()

    @Test
    fun productsAreReadPageByPage() = runTest {
        val repository = repository(page(card(store = """{"name":"Армон","slug":"armon"}"""), current = 2, last = 3))

        val result = repository.products(page = 2)

        assertEquals("$TEST_API_URL/catalog/products?page=2", urls.single().toString())
        assertEquals(
            Outcome.Success(
                Page(
                    items = listOf(
                        Product(
                            id = 517,
                            slug = "stol",
                            name = "Стол",
                            price = Price("2 400 с."),
                            imageUrl = "https://mebelshow.com/storage/stol.jpg",
                            store = ProductStore("armon", "Армон", logoUrl = null),
                            city = "Душанбе",
                            showroomCount = 1,
                            shareUrl = "https://mebelshow.com/mahsulot/stol",
                        ),
                    ),
                    nextPage = 3,
                    total = 836,
                ),
            ),
            result,
        )
    }

    @Test
    fun wholeFilterIsSentToTheServer() = runTest {
        repository(page(card())).products(
            ProductFilter(
                categories = setOf("divan", "krovat"),
                cities = setOf("dushanbe"),
                store = "armon",
                minPrice = 100,
                maxPrice = 5000,
                material = "МДФ, ДСП",
                color = "Белый & серый",
                onlyDiscounted = true,
                query = "  стол  ",
                sort = ProductSort.Cheap,
            ),
        )

        val sent = urls.single().parameters
        assertEquals(
            mapOf(
                "categories[]" to listOf("divan", "krovat"),
                "cities[]" to listOf("dushanbe"),
                "store" to listOf("armon"),
                "price_min" to listOf("100"),
                "price_max" to listOf("5000"),
                "material" to listOf("МДФ, ДСП"),
                "color" to listOf("Белый & серый"),
                "discount" to listOf("1"),
                "q" to listOf("стол"),
                "sort" to listOf("cheap"),
                "page" to listOf("1"),
            ),
            sent.names().associateWith { sent.getAll(it) },
        )
    }

    @Test
    fun emptyConditionsAreNotSent() = runTest {
        repository(page(card())).products(ProductFilter(query = "   "))

        assertEquals(setOf("page"), urls.single().parameters.names())
    }

    @Test
    fun everySortIsSentUnderTheServerName() = runTest {
        val repository = repository(page(card()))

        ProductSort.entries.forEach { repository.products(ProductFilter(sort = it)) }

        assertEquals(
            listOf("recommended", "new", "cheap", "expensive", "discount"),
            urls.map { it.parameters["sort"] },
        )
    }

    @Test
    fun oldPriceUsesTheCurrencyOfTheNewOne() = runTest {
        assertEquals(
            Price("3 900 с.", Discount(7, "4 200 с.")),
            price(price = "3900", oldPrice = "4200", text = "3 900 с.", percent = "7"),
        )
        assertEquals(
            Price("11 900 000 soʻm", Discount(5, "12 500 000 soʻm")),
            price(price = "11900000", oldPrice = "12500000.00", text = "11 900 000 soʻm", percent = "5"),
        )
        assertEquals(
            Price("850 с.", Discount(6, "900 с.")),
            price(price = "850", oldPrice = "899.5", text = "850 с.", percent = "6"),
        )
    }

    @Test
    fun oldPriceShowsTheCurrencyCodeWhenTheNewOneHasNoSign() = runTest {
        assertEquals(
            Price("Бесплатно", Discount(100, "4 200 TJS")),
            price(price = "0", oldPrice = "4200", text = "Бесплатно", percent = "100"),
        )
    }

    @Test
    fun negotiablePriceHasNoDiscount() = runTest {
        // Так сервер и отвечает: без новой цены он считает скидку полной.
        assertEquals(
            Price("Договорная"),
            price(price = "null", oldPrice = "4200", text = "Договорная", percent = "100"),
        )
    }

    @Test
    fun discountBelowHalfAPercentIsNotShown() = runTest {
        assertEquals(
            Price("9 990 с."),
            price(price = "9990", oldPrice = "10000", text = "9 990 с.", percent = "0"),
        )
    }

    @Test
    fun productWithoutStoreIsStillShown() = runTest {
        val cards = listOf(card(store = """{"name":null,"slug":null}"""), card(store = "null"))
        val result = repository(page(cards.joinToString())).products() as Outcome.Success

        assertEquals(listOf(null, null), result.value.items.map(Product::store))
    }

    @Test
    fun productPageIsReadWithRelatedProducts() = runTest {
        val repository = repository(
            """
            {"data":${card(
                store = """{"id":19,"name":"Армон","slug":"armon","logo_url":"https://mebelshow.com/logo.jpg",
                    "cover_url":null,"city":"Душанбе","branch_count":1,"url":"https://mebelshow.com/dokon/armon"}""",
                more = """,
                    "sku":"EU915226","description":"Текст","description_html":"<p>Текст</p>",
                    "image_urls":["https://mebelshow.com/1.jpg"],"video_urls":["https://mebelshow.com/1.mp4"],
                    "specs":[{"name":"Материал","value":"МДФ"}],
                    "contacts":[{"id":42,"type":"phone","value":"+000","label":null,"is_primary":true,"url":"tel:+000"}],
                    "showrooms":[{"id":24,"city_id":1,"city":"Душанбе","address":"Рынок","working_hours":null,
                        "latitude":null,"longitude":null,"map_url":"https://maps.example.test","contacts":[]}],
                    "share_image_url":"https://mebelshow.com/kartochka/stol.jpg"""",
            )},
             "related":[${card(id = 518)}]}
            """,
        )

        val details = (repository.product("stol") as Outcome.Success).value

        assertEquals("$TEST_API_URL/catalog/products/stol", urls.single().toString())
        assertEquals(518, details.related.single().id)
        assertEquals(
            ProductDetails(
                product = Product(
                    id = 517,
                    slug = "stol",
                    name = "Стол",
                    price = Price("2 400 с."),
                    imageUrl = "https://mebelshow.com/storage/stol.jpg",
                    store = ProductStore("armon", "Армон", "https://mebelshow.com/logo.jpg"),
                    city = "Душанбе",
                    showroomCount = 1,
                    shareUrl = "https://mebelshow.com/mahsulot/stol",
                ),
                storeId = 19,
                sku = "EU915226",
                descriptionHtml = "<p>Текст</p>",
                imageUrls = listOf("https://mebelshow.com/1.jpg"),
                videoUrls = listOf("https://mebelshow.com/1.mp4"),
                specs = listOf(ProductSpec("Материал", "МДФ")),
                contacts = listOf(Contact(42, ContactType.Phone, "+000", null, isPrimary = true, url = "tel:+000")),
                showrooms = listOf(
                    Branch(
                        id = 24,
                        city = "Душанбе",
                        address = "Рынок",
                        workingHours = null,
                        location = null,
                        mapUrl = "https://maps.example.test",
                        contacts = emptyList(),
                    ),
                ),
                related = details.related,
            ),
            details,
        )
    }

    @Test
    fun slugCannotLeadToAnotherAddress() = runTest {
        repository("{}").product("../stores?q=1")

        assertEquals("/api/v1/catalog/products/..%2Fstores%3Fq=1", urls.single().encodedPath)
    }

    @Test
    fun removedProductIsReportedAsNotFound() = runTest {
        val repository = repository("""{"message":"No query results"}""", HttpStatusCode.NotFound)

        assertEquals(Outcome.Failure(AppError.NotFound), repository.product("removed"))
    }

    private suspend fun price(price: String, oldPrice: String, text: String, percent: String): Price {
        val card = card(price = price, oldPrice = oldPrice, priceText = text, percent = percent)

        return (repository(page(card)).products() as Outcome.Success).value.items.single().price
    }

    private fun repository(answer: String, status: HttpStatusCode = HttpStatusCode.OK) = KtorProductRepository(
        fakeApi { request ->
            urls += request.url
            json(answer, status)
        },
    )

    private fun page(cards: String, current: Int = 1, last: Int = 1) =
        """{"data":[$cards],"links":{"next":null},"meta":{"current_page":$current,"last_page":$last,"total":836}}"""

    /** Карточка в том виде, в котором её присылает сервер. [more] — поля страницы товара. */
    private fun card(
        id: Int = 517,
        price: String = "2400",
        oldPrice: String = "null",
        priceText: String = "2 400 с.",
        percent: String = "null",
        store: String = "null",
        more: String = "",
    ) = """
        {"id":$id,"slug":"stol","name":"Стол","price":$price,"old_price":$oldPrice,"currency":"TJS",
         "formatted_price":"$priceText","discount_percent":$percent,
         "main_image_url":"https://mebelshow.com/storage/stol.jpg","store":$store,"city":"Душанбе",
         "showroom_count":1,"url":"https://mebelshow.com/mahsulot/stol"$more}
    """
}
