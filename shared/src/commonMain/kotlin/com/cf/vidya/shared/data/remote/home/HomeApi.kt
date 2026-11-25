package com.cf.vidya.shared.data.remote.home

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.network.apiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.get

class HomeApi (private val client : HttpClient){
    suspend fun getHome(): AppResult<HomeDto> = client.apiCall { get("home") }
}