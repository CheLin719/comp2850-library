package com.library.routes

import com.library.models.UserSession
import com.library.services.BookService
import com.library.views.layout
import io.ktor.server.html.*
import io.ktor.server.routing.*
import io.ktor.server.sessions.*
import kotlinx.html.*

fun Route.homeRoutes() {
    get("/") {
        val session  = call.sessions.get<UserSession>()
        val allBooks = BookService.allBooks()
        val featured = allBooks.shuffled().take(4)

        call.respondHtml {
            layout("Welcome", session) {
                // Hero banner
                section("hero") {
                    div("hero-text") {
                        h1 { +"Welcome to City Library" }
                        p { +"Explore thousands of books. Borrow anytime, anywhere." }
                        div("hero-actions") {
                            a(href = "/books",    classes = "btn-primary") { +"Browse Books" }
                            if (session == null)
                                a(href = "/register", classes = "btn-outline") { +"Create Account" }
                        }
                    }
                    div("hero-stats") {
                        div("stat-card") {
                            span("stat-num") { +"${allBooks.size}" }
                            span("stat-label") { +"Books" }
                        }
                        div("stat-card") {
                            span("stat-num") { +"${allBooks.sumOf { it.availableCopies }}" }
                            span("stat-label") { +"Available" }
                        }
                        div("stat-card") {
                            span("stat-num") { +"${BookService.genres().size}" }
                            span("stat-label") { +"Genres" }
                        }
                    }
                }

                // Featured books
                section("section") {
                    h2 { +"Featured Books" }
                    div("book-grid") {
                        featured.forEach { book ->
                            div("book-card") {
                                div("book-cover") {
                                    if (!book.coverUrl.isNullOrBlank()) {
                                        img(src = book.coverUrl, alt = book.title)
                                    } else {
                                        div("book-cover-placeholder") { +"📖" }
                                    }
                                    if (book.availableCopies == 0) {
                                        span("badge badge-unavailable") { +"Unavailable" }
                                    } else {
                                        span("badge badge-available") { +"Available" }
                                    }
                                }
                                div("book-info") {
                                    h3 { a(href = "/books/${book.id}") { +book.title } }
                                    p("book-author") { +book.author }
                                    span("genre-tag") { +book.genre }
                                }
                            }
                        }
                    }
                    a(href = "/books", classes = "view-all") { +"View all books →" }
                }

                // Browse by genre
                section("section") {
                    h2 { +"Browse by Genre" }
                    div("genre-grid") {
                        BookService.genres().forEach { genre ->
                            a(href = "/books?genre=${genre.encodeURLPathPart()}", classes = "genre-chip") {
                                +genre
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun String.encodeURLPathPart() = java.net.URLEncoder.encode(this, "UTF-8")
