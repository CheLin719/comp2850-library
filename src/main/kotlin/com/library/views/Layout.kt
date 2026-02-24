package com.library.views

import com.library.models.UserSession
import kotlinx.html.*

fun HTML.layout(title: String, session: UserSession?, content: DIV.() -> Unit) {
    head {
        meta { charset = "UTF-8" }
        meta { name = "viewport" }
        title { +"$title – City Library" }
        link(rel = "stylesheet", href = "/static/style.css")
    }
    body {
        nav {
            div("nav-brand") { a(href = "/") { span { +"📚" }; +" City Library" } }
            div("nav-links") {
                a(href = "/books") { +"Browse" }
                if (session == null) {
                    a(href = "/login") { +"Sign In" }
                    a(href = "/register") { +"Join" }
                } else {
                    if (session.isAdmin) a(href = "/admin") { +"Admin" }
                    a(href = "/my-loans") { +"My Loans" }
                    a(href = "/account") { +session.userName }
                    a(href = "/logout") { +"Sign Out" }
                }
            }
        }
        div("main-wrapper") { content() }
        footer { p { +"© 2024 City Library" } }
    }
}

fun DIV.flashMessage(msg: String?, type: String = "info") {
    if (msg.isNullOrBlank()) return
    div("flash flash-$type") {
        span { +msg }
        button { onClick = "this.parentElement.remove()"; +"✕" }
    }
}
