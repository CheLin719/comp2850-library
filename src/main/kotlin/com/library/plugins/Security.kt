package com.library.plugins

import com.library.models.UserSession
import io.ktor.server.application.*
import io.ktor.server.sessions.*
import io.ktor.util.*

fun Application.configureSecurity() {
    install(Sessions) {
        cookie<UserSession>("library_session") {
            cookie.path     = "/"
            cookie.maxAgeInSeconds = 60 * 60 * 8   // 8 hours
            cookie.httpOnly = true
            // In production, set cookie.secure = true for HTTPS
            transform(SessionTransportTransformerMessageAuthentication(
                hex("6819b57a326945c1968f45236589")   // change in production!
            ))
        }
    }
}
