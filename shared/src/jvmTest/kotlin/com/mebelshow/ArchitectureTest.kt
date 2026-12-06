package com.mebelshow

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val ROOT = "com.mebelshow."
private const val RESOURCES = "com.mebelshow.resources."

/** Какие слои видит слой. design есть только в core, di связывает остальные. */
private val VisibleLayers = mapOf(
    "domain" to setOf("domain"),
    "application" to setOf("domain", "application"),
    "infrastructure" to setOf("domain", "infrastructure"),
    "design" to setOf("domain", "design"),
    "presentation" to setOf("domain", "application", "design", "presentation"),
    "di" to setOf("domain", "application", "infrastructure", "presentation", "di"),
)

private val FeatureLayers = VisibleLayers.keys - "design"
private val CoreLayers = setOf("domain", "infrastructure", "design", "presentation")

/** Внутренним слоям из библиотек можно только это. */
private val PureKotlin = listOf("kotlin.", "kotlinx.coroutines.")

/** Остальным слоям библиотеки нужны, поэтому для них перечислено только запрещённое. */
private val ForbiddenLibraries = mapOf(
    "infrastructure" to listOf("androidx.compose.", "org.jetbrains.compose.", RESOURCES),
    "design" to listOf("io.ktor."),
    "presentation" to listOf("io.ktor."),
)

/**
 * Границы частей приложения. Все они лежат в одном модуле, компилятор их
 * не разделяет — это делает тест.
 *
 * - Слои: presentation → application → domain ← infrastructure.
 * - app видит все функции, функции — только core, core — только себя.
 * - Из чужой функции можно взять лишь её domain.
 */
class ArchitectureTest {
    @Test
    fun everyFileLiesInAKnownLayer() {
        val misplaced = sources().filter { placeOf(it.packageName + ".") == null }.map { it.path }

        assertEquals(emptyList(), misplaced)
    }

    @Test
    fun packageMatchesFolder() {
        // Границы проверяются по пакету: он не должен расходиться с папкой.
        val mismatched = sources().filter { it.packageName != it.folderPackage }.map { it.path }

        assertEquals(emptyList(), mismatched)
    }

    @Test
    fun importsRespectBoundaries() {
        val violations = sources().flatMap { source ->
            source.imports
                .filterNot { isAllowed(source.packageName, it) }
                .map { "${source.path} → $it" }
        }

        assertEquals(emptyList(), violations)
    }

    /** Пока функция одна, и часть правил на настоящем коде не срабатывает — проверяем их на примерах. */
    @Test
    fun rulesAllowWhatTheyShould() {
        listOf(
            "feature.catalog.presentation" to "${ROOT}feature.catalog.application.GetTopCategoriesUseCase",
            "feature.catalog.presentation" to "${ROOT}core.design.theme.AppTheme",
            "feature.catalog.presentation" to "${RESOURCES}Res",
            "feature.catalog.infrastructure" to "${ROOT}core.infrastructure.network.apiCall",
            "feature.catalog.di" to "${ROOT}feature.catalog.infrastructure.KtorCatalogRepository",
            "feature.favorites.domain" to "${ROOT}feature.product.domain.Product",
            "core.design.components" to "${ROOT}core.domain.AppError",
            "app.main" to "${ROOT}feature.catalog.presentation.home.HomeScreen",
            "app.di" to "${ROOT}feature.catalog.di.catalogModule",
            "app.di" to "${ROOT}core.infrastructure.network.createHttpClient",
        ).forEach { (from, import) ->
            assertTrue(isAllowed(ROOT + from, import), "Должно быть можно: $from → $import")
        }
    }

    @Test
    fun rulesForbidWhatTheyShould() {
        listOf(
            // Слои
            "feature.catalog.domain" to "${ROOT}feature.catalog.application.GetTopCategoriesUseCase",
            "feature.catalog.domain" to "io.ktor.client.HttpClient",
            "feature.catalog.domain" to "${RESOURCES}Res",
            "feature.catalog.application" to "${ROOT}feature.catalog.infrastructure.KtorCatalogRepository",
            "feature.catalog.infrastructure" to "${ROOT}feature.catalog.presentation.home.HomeViewModel",
            "feature.catalog.infrastructure" to "androidx.compose.runtime.Composable",
            "feature.catalog.presentation" to "${ROOT}feature.catalog.infrastructure.KtorCatalogRepository",
            "feature.catalog.presentation" to "${ROOT}feature.catalog.di.catalogModule",
            "feature.catalog.presentation" to "${ROOT}core.infrastructure.network.apiCall",
            "feature.catalog.presentation" to "io.ktor.client.HttpClient",
            // Чужая функция
            "feature.favorites.presentation" to "${ROOT}feature.product.presentation.ProductScreen",
            "feature.favorites.application" to "${ROOT}feature.product.application.GetProductUseCase",
            "feature.favorites.infrastructure" to "${ROOT}feature.product.infrastructure.ProductDto",
            "feature.favorites.di" to "${ROOT}feature.product.di.productModule",
            // core и функции не знают о том, кто их использует
            "core.presentation" to "${ROOT}feature.catalog.domain.Category",
            "core.design.components" to "${ROOT}app.main.MainTab",
            "feature.catalog.presentation" to "${ROOT}app.main.MainTab",
            // app собирает готовые экраны и модули, но не лезет внутрь функций
            "app.main" to "${ROOT}core.infrastructure.network.apiCall",
            "app.main" to "${ROOT}feature.catalog.application.GetTopCategoriesUseCase",
            "app.di" to "${ROOT}feature.catalog.infrastructure.KtorCatalogRepository",
            // Неизвестное место
            "app.main" to "${ROOT}utils.Helper",
            "feature.catalog.presentation" to "${ROOT}feature.catalog.utils.Helper",
        ).forEach { (from, import) ->
            assertFalse(isAllowed(ROOT + from, import), "Должно быть нельзя: $from → $import")
        }
    }

    /** Часть приложения: app, core или одна из функций (feature.catalog) — и слой внутри неё. */
    private data class Place(val area: String, val layer: String) {
        val isFeature get() = area.startsWith("feature.")
    }

    private class Source(val path: String, val folderPackage: String, lines: List<String>) {
        val packageName = lines.first { it.startsWith("package ") }.removePrefix("package ").trim()
        val imports = lines.filter { it.startsWith("import ") }.map { it.removePrefix("import ").trim() }
    }

    private fun isAllowed(fromPackage: String, import: String): Boolean {
        val from = placeOf("$fromPackage.") ?: return false

        if (!import.startsWith(ROOT) || import.startsWith(RESOURCES)) {
            return isLibraryAllowed(from.layer, import)
        }

        val to = placeOf(import) ?: return false

        return isAreaVisible(from, to) && to.layer in VisibleLayers.getValue(from.layer)
    }

    private fun isLibraryAllowed(layer: String, import: String): Boolean = when (layer) {
        "domain", "application" -> PureKotlin.any(import::startsWith)
        else -> ForbiddenLibraries[layer].orEmpty().none(import::startsWith)
    }

    private fun isAreaVisible(from: Place, to: Place): Boolean = when {
        from.area == to.area || to.area == "core" -> true
        !to.isFeature -> false
        from.area == "app" -> to.layer == "presentation" || to.layer == "di"
        from.isFeature -> to.layer == "domain"
        else -> false
    }

    /** Место по полному имени с точкой после пакета. null — такого места в приложении нет. */
    private fun placeOf(name: String): Place? {
        val parts = name.removePrefix(ROOT).split('.')

        return when (parts[0]) {
            // В app слоёв нет: это корневые экраны и сборка зависимостей.
            "app" -> Place("app", if (parts[1] == "di") "di" else "presentation")
            "core" -> Place("core", parts[1]).takeIf { it.layer in CoreLayers }
            "feature" -> parts.getOrNull(2)?.let { Place("feature.${parts[1]}", it) }?.takeIf { it.layer in FeatureLayers }
            else -> null
        }
    }

    /** Все основные наборы исходников: common, android, ios, jvm. */
    private fun sources(): List<Source> {
        val sourceSets = File("src").listFiles().orEmpty().filter { it.name.endsWith("Main") }
        val sources = sourceSets.flatMap { sourceSet ->
            val kotlin = File(sourceSet, "kotlin")

            kotlin.walkTopDown().filter { it.extension == "kt" }.map { file ->
                val folder = file.parentFile.relativeTo(kotlin).invariantSeparatorsPath

                Source(file.path, folder.replace('/', '.'), file.readLines())
            }
        }

        // Если папки переименуют, проверка не должна молча стать пустой.
        listOf("app", "core", "feature").forEach { area ->
            assertTrue(sources.any { it.packageName.startsWith(ROOT + area) }, "В $area не найдено ни одного файла")
        }

        return sources
    }
}
