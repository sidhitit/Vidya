package com.cf.vidya.shared.core.network

object ApiConfig {
    // TODO: replace with the HTTPS domain when it's ready. This is the only line to change
    //  (and delete app/src/debug/res/xml/network_security_config.xml at the same time).
    const val BASE_URL = "http://13.233.137.242:3001"
    const val API_PATH = "/api/v1/"

    // TODO: unconfirmed. The backend sends relative image paths and /media/<path> returns 404 for now.
    //  Ask the backend team for the real image host (likely a CDN) and change only this line.
    const val MEDIA_BASE_URL = "$BASE_URL/media/"
}

/**
 * Turns an image path from the API into a full URL.
 * Paths come in mixed shapes ("/thumbs/a.jpg", "g.png"), and may already be full URLs.
 */
fun mediaUrl(path: String?): String? = path
    ?.takeIf { it.isNotBlank() }
    ?.let { if (it.startsWith("http://") || it.startsWith("https://")) it else ApiConfig.MEDIA_BASE_URL + it.trimStart('/') }
