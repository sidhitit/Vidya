package com.cf.vidya.feature.common

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.cf.vidya.R
import com.cf.vidya.shared.core.AppError

/** The message the user sees for each error type. */
@StringRes
fun AppError.messageRes(): Int = when (this) {
    AppError.Network -> R.string.error_network
    AppError.InvalidOtp -> R.string.error_invalid_otp
    else -> R.string.error_generic
}

/** The backend's own message when it sent one (it's written for users), otherwise ours. */
@Composable
fun AppError.userMessage(): String = if (this is AppError.Api) message else stringResource(messageRes())

/** Same as [userMessage], for places outside Compose such as Toasts. */
fun AppError.userMessage(context: Context): String = if (this is AppError.Api) message else context.getString(messageRes())
