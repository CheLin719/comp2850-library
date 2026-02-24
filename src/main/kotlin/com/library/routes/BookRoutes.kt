package com.library.routes

import com.library.models.UserSession
import com.library.services.BookService
import com.library.services.LoanService
import com.library.views.flashMessage
import com.library.views.layout
import io.ktor.http.*
import io.ktor.server.html.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.sessions.*
import kotlinx.html.*
import java.net.URLEncoder

fun Route.bookRoutes() {

    get("/books") {
        val session = call.sessions.get<UserSession>()
        val query   = call.parameters["q"]?.trim()
        val genre   = call.parameters["genre"]?.trim()

        val books = when {
            !query.isNullOrBlank() -> BookService.search(query)
            !genre.isNullOrBlank() -> BookService.booksByGenre(genre)
            else                   -> BookService.allBooks()
        }

        val genres    = BookService.genres()
        val pageTitle = when {
            !query.isNullOrBlank() -> "Search: \"$query\""
            !genre.isNullOrBlank() -> "Genre: $genre"
            else                   -> "Browse Books"
        }

        call.respondHtml {
            layout(pageTitle, session) {
                div("page-header") {
                    h1 { +pageTitle }
                    form(action = "/books/search", method = FormMethod.get, classes = "search-bar") {
                        input(type = InputType.search, name = "q") {
                            value = query ?: ""; placeholder = "Title, author, ISBN…"
                        }
                        button(type = ButtonType.submit, classes = "btn-primary") { +"Search" }
                    }
                    div("genre-filters") {
                        a(href = "/books",
                          classes = if (genre.isNullOrBlank() && query.isNullOrBlank()) "genre-chip active" else "genre-chip"
                        ) { +"All" }
                        genres.forEach { g ->
                            a(href = "/books?genre=${URLEncoder.encode(g, "UTF-8")}",
                              classes = if (g == genre) "genre-chip active" else "genre-chip"
                            ) { +g }
                        }
                    }
                }

                if (books.isEmpty()) {
                    div("empty-state") {
                        p { +"No books found." }
                        if (!query.isNullOrBlank()) a(href = "/books") { +"Clear search" }
                    }
                } else {
                    p("result-count") { +"${books.size} book${if (books.size != 1) "s" else ""} found" }
                    div("book-grid") {
                        books.forEach { book ->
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
                                        span("badge badge-available") { +"${book.availableCopies} available" }
                                    }
                                }
                                div("book-info") {
                                    h3 { a(href = "/books/${book.id}") { +book.title } }
                                    p("book-author") { +book.author }
                                    p("book-location") { +"📍 ${book.location}" }
                                    span("genre-tag") { +book.genre }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    get("/books/search") {
        val q = call.parameters["q"] ?: ""
        call.respondRedirect("/books?q=${URLEncoder.encode(q, "UTF-8")}")
    }

    get("/books/{id}") {
        val session = call.sessions.get<UserSession>()
        val bookId  = call.parameters["id"]?.toIntOrNull()
            ?: return@get call.respond(HttpStatusCode.NotFound)

        val book = BookService.findById(bookId)
            ?: return@get call.respond(HttpStatusCode.NotFound)

        val alreadyBorrowed = session?.let { s ->
            LoanService.activeLoansForUser(s.userId).any { it.bookId == bookId }
        } ?: false

        val flash   = call.parameters["msg"]
        val msgType = call.parameters["type"] ?: "info"

        call.respondHtml {
            layout(book.title, session) {
                div("book-detail") {
                    div("book-detail-cover") {
                        if (!book.coverUrl.isNullOrBlank()) {
                            img(src = book.coverUrl, alt = book.title, classes = "detail-img")
                        } else {
                            div("detail-cover-placeholder") { +"📖" }
                        }
                        div("availability-badge ${if (book.availableCopies > 0) "avail" else "unavail"}") {
                            if (book.availableCopies > 0)
                                +"✓ ${book.availableCopies} of ${book.totalCopies} available"
                            else
                                +"✗ All copies on loan"
                        }
                    }

                    div("book-detail-info") {
                        flashMessage(flash, msgType)
                        span("genre-tag") { +book.genre }
                        h1 { +book.title }
                        h2("book-author-large") { +book.author }

                        dl("book-meta") {
                            dt { +"ISBN" };     dd { +book.isbn }
                            dt { +"Location" }; dd { +"📍 ${book.location}" }
                            dt { +"Copies" };   dd { +"${book.totalCopies} total, ${book.availableCopies} available" }
                        }

                        if (!book.description.isNullOrBlank()) {
                            h3 { +"About this book" }
                            p("book-description") { +book.description }
                        }

                        div("borrow-actions") {
                            when {
                                session == null -> {
                                    p { +"Please "; a(href = "/login") { +"sign in" }; +" to borrow this book." }
                                }
                                alreadyBorrowed -> {
                                    p("already-borrowed") { +"✓ You already have this book on loan." }
                                    a(href = "/my-loans", classes = "btn-outline") { +"View my loans" }
                                }
                                book.availableCopies > 0 -> {
                                    form(action = "/loans/borrow", method = FormMethod.post) {
                                        hiddenInput { name = "bookId"; value = book.id.toString() }
                                        button(type = ButtonType.submit, classes = "btn-primary") {
                                            +"Borrow this book"
                                        }
                                    }
                                }
                                else -> {
                                    button(classes = "btn-disabled") { +"No copies available" }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
