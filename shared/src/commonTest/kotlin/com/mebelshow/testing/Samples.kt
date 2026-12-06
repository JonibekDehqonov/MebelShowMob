package com.mebelshow.testing

import com.mebelshow.core.domain.Branch
import com.mebelshow.core.domain.Contact
import com.mebelshow.core.domain.ContactType
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Page
import com.mebelshow.feature.catalog.domain.Category
import com.mebelshow.feature.catalog.domain.City
import com.mebelshow.core.domain.Discount
import com.mebelshow.core.domain.Price
import com.mebelshow.core.domain.Product
import com.mebelshow.feature.product.domain.ProductDetails
import com.mebelshow.feature.product.domain.ProductSpec
import com.mebelshow.core.domain.ProductStore
import com.mebelshow.feature.store.domain.Store
import com.mebelshow.feature.store.domain.StoreDetails

/** slug и id совпадают, чтобы в тестах их было легко сопоставить. */
internal fun category(slug: String, id: Long = slug.hashCode().toLong(), parentId: Long? = null, name: String = slug) =
    Category(id, name, slug, parentId, imageUrl = null, icon = null)

internal fun city(slug: String, name: String = slug) = City(slug.hashCode().toLong(), name, slug)

internal fun product(
    id: Long,
    name: String = "Товар $id",
    price: String = "4 800 с.",
    discount: Discount? = null,
    city: String? = "Душанбе",
) = Product(
    id = id,
    slug = "product-$id",
    name = name,
    price = Price(price, discount),
    imageUrl = null,
    store = null,
    city = city,
    showroomCount = 1,
    shareUrl = "https://example.test/product-$id",
)

internal fun contact(id: Long, type: ContactType, url: String, isPrimary: Boolean = false, label: String? = null) =
    Contact(id, type, value = url.substringAfter(':').removePrefix("//"), label = label, isPrimary = isPrimary, url = url)

internal fun branch(
    id: Long,
    city: String? = "Душанбе",
    address: String = "ул. Рудаки, $id",
    contacts: List<Contact> = emptyList(),
    mapUrl: String? = "https://maps.example.test/$id",
    workingHours: String? = "09:00–19:00",
) = Branch(id, city, address, workingHours, location = null, mapUrl = mapUrl, contacts = contacts)

/** Страница товара со всем, что бывает: фото, видео, характеристики, описание, адрес, контакты. */
internal fun productDetails(
    product: Product = product(1, "Угловой диван «Милан»", "4 800 с.", Discount(20, "6 000 с.")).copy(
        store = ProductStore("armon", "Армон Мебел", logoUrl = null),
    ),
    images: List<String> = listOf("https://example.test/1.jpg", "https://example.test/2.jpg"),
    videos: List<String> = emptyList(),
    specs: List<ProductSpec> = listOf(ProductSpec("Материал", "Велюр"), ProductSpec("Размеры", "280 × 180 см")),
    descriptionHtml: String? = "<p>Раскладной, с ящиком для белья.</p><ul><li>Доставка по городу</li><li>Сборка</li></ul>",
    contacts: List<Contact> = listOf(
        contact(1, ContactType.Phone, "tel:+992900000001", isPrimary = true),
        contact(2, ContactType.Telegram, "https://t.me/armon"),
        contact(3, ContactType.Instagram, "https://instagram.com/armon"),
    ),
    showrooms: List<Branch> = listOf(branch(1)),
    related: List<Product> = listOf(product(2, "Кресло"), product(3, "Пуф")),
) = ProductDetails(
    product = product,
    storeId = 19,
    sku = "MV994291",
    descriptionHtml = descriptionHtml,
    imageUrls = images,
    videoUrls = videos,
    specs = specs,
    contacts = contacts,
    showrooms = showrooms,
    related = related,
)

/** Страница каталога: на каждой по [size] товаров, номера идут подряд. */
internal fun productPage(page: Int, lastPage: Int, size: Int = 20): Outcome<Page<Product>> = Outcome.Success(
    Page(
        items = List(size) { product(id = (page - 1L) * size + it + 1) },
        nextPage = if (page < lastPage) page + 1 else null,
        total = lastPage * size,
    ),
)

internal fun store(id: Long, name: String = "Салон $id", city: String? = "Душанбе") = Store(
    id = id,
    slug = "store-$id",
    name = name,
    logoUrl = null,
    coverUrl = null,
    city = city,
    branchCount = 2,
    productsCount = 40,
    shareUrl = "https://example.test/stores/store-$id",
)

internal fun storeDetails(
    store: Store = store(1, "Армон"),
    description: String? = "Мебель на заказ с 2010 года.",
    branches: List<Branch> = listOf(branch(1), branch(2, city = "Худжанд")),
    contacts: List<Contact> = listOf(
        contact(1, ContactType.Phone, "tel:+992900000001", isPrimary = true),
        contact(2, ContactType.Telegram, "https://t.me/armon"),
    ),
) = StoreDetails(store, description, branches, contacts)

/** Страница салонов: на каждой по [size], номера идут подряд. */
internal fun storePage(page: Int, lastPage: Int, size: Int = 24): Outcome<Page<Store>> = Outcome.Success(
    Page(
        items = List(size) { store(id = (page - 1L) * size + it + 1) },
        nextPage = if (page < lastPage) page + 1 else null,
        total = lastPage * size,
    ),
)
