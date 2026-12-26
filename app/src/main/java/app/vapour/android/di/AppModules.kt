package app.vapour.android.di

import android.content.Context
import androidx.room.Room
import app.vapour.android.core.ApiConfig
import app.vapour.android.data.local.DatabaseMigrations
import app.vapour.android.data.local.VapourDatabase
import app.vapour.android.data.local.dao.AnimeDao
import app.vapour.android.data.local.dao.CachedArtworkDao
import app.vapour.android.data.local.dao.ConnectedAccountDao
import app.vapour.android.data.local.dao.EpisodeProgressDao
import app.vapour.android.data.local.dao.FavouriteDao
import app.vapour.android.data.local.dao.LibraryDao
import app.vapour.android.data.local.dao.Phase3Dao
import app.vapour.android.data.local.dao.SyncConflictDao
import app.vapour.android.data.local.dao.SyncHistoryDao
import app.vapour.android.data.local.dao.SyncStateDao
import app.vapour.android.data.local.dao.UserPreferencesDao
import app.vapour.android.data.local.datastore.AndroidKeyStoreTokenCipher
import app.vapour.android.data.local.datastore.DataStoreSessionStore
import app.vapour.android.data.local.datastore.EncryptedTokenVault
import app.vapour.android.data.local.datastore.KeyValueStore
import app.vapour.android.data.local.datastore.OAuthFlowStore
import app.vapour.android.data.local.datastore.TokenCipher
import app.vapour.android.data.local.datastore.TokenVault
import app.vapour.android.data.remote.NetworkJson
import app.vapour.android.data.remote.OAuthTokenApi
import app.vapour.android.data.remote.anilist.AniListApi
import app.vapour.android.data.remote.anilist.AniListRemoteDataSource
import app.vapour.android.data.remote.kitsu.KitsuApi
import app.vapour.android.data.remote.kitsu.KitsuRemoteDataSource
import app.vapour.android.data.remote.mal.MalApi
import app.vapour.android.data.remote.mal.MalRemoteDataSource
import app.vapour.android.data.repository.AnimeRepositoryImpl
import app.vapour.android.data.repository.ArtworkRepositoryImpl
import app.vapour.android.data.repository.AuthRepositoryImpl
import app.vapour.android.data.repository.LibraryRepositoryImpl
import app.vapour.android.data.repository.Phase3RepositoryImpl
import app.vapour.android.data.repository.PreferencesRepositoryImpl
import app.vapour.android.data.repository.SyncRepositoryImpl
import app.vapour.android.domain.artwork.ArtworkResolver
import app.vapour.android.domain.model.Provider
import app.vapour.android.domain.model.RemoteLibraryDataSource
import app.vapour.android.domain.repository.AnimeRepository
import app.vapour.android.domain.repository.ArtworkRepository
import app.vapour.android.domain.repository.AuthRepository
import app.vapour.android.domain.repository.LibraryRepository
import app.vapour.android.domain.repository.Phase3Repository
import app.vapour.android.domain.repository.PreferencesRepository
import app.vapour.android.domain.repository.ProviderDataSource
import app.vapour.android.domain.repository.SyncRepository
import app.vapour.android.domain.sync.SyncPlanner
import app.vapour.android.domain.usecase.AddToLibraryUseCase
import app.vapour.android.domain.usecase.GetHomeFeedUseCase
import app.vapour.android.domain.usecase.ObserveLibraryUseCase
import app.vapour.android.domain.usecase.ResolveArtworkUseCase
import app.vapour.android.domain.usecase.ResolveSyncConflictUseCase
import app.vapour.android.domain.usecase.SearchAnimeUseCase
import app.vapour.android.domain.usecase.SyncProviderUseCase
import app.vapour.android.domain.usecase.UpdateEpisodeProgressUseCase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): VapourDatabase =
        Room.databaseBuilder(context, VapourDatabase::class.java, "vapour.db")
            .addMigrations(*DatabaseMigrations.ALL)
            .build()

    @Provides fun provideAnimeDao(db: VapourDatabase): AnimeDao = db.animeDao()
    @Provides fun provideLibraryDao(db: VapourDatabase): LibraryDao = db.libraryDao()
    @Provides fun provideEpisodeProgressDao(db: VapourDatabase): EpisodeProgressDao = db.episodeProgressDao()
    @Provides fun provideFavouriteDao(db: VapourDatabase): FavouriteDao = db.favouriteDao()
    @Provides fun provideUserPreferencesDao(db: VapourDatabase): UserPreferencesDao = db.userPreferencesDao()
    @Provides fun provideConnectedAccountDao(db: VapourDatabase): ConnectedAccountDao = db.connectedAccountDao()
    @Provides fun provideSyncHistoryDao(db: VapourDatabase): SyncHistoryDao = db.syncHistoryDao()
    @Provides fun provideCachedArtworkDao(db: VapourDatabase): CachedArtworkDao = db.cachedArtworkDao()
    @Provides fun provideSyncStateDao(db: VapourDatabase): SyncStateDao = db.syncStateDao()
    @Provides fun provideSyncConflictDao(db: VapourDatabase): SyncConflictDao = db.syncConflictDao()
    @Provides fun providePhase3Dao(db: VapourDatabase): Phase3Dao = db.phase3Dao()
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.NONE
                },
            )
            .build()

    @Provides
    @Singleton
    internal fun provideAniListApi(client: OkHttpClient): AniListApi =
        Retrofit.Builder()
            .baseUrl(ApiConfig.ANILIST_GRAPHQL_BASE_URL)
            .client(client)
            .addConverterFactory(NetworkJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(AniListApi::class.java)

    @Provides
    @Singleton
    internal fun provideMalApi(client: OkHttpClient): MalApi =
        Retrofit.Builder()
            .baseUrl(ApiConfig.MAL_API_BASE_URL)
            .client(client)
            .addConverterFactory(NetworkJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(MalApi::class.java)

    @Provides
    @Singleton
    internal fun provideKitsuApi(client: OkHttpClient): KitsuApi =
        Retrofit.Builder()
            .baseUrl(ApiConfig.KITSU_BASE_URL)
            .client(client)
            .addConverterFactory(NetworkJson.asConverterFactory("application/vnd.api+json".toMediaType()))
            .build()
            .create(KitsuApi::class.java)

    @Provides
    @Singleton
    internal fun provideOAuthTokenApi(client: OkHttpClient): OAuthTokenApi =
        Retrofit.Builder()
            .baseUrl("https://anilist.co/")
            .client(client)
            .addConverterFactory(NetworkJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(OAuthTokenApi::class.java)

    @Provides
    @Singleton
    fun provideOAuthFlowStore(store: KeyValueStore): OAuthFlowStore = OAuthFlowStore(store)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {
    @Binds @Singleton abstract fun bindKeyValueStore(impl: DataStoreSessionStore): KeyValueStore
    @Binds @Singleton abstract fun bindTokenCipher(impl: AndroidKeyStoreTokenCipher): TokenCipher
    @Binds @Singleton abstract fun bindTokenVault(impl: EncryptedTokenVault): TokenVault

    @Binds @Singleton abstract fun bindAnimeRepository(impl: AnimeRepositoryImpl): AnimeRepository
    @Binds @Singleton abstract fun bindLibraryRepository(impl: LibraryRepositoryImpl): LibraryRepository
    @Binds @Singleton abstract fun bindArtworkRepository(impl: ArtworkRepositoryImpl): ArtworkRepository
    @Binds @Singleton abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository
    @Binds @Singleton abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository
    @Binds @Singleton abstract fun bindSyncRepository(impl: SyncRepositoryImpl): SyncRepository
    @Binds @Singleton abstract fun bindPhase3Repository(impl: Phase3RepositoryImpl): Phase3Repository
}

@Module
@InstallIn(SingletonComponent::class)
object DomainModule {
    @Provides
    @Singleton
    fun provideProviderDataSources(
        anilist: AniListRemoteDataSource,
        mal: MalRemoteDataSource,
        kitsu: KitsuRemoteDataSource,
    ): Map<Provider, @JvmSuppressWildcards ProviderDataSource> = mapOf(
        Provider.ANILIST to anilist,
        Provider.MYANIMELIST to mal,
        Provider.KITSU to kitsu,
    )

    @Provides
    @Singleton
    fun provideRemoteLibraryDataSources(
        anilist: AniListRemoteDataSource,
        mal: MalRemoteDataSource,
        kitsu: KitsuRemoteDataSource,
    ): Map<Provider, @JvmSuppressWildcards RemoteLibraryDataSource> = mapOf(
        Provider.ANILIST to anilist,
        Provider.MYANIMELIST to mal,
        Provider.KITSU to kitsu,
    )
    @Provides @Singleton fun provideArtworkResolver(): ArtworkResolver = ArtworkResolver()
    @Provides @Singleton fun provideSyncPlanner(): SyncPlanner = SyncPlanner()

    @Provides fun provideSearchAnimeUseCase(repo: AnimeRepository) = SearchAnimeUseCase(repo)
    @Provides fun provideGetHomeFeedUseCase(repo: AnimeRepository) = GetHomeFeedUseCase(repo)
    @Provides fun provideObserveLibraryUseCase(repo: LibraryRepository) = ObserveLibraryUseCase(repo)
    @Provides fun provideAddToLibraryUseCase(repo: LibraryRepository) = AddToLibraryUseCase(repo)
    @Provides fun provideUpdateEpisodeProgressUseCase(repo: LibraryRepository) = UpdateEpisodeProgressUseCase(repo)
    @Provides fun provideResolveArtworkUseCase(repo: ArtworkRepository) = ResolveArtworkUseCase(repo)
    @Provides fun provideSyncProviderUseCase(repo: SyncRepository) = SyncProviderUseCase(repo)
    @Provides fun provideResolveSyncConflictUseCase(repo: SyncRepository) = ResolveSyncConflictUseCase(repo)
}
