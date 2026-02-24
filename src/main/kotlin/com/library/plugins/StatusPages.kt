package com.library.plugins

import com.library.models.UserSession
import com.library.views.layout
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.html.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.sessions.*
import kotlinx.html.*

fun Application.configureStatusPages() {
    install(StatusPages) {
        status(HttpStatusCode.NotFound) { call, _ ->
            val session = call.sessions.get<UserSession>()
            call.respondHtml(HttpStatusCode.NotFound) {
                layout("Page Not Found", session) {
                    div("error-page") {
                        h1 { +"404 – Page Not Found" }
                        p { +"The page you are looking for does not exist." }
                        a(href = "/") { +"Return to Home" }
                    }
                }
            }
        }
        status(HttpStatusCode.Forbidden) { call, _ ->
            val session = call.sessions.get<UserSession>()
            call.respondHtml(HttpStatusCode.Forbidden) {
                layout("Access Denied", session) {
                    div("error-page") {
                        h1 { +"403 – Access Denied" }
                        p { +"You do not have permission to view this page." }
                        a(href = "/") { +"Return to Home" }
                    }
                }
            }
        }
        exception<Throwable> { call, cause ->
            call.application.log.error("Unhandled error", cause)
            val session = call.sessions.get<UserSession>()
            call.respondHtml(HttpStatusCode.InternalServerError) {
                layout("Server Error", session) {
                    div("error-page") {
                        h1 { +"500 – Internal Server Error" }
                        p { +"Something went wrong on our end. Please try again." }
                        a(href = "/") { +"Return to Home" }
                    }
                }
            }
        }
    }
}
