package com.cf.vidya.shared.data.repository

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.map
import com.cf.vidya.shared.data.remote.me.MeApi
import com.cf.vidya.shared.domain.model.UserProfile
import com.cf.vidya.shared.domain.repository.ProfileRepository

/** The Profile card from GET /me. */
class RemoteProfileRepository(private val api: MeApi) : ProfileRepository {

    override suspend fun getProfile(): AppResult<UserProfile> =
        api.getMe().map { me -> UserProfile(id = me.id, isPremium = me.access.hasAccess) }
}
