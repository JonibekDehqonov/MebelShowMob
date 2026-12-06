package com.mebelshow.app.di

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.infrastructure.storage.AppDirectories
import com.mebelshow.feature.catalog.domain.CatalogRepository
import com.mebelshow.feature.catalog.domain.CityChoice
import com.mebelshow.feature.catalog.presentation.city.CityViewModel
import com.mebelshow.feature.catalog.presentation.home.HomeViewModel
import com.mebelshow.feature.catalog.presentation.products.CatalogViewModel
import com.mebelshow.feature.product.domain.ProductRepository
import com.mebelshow.feature.product.presentation.details.ProductViewModel
import com.mebelshow.feature.store.domain.StoreRepository
import com.mebelshow.testing.FakeCatalog
import com.mebelshow.testing.FakeCityChoice
import com.mebelshow.testing.FakeProducts
import com.mebelshow.testing.MainDispatcherTest
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertNotNull

/** Koin собирает зависимости при запуске, а не при компиляции — забытую ловит этот тест. */
class AppModulesTest : MainDispatcherTest() {
    private val directory: File = createTempDirectory("mebelshow-modules").toFile()

    /** Чтобы тест не трогал настройки приложения, запущенного на этом же компьютере. */
    private val testDirectories = module { single { AppDirectories(directory.path, directory.path) } }

    @AfterTest
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun realRepositoriesCanBeCreated() {
        val koin = koinApplication { modules(appModules + testDirectories) }.koin

        assertNotNull(koin.get<CatalogRepository>())
        assertNotNull(koin.get<ProductRepository>())
        assertNotNull(koin.get<StoreRepository>())
        assertNotNull(koin.get<CityChoice>())
    }

    @Test
    fun screensGetTheirWholeDependencyChain() {
        // Вместо сети и файлов — заглушки: экраны сразу начинают загрузку.
        val fakes = module {
            single<CatalogRepository> { FakeCatalog() }
            single<ProductRepository> { FakeProducts { _, _ -> Outcome.Failure(AppError.Offline) } }
            single<CityChoice> { FakeCityChoice() }
        }
        val koin = koinApplication { modules(appModules + testDirectories + fakes) }.koin

        assertNotNull(koin.get<HomeViewModel>())
        assertNotNull(koin.get<CatalogViewModel>())
        assertNotNull(koin.get<CityViewModel>())
        assertNotNull(koin.get<ProductViewModel> { parametersOf("divan") })
    }
}
