package com.example.newsapp26.push

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.newsapp26.data.auth.TokenProvider
import com.example.newsapp26.data.repo.DeviceRepository
import com.example.newsapp26.di.ApplicationScope
import com.google.firebase.crashlytics.FirebaseCrashlytics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceRegistrar @Inject constructor(
    private val deviceRepository: DeviceRepository,
    private val tokenProvider: TokenProvider,
    private val dataStore: DataStore<Preferences>,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val mutex = Mutex()
    private val pendingToken = MutableStateFlow<String?>(null)

    private val _deviceId = MutableStateFlow<String?>(null)
    val deviceId: StateFlow<String?> = _deviceId.asStateFlow()

    private val keyDeviceId = stringPreferencesKey("device_id")
    private val keyFcmToken = stringPreferencesKey("fcm_token")

    init {
        scope.launch {
            _deviceId.value = dataStore.data.map { it[keyDeviceId] }.first()
            tokenProvider.isSignedIn.collect { signedIn ->
                if (signedIn) {
                    pendingToken.value?.let { register(it) }
                }
            }
        }
    }

    fun onNewToken(token: String) {
        scope.launch {
            if (!tokenProvider.isSignedIn.value) {
                pendingToken.value = token
            } else {
                register(token)
            }
        }
    }

    private suspend fun register(token: String) = mutex.withLock {
        try {
            val storedToken = dataStore.data.map { it[keyFcmToken] }.first()
            val storedDeviceId = dataStore.data.map { it[keyDeviceId] }.first()
            if (storedToken == token && !storedDeviceId.isNullOrBlank()) {
                _deviceId.value = storedDeviceId
                return@withLock
            }
            val device = deviceRepository.register(token)
            dataStore.edit { prefs ->
                prefs[keyFcmToken] = token
                prefs[keyDeviceId] = device.id
            }
            _deviceId.value = device.id
            pendingToken.value = null
            FirebaseCrashlytics.getInstance().setCustomKey("device_id", device.id)
        } catch (e: Exception) {
            FirebaseCrashlytics.getInstance().recordException(e)
            pendingToken.value = token
        }
    }
}
