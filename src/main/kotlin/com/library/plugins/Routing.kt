package com.library.plugins

import com.library.routes.*
import io.ktor.server.application.*
import io.ktor.server.http.content.*
import io.ktor.server.routing.*

fun Application.configureRouting() {
    routing {
        staticResources("/static", "static")

        homeRoutes()
        authRoutes()
        bookRoutes()
        loanRoutes()
        adminRoutes()
        accountRoutes()
    }
}

fun Application.configureTemplating() {
    // Ktor's kotlinx.html builder needs no extra plugin installation
}
