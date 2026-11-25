package com.cf.vidya.shared.platform

import android.content.Context
import com.cf.vidya.shared.data.local.AuthTokens
import com.cf.vidya.shared.data.local.TokenStore

// TODO: encrypt before release. These prefs are private to the app and excluded from backups,
//  but not encrypted on disk.
class AndroidTokenStore(context: Context) : TokenStore {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun save(tokens: AuthTokens) {
        prefs.edit()
            .putString(KEY_ACCESS, tokens.accessToken)
            .putString(KEY_REFRESH, tokens.refreshToken)
            .apply()
    }

    override fun get(): AuthTokens? {
        val access = prefs.getString(KEY_ACCESS, null) ?: return null
        val refresh = prefs.getString(KEY_REFRESH, null) ?: return null
        return AuthTokens(access, refresh)
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        /** Also named in the app's backup rules, so tokens never get copied to another device. */
        const val PREFS_NAME = "vidya_session"
        private const val KEY_ACCESS = "access_token"
        private const val KEY_REFRESH = "refresh_token"
    }
}
