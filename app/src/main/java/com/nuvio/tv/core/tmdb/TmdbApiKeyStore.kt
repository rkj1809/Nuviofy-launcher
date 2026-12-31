package com.nuvio.tv.core.tmdb

import android.content.Context
import android.content.SharedPreferences
import com.nuvio.tv.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Runtime TMDB v3 API key store.
 * Prefers a user-entered key (fed via phone/QR in Settings -> Integrations -> TMDB),
 * falling back to BuildConfig.TMDB_API_KEY when unset so public/keyless APKs work for everyone.
 */
object TmdbApiKeyStore {
    private const val PREFS_NAME = "nuvio_tmdb_user_key"
    private const val KEY_API_KEY = "tmdb_api_key_v3"

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _userKeyFlow = MutableStateFlow("")
    private val _effectiveKeyFlow = MutableStateFlow(BuildConfig.TMDB_API_KEY.trim())

    val keyFlow: StateFlow<String> = _effectiveKeyFlow.asStateFlow()

    val currentKey: String
        get() = _effectiveKeyFlow.value

    val hasUserKey: Boolean
        get() = _userKeyFlow.value.isNotBlank()

    val hasBuiltInKey: Boolean
        get() = BuildConfig.TMDB_API_KEY.isNotBlank()

    val isConfigured: Boolean
        get() = _effectiveKeyFlow.value.isNotBlank()

    fun init(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        val saved = sp.getString(KEY_API_KEY, null).orEmpty().trim()
        _userKeyFlow.value = saved
        _effectiveKeyFlow.value = saved.ifBlank { BuildConfig.TMDB_API_KEY.trim() }
    }

    fun saveUserKey(rawKey: String) {
        val clean = rawKey.trim()
        prefs?.edit()?.putString(KEY_API_KEY, clean)?.apply()
        _userKeyFlow.value = clean
        _effectiveKeyFlow.value = clean.ifBlank { BuildConfig.TMDB_API_KEY.trim() }
    }

    fun clearUserKey() {
        prefs?.edit()?.remove(KEY_API_KEY)?.apply()
        _userKeyFlow.value = ""
        _effectiveKeyFlow.value = BuildConfig.TMDB_API_KEY.trim()
    }
}
