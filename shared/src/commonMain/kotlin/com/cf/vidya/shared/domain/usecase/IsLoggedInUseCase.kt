package com.cf.vidya.shared.domain.usecase

import com.cf.vidya.shared.domain.repository.AuthRepository

/**
 * Whether to open the app at Home (saved session) or Login.
 * Only checks that tokens exist: if the access token has expired, the first API call refreshes it.
 */
class IsLoggedInUseCase(private val repository: AuthRepository) {
    operator fun invoke(): Boolean = repository.isLoggedIn()
}
