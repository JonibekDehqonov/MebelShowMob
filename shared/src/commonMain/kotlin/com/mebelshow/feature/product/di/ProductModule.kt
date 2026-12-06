package com.mebelshow.feature.product.di

import com.mebelshow.feature.product.domain.ProductRepository
import com.mebelshow.feature.product.infrastructure.KtorProductRepository
import com.mebelshow.feature.product.presentation.details.ProductViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

internal val productModule = module {
    single<ProductRepository> { KtorProductRepository(get()) }
    viewModel { (slug: String) -> ProductViewModel(slug, get(), get()) }
}
