package com.example.sensus.data.di

import android.content.Context
import com.example.sensus.BuildConfig
import com.example.sensus.data.local.SecurePreferences
import com.example.sensus.data.local.db.DatabaseFactory
import com.example.sensus.data.local.db.SensusDatabase
import com.example.sensus.data.local.db.dao.AiMessageDao
import com.example.sensus.data.local.db.dao.FavoriteDao
import com.example.sensus.data.local.db.dao.OfferDao
import com.example.sensus.data.local.db.dao.PendingSyncDao
import com.example.sensus.data.local.db.dao.UserPreferenceDao
import com.example.sensus.data.local.db.dao.UserSessionDao
import com.example.sensus.data.local.security.DatabaseKeyManager
import com.example.sensus.data.location.AndroidReverseGeocodingRepository
import com.example.sensus.data.location.FusedLocationRepository
import com.example.sensus.data.media.AndroidImageCompressor
import com.example.sensus.data.moderation.ImageModerationService
import com.example.sensus.data.push.NotificationsInstallationStore
import com.example.sensus.data.push.deleteFirebasePushToken
import com.example.sensus.data.remote.NetworkClient
import com.example.sensus.data.remote.api.AiChatApiService
import com.example.sensus.data.repository.AiChatRepositoryImpl
import com.example.sensus.data.repository.FavoritesRepositoryImpl
import com.example.sensus.data.repository.FriendsRepositoryImpl
import com.example.sensus.data.repository.LocalSessionWipe
import com.example.sensus.data.repository.MapPreferencesRepositoryImpl
import com.example.sensus.data.repository.MediaRepositoryImpl
import com.example.sensus.data.repository.RetrofitAuthRepository
import com.example.sensus.data.repository.RetrofitMerchantRepository
import com.example.sensus.data.repository.RetrofitProfileRepository
import com.example.sensus.data.repository.SavedOffersRepositoryImpl
import com.example.sensus.data.repository.SessionRepositoryImpl
import com.example.sensus.data.security.AndroidDeviceIntegrityChecker
import com.example.sensus.domain.media.ImageCompressor
import com.example.sensus.domain.repository.AiChatRepository
import com.example.sensus.domain.repository.AuthRepository
import com.example.sensus.domain.repository.FavoritesRepository
import com.example.sensus.domain.repository.FriendsRepository
import com.example.sensus.domain.repository.LocationRepository
import com.example.sensus.domain.repository.MapPreferencesRepository
import com.example.sensus.domain.repository.MediaRepository
import com.example.sensus.domain.repository.MerchantRepository
import com.example.sensus.domain.repository.NotificationsLocalStore
import com.example.sensus.domain.repository.ProfileRepository
import com.example.sensus.domain.repository.ReverseGeocodingRepository
import com.example.sensus.domain.repository.SavedOffersRepository
import com.example.sensus.domain.repository.SessionRepository
import com.example.sensus.domain.security.DeviceIntegrityChecker
import com.example.sensus.domain.usecase.ActivateMerchantUseCase
import com.example.sensus.domain.usecase.DeleteAccountUseCase
import com.example.sensus.domain.usecase.GetMyMerchantUseCase
import com.example.sensus.domain.usecase.GetNearbyMerchantsUseCase
import com.example.sensus.domain.usecase.GetPreferredMapLayerUseCase
import com.example.sensus.domain.usecase.GetUserLocationUseCase
import com.example.sensus.domain.usecase.LoadAiConversationUseCase
import com.example.sensus.domain.usecase.LoginUseCase
import com.example.sensus.domain.usecase.LogoutUseCase
import com.example.sensus.domain.usecase.RegisterUseCase
import com.example.sensus.domain.usecase.RequestPasswordResetUseCase
import com.example.sensus.domain.usecase.ResetPasswordUseCase
import com.example.sensus.domain.usecase.ResolveAddressFromCoordinatesUseCase
import com.example.sensus.domain.usecase.SavePreferredMapLayerUseCase
import com.example.sensus.domain.usecase.SendSensiMessageUseCase
import com.example.sensus.domain.usecase.StartGuestSessionUseCase
import com.example.sensus.domain.usecase.UpdateMerchantProfileUseCase
import com.example.sensus.domain.usecase.UpdateProfileUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SensusContainer(
    context: Context,
    baseUrl: String = NetworkClient.DEFAULT_BASE_URL
) {
    private val containerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    init {
        // Purga el almacén legacy sin cifrar si existiera de instalaciones anteriores.
        runCatching { context.applicationContext.deleteSharedPreferences("sensus_auth_prefs") }
    }

    val deviceIntegrityChecker: DeviceIntegrityChecker by lazy {
        AndroidDeviceIntegrityChecker(context.applicationContext, BuildConfig.DEBUG)
    }

    val securePreferences: SecurePreferences by lazy {
        SecurePreferences(context.applicationContext)
    }

    val databaseKeyManager: DatabaseKeyManager by lazy {
        DatabaseKeyManager(securePreferences)
    }

    val database: SensusDatabase by lazy {
        DatabaseFactory.create(context.applicationContext, databaseKeyManager)
    }

    val offerDao: OfferDao by lazy { database.offerDao() }
    val userSessionDao: UserSessionDao by lazy { database.userSessionDao() }
    val pendingSyncDao: PendingSyncDao by lazy { database.pendingSyncDao() }
    val userPreferenceDao: UserPreferenceDao by lazy { database.userPreferenceDao() }
    val aiMessageDao: AiMessageDao by lazy { database.aiMessageDao() }
    val favoriteDao: FavoriteDao by lazy { database.favoriteDao() }

    val networkClient: NetworkClient by lazy {
        NetworkClient(
            securePreferences = securePreferences,
            baseUrl = baseUrl,
            onUnauthorized = {
                containerScope.launch {
                    sessionRepository.clearLocalSession()
                }
            }
        )
    }

    val sessionRepository: SessionRepository by lazy {
        SessionRepositoryImpl(
            securePreferences = securePreferences,
            userSessionDao = { userSessionDao },
            pendingSyncDao = { pendingSyncDao },
            offerDao = { offerDao },
            authApiService = networkClient.authApi,
            favoriteDao = { favoriteDao }
        ).apply {
            localWipe = LocalSessionWipe(
                clearAllLocalTables = { database.clearAllTables() },
                deletePushToken = { deleteFirebasePushToken(context.applicationContext) }
            )
        }
    }

    val favoritesRepository: FavoritesRepository by lazy {
        FavoritesRepositoryImpl(
            api = networkClient.favoritesApi,
            favoriteDao = { favoriteDao },
            sessionRepository = sessionRepository
        )
    }

    private fun notifySessionUpdated() {
        (sessionRepository as? SessionRepositoryImpl)?.refreshSync()
    }

    val authRepository: AuthRepository by lazy {
        RetrofitAuthRepository(
            authApi = networkClient.authApi,
            securePreferences = securePreferences,
            onSessionUpdated = { notifySessionUpdated() }
        )
    }

    val moderationService: ImageModerationService by lazy {
        ImageModerationService(networkClient.mediaApi)
    }

    val profileRepository: ProfileRepository by lazy {
        RetrofitProfileRepository(
            profileApi = networkClient.profileApi,
            moderationService = moderationService,
            securePreferences = securePreferences,
            onSessionUpdated = { notifySessionUpdated() },
            mediaUploadApi = networkClient.mediaUploadApi
        )
    }

    val merchantRepository: MerchantRepository by lazy {
        RetrofitMerchantRepository(
            merchantApi = networkClient.merchantApi,
            securePreferences = securePreferences,
            onSessionUpdated = { notifySessionUpdated() }
        )
    }

    val mediaRepository: MediaRepository by lazy {
        MediaRepositoryImpl(
            mediaApi = networkClient.mediaUploadApi
        )
    }

    val imageCompressor: ImageCompressor by lazy { AndroidImageCompressor() }

    val locationRepository: LocationRepository by lazy {
        FusedLocationRepository(context.applicationContext)
    }

    val reverseGeocodingRepository: ReverseGeocodingRepository by lazy {
        AndroidReverseGeocodingRepository(context.applicationContext)
    }

    val mapPreferencesRepository: MapPreferencesRepository by lazy {
        MapPreferencesRepositoryImpl({ userPreferenceDao })
    }

    val savedOffersRepository: SavedOffersRepository by lazy {
        SavedOffersRepositoryImpl(
            userPreferenceDao = userPreferenceDao,
            sessionRepository = sessionRepository,
            savedOffersApi = { networkClient.savedOffersApi }
        )
    }

    val friendsRepository: FriendsRepository by lazy {
        FriendsRepositoryImpl(
            userPreferenceDao = userPreferenceDao,
            sessionRepository = sessionRepository,
            friendsApi = networkClient.friendsApi
        )
    }

    // Sprint 1 Use Cases
    val loginUseCase by lazy { LoginUseCase(authRepository) }

    // FT-39: datos de push por instalación (UUID estable); sobreviven al cierre de sesión.
    val notificationsLocalStore: NotificationsLocalStore by lazy { NotificationsInstallationStore(context.applicationContext) }

    val logoutUseCase by lazy {
        LogoutUseCase(
            authRepository = authRepository,
            sessionRepository = sessionRepository,
            pushDeviceId = { notificationsLocalStore.installationId() },
            onLoggedOut = { notificationsLocalStore.clearUserScoped() }
        )
    }
    val registerUseCase by lazy { RegisterUseCase(authRepository) }
    val requestPasswordResetUseCase by lazy { RequestPasswordResetUseCase(authRepository) }
    val resetPasswordUseCase by lazy { ResetPasswordUseCase(authRepository) }
    val startGuestSessionUseCase by lazy { StartGuestSessionUseCase(authRepository, sessionRepository) }
    val deleteAccountUseCase by lazy { DeleteAccountUseCase(authRepository, sessionRepository, deviceIntegrityChecker) }
    val updateProfileUseCase by lazy { UpdateProfileUseCase(profileRepository) }
    val activateMerchantUseCase by lazy { ActivateMerchantUseCase(merchantRepository) }
    val getMyMerchantUseCase by lazy { GetMyMerchantUseCase(merchantRepository) }
    val getNearbyMerchantsUseCase by lazy { GetNearbyMerchantsUseCase(merchantRepository) }
    val updateMerchantProfileUseCase by lazy { UpdateMerchantProfileUseCase(merchantRepository) }
    val getUserLocationUseCase by lazy { GetUserLocationUseCase(locationRepository) }
    val resolveAddressFromCoordinatesUseCase by lazy {
        ResolveAddressFromCoordinatesUseCase(reverseGeocodingRepository)
    }
    val getPreferredMapLayerUseCase by lazy { GetPreferredMapLayerUseCase(mapPreferencesRepository) }
    val savePreferredMapLayerUseCase by lazy { SavePreferredMapLayerUseCase(mapPreferencesRepository) }

    // Sensi IA (FT-24)
    val aiChatApi: AiChatApiService by lazy { networkClient.aiChatApi }
    val aiChatRepository: AiChatRepository by lazy {
        AiChatRepositoryImpl(
            api = aiChatApi,
            dao = aiMessageDao,
            sessionRepository = sessionRepository
        )
    }
    val sendSensiMessageUseCase by lazy {
        SendSensiMessageUseCase(aiChatRepository, sessionRepository)
    }
    val loadAiConversationUseCase by lazy {
        LoadAiConversationUseCase(aiChatRepository, sessionRepository)
    }

    companion object {
        @Volatile
        private var instance: SensusContainer? = null

        fun getInstance(context: Context): SensusContainer {
            return instance ?: synchronized(this) {
                instance ?: SensusContainer(context).also { instance = it }
            }
        }
    }
}
