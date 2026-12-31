package com.nuvio.tv.core.catalog

import com.nuvio.tv.core.tmdb.TmdbApiKeyStore
import com.nuvio.tv.core.tmdb.TmdbService
import com.nuvio.tv.data.remote.api.TmdbApi
import com.nuvio.tv.data.remote.api.TmdbDiscoverResult
import com.nuvio.tv.domain.model.Addon
import com.nuvio.tv.domain.model.AddonResource
import com.nuvio.tv.domain.model.CatalogDescriptor
import com.nuvio.tv.domain.model.CatalogRow
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.PosterShape
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Curated built-in Home rows for India (Hindi + English + Worldwide by popularity)
 * powered directly by TMDB. Reacts live when a user saves/clears their key via phone in Settings.
 */
@Singleton
class IndiaCatalogProvider @Inject constructor(
    private val tmdbApi: TmdbApi,
    private val tmdbService: TmdbService
) : BuiltInCatalogProvider {

    private val catalogs = listOf(
        CatalogDescriptor(
            type = ContentType.MOVIE,
            id = CAT_IN_MOVIES,
            name = "Popular Movies in India",
            showInHome = true,
            hasExplicitShowInHome = true,
            extraSupported = listOf("skip")
        ),
        CatalogDescriptor(
            type = ContentType.SERIES,
            id = CAT_IN_SERIES,
            name = "Popular OTT Series in India",
            showInHome = true,
            hasExplicitShowInHome = true,
            extraSupported = listOf("skip")
        ),
        CatalogDescriptor(
            type = ContentType.MOVIE,
            id = CAT_HI_MOVIES,
            name = "Popular Hindi Movies",
            showInHome = true,
            hasExplicitShowInHome = true,
            extraSupported = listOf("skip")
        ),
        CatalogDescriptor(
            type = ContentType.MOVIE,
            id = CAT_WW_MOVIES,
            name = "Trending Worldwide",
            showInHome = true,
            hasExplicitShowInHome = true,
            extraSupported = listOf("skip")
        )
    )

    override val addons: Flow<List<Addon>> = TmdbApiKeyStore.keyFlow.map { key ->
        if (key.isBlank()) {
            emptyList()
        } else {
            listOf(
                Addon(
                    id = ADDON_ID,
                    name = "India & Worldwide",
                    version = "1.0.0",
                    description = "Popular movies & OTT series in India across Hindi, English, and worldwide cinema.",
                    logo = null,
                    baseUrl = BASE_URL,
                    catalogs = catalogs,
                    types = listOf(ContentType.MOVIE, ContentType.SERIES),
                    resources = listOf(AddonResource(name = "catalog", types = emptyList(), idPrefixes = null))
                )
            )
        }
    }

    override val defaultFirstRank: Int = 0

    override val defaultFirstKeys: List<String>
        get() = if (TmdbApiKeyStore.currentKey.isBlank()) {
            emptyList()
        } else {
            catalogs.map { BuiltInCatalogs.homeKey(ADDON_ID, it.apiType, it.id) }
        }

    override fun handles(baseUrl: String?): Boolean = baseUrl == BASE_URL

    override fun ownsAddon(addonId: String?): Boolean = addonId == ADDON_ID

    override suspend fun catalog(
        addonBaseUrl: String,
        addonId: String,
        addonName: String,
        catalogId: String,
        catalogName: String,
        type: String,
        skip: Int,
        extraArgs: Map<String, String>,
        posterPattern: String
    ): CatalogRow = withContext(Dispatchers.IO) {
        val apiKey = TmdbApiKeyStore.currentKey
        val contentType = if (type.equals("series", ignoreCase = true)) ContentType.SERIES else ContentType.MOVIE
        val tmdbMediaType = if (contentType == ContentType.SERIES) "tv" else "movie"
        val page = (skip / PAGE_SIZE) + 1

        if (apiKey.isBlank()) {
            return@withContext CatalogRow(
                addonId = addonId,
                addonName = addonName,
                addonBaseUrl = addonBaseUrl,
                catalogId = catalogId,
                catalogName = catalogName,
                type = contentType,
                items = emptyList(),
                hasMore = false
            )
        }

        val response = runCatching {
            when (catalogId) {
                CAT_IN_MOVIES -> tmdbApi.discoverMovies(
                    apiKey = apiKey,
                    language = "en-US",
                    page = page,
                    sortBy = "popularity.desc",
                    voteCountGte = 15,
                    watchRegion = "IN",
                    withWatchMonetizationTypes = "flatrate"
                )
                CAT_IN_SERIES -> tmdbApi.discoverTv(
                    apiKey = apiKey,
                    language = "en-US",
                    page = page,
                    sortBy = "popularity.desc",
                    voteCountGte = 10,
                    watchRegion = "IN",
                    withWatchMonetizationTypes = "flatrate"
                )
                CAT_HI_MOVIES -> tmdbApi.discoverMovies(
                    apiKey = apiKey,
                    language = "en-US",
                    page = page,
                    sortBy = "popularity.desc",
                    voteCountGte = 10,
                    withOriginalLanguage = "hi"
                )
                CAT_WW_MOVIES -> tmdbApi.discoverMovies(
                    apiKey = apiKey,
                    language = "en-US",
                    page = page,
                    sortBy = "popularity.desc",
                    voteCountGte = 200
                )
                else -> null
            }
        }.getOrNull()

        val body = response?.body()
        val rawResults = body?.results.orEmpty().filter { !it.posterPath.isNullOrBlank() }
        val items = coroutineScope {
            rawResults.map { item ->
                async { item.toMetaPreview(contentType, tmdbMediaType, tmdbService) }
            }.awaitAll()
        }
        val totalPages = body?.totalPages ?: 1

        CatalogRow(
            addonId = addonId,
            addonName = addonName,
            addonBaseUrl = addonBaseUrl,
            catalogId = catalogId,
            catalogName = catalogName,
            type = contentType,
            items = items,
            hasMore = page < totalPages,
            currentPage = page - 1,
            supportsSkip = true,
            skipStep = PAGE_SIZE,
            nextSkip = skip + PAGE_SIZE
        )
    }

    private suspend fun TmdbDiscoverResult.toMetaPreview(
        contentType: ContentType,
        tmdbMediaType: String,
        tmdbService: TmdbService
    ): MetaPreview {
        val imdbId = runCatching { tmdbService.tmdbToImdb(id, tmdbMediaType) }.getOrNull()
        val resolvedId = imdbId ?: "tmdb:$id"
        val displayTitle = (title ?: name ?: originalTitle ?: originalName).orEmpty()
        val release = (releaseDate ?: firstAirDate)?.takeIf { it.isNotBlank() }
        val year = release?.take(4)
        val rating = voteAverage?.takeIf { it > 0.0 }?.toFloat()
        val posterUrl = posterPath?.let { "https://image.tmdb.org/t/p/w342$it" }
        val backdropUrl = backdropPath?.let { "https://image.tmdb.org/t/p/w780$it" }

        return MetaPreview(
            id = resolvedId,
            type = contentType,
            name = displayTitle,
            poster = posterUrl,
            posterShape = PosterShape.POSTER,
            background = backdropUrl,
            logo = null,
            description = overview,
            releaseInfo = year,
            imdbRating = rating,
            genres = emptyList(),
            language = originalLanguage,
            released = release,
            country = originCountry?.firstOrNull(),
            imdbId = imdbId,
            landscapePoster = backdropUrl,
            rawPosterUrl = posterUrl
        )
    }

    companion object {
        const val ADDON_ID = "${BuiltInCatalogs.ADDON_ID_PREFIX}india_worldwide"
        const val BASE_URL = "${BuiltInCatalogs.BASE_PREFIX}india_worldwide"
        private const val CAT_IN_MOVIES = "in_popular_movies"
        private const val CAT_IN_SERIES = "in_popular_series"
        private const val CAT_HI_MOVIES = "hi_popular_movies"
        private const val CAT_WW_MOVIES = "ww_trending_movies"
        private const val PAGE_SIZE = 20
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class IndiaCatalogModule {
    @Binds
    @IntoSet
    abstract fun bindIndiaCatalogs(provider: IndiaCatalogProvider): BuiltInCatalogProvider
}
