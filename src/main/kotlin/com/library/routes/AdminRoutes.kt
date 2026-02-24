package com.library.routes

import com.library.models.BookForm
import com.library.models.UserSession
import com.library.services.BookService
import com.library.services.LoanService
import com.library.services.UserService
import com.library.views.flashMessage
import com.library.views.layout
import io.ktor.http.*
import io.ktor.server.html.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.sessions.*
import kotlinx.html.*
import java.net.URLEncoder

// Helper: checks admin session or returns 403
private suspend fun io.ktor.server.application.ApplicationCall.requireAdmin(): UserSession? {
    val s = sessions.get<UserSession>()
    if (s == null) { respondRedirect("/login"); return null }
    if (!s.isAdmin) { respond(HttpStatusCode.Forbidden); return null }
    return s
}

fun Route.adminRoutes() {

    // ── Admin Dashboard ───────────────────────────────────────────────────
    get("/admin") {
        val session = call.requireAdmin() ?: return@get

        val books       = BookService.allBooks()
        val activeLoans = LoanService.allActiveLoans()
        val users       = UserService.allUsers()

        call.respondHtml {
            layout("Admin Dashboard", session) {
                div("admin-dashboard") {
                    h1 { +"Admin Dashboard" }

                    // Stats row
                    div("admin-stats") {
                        div("stat-card") { span("stat-num") { +"${books.size}" };       span("stat-label") { +"Books" } }
                        div("stat-card") { span("stat-num") { +"${activeLoans.size}" }; span("stat-label") { +"Active Loans" } }
                        div("stat-card") { span("stat-num") { +"${users.size}" };       span("stat-label") { +"Members" } }
                    }

                    div("admin-actions") {
                        a(href = "/admin/books/new", classes = "btn-primary") { +"+ Add Book" }
                        a(href = "/admin/loans",     classes = "btn-outline")  { +"View All Loans" }
                    }

                    // Books table
                    h2 { +"All Books" }
                    table("admin-table") {
                        thead {
                            tr {
                                th { +"Title" }; th { +"Author" }; th { +"ISBN" }
                                th { +"Genre" }; th { +"Avail." }; th { +"Actions" }
                            }
                        }
                        tbody {
                            books.forEach { book ->
                                tr {
                                    td { a(href = "/books/${book.id}") { +book.title } }
                                    td { +book.author }
                                    td { +book.isbn }
                                    td { +book.genre }
                                    td { +"${book.availableCopies}/${book.totalCopies}" }
                                    td("action-cell") {
                                        a(href = "/admin/books/${book.id}/edit", classes = "btn-edit") { +"Edit" }
                                        form(action = "/admin/books/${book.id}/delete", method = FormMethod.post) {
                                            button(type = ButtonType.submit, classes = "btn-delete") {
                                                attributes["onclick"] = "return confirm('Delete this book?')"
                                                +"Delete"
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Add Book ──────────────────────────────────────────────────────────
    get("/admin/books/new") {
        val session = call.requireAdmin() ?: return@get
        call.respondHtml {
            layout("Add Book", session) {
                div("admin-form-page") {
                    h1 { +"Add New Book" }
                    bookForm(null)
                }
            }
        }
    }

    post("/admin/books/new") {
        call.requireAdmin() ?: return@post
        val params = call.receiveParameters()
        val form   = params.toBookForm()

        val errors = form.validate()
        if (errors.isNotEmpty()) {
            call.respondHtml(HttpStatusCode.BadRequest) {
                layout("Add Book", call.sessions.get()) {
                    div("admin-form-page") {
                        flashMessage(errors.joinToString(" "), "error")
                        h1 { +"Add New Book" }
                        bookForm(form)
                    }
                }
            }
            return@post
        }

        val book = BookService.create(form)
        if (book == null) {
            call.respondHtml(HttpStatusCode.Conflict) {
                layout("Add Book", call.sessions.get()) {
                    div("admin-form-page") {
                        flashMessage("A book with ISBN ${form.isbn} already exists.", "error")
                        h1 { +"Add New Book" }
                        bookForm(form)
                    }
                }
            }
            return@post
        }

        call.respondRedirect("/admin?msg=${URLEncoder.encode("Book added successfully!", "UTF-8")}&type=success")
    }

    // ── Edit Book ─────────────────────────────────────────────────────────
    get("/admin/books/{id}/edit") {
        val session = call.requireAdmin() ?: return@get
        val bookId  = call.parameters["id"]?.toIntOrNull() ?: return@get call.respond(HttpStatusCode.NotFound)
        val book    = BookService.findById(bookId) ?: return@get call.respond(HttpStatusCode.NotFound)

        call.respondHtml {
            layout("Edit Book", session) {
                div("admin-form-page") {
                    h1 { +"Edit Book" }
                    bookForm(BookForm(book.isbn, book.title, book.author, book.genre,
                        book.location, book.totalCopies, book.description, book.coverUrl), bookId)
                }
            }
        }
    }

    post("/admin/books/{id}/edit") {
        call.requireAdmin() ?: return@post
        val bookId = call.parameters["id"]?.toIntOrNull() ?: return@post call.respond(HttpStatusCode.NotFound)
        val params = call.receiveParameters()
        val form   = params.toBookForm()

        BookService.update(bookId, form)
        call.respondRedirect("/admin")
    }

    // ── Delete Book ───────────────────────────────────────────────────────
    post("/admin/books/{id}/delete") {
        call.requireAdmin() ?: return@post
        val bookId = call.parameters["id"]?.toIntOrNull() ?: return@post call.respond(HttpStatusCode.NotFound)

        val (ok, msg) = BookService.delete(bookId)
        val type = if (ok) "success" else "error"
        call.respondRedirect("/admin?msg=${URLEncoder.encode(msg, "UTF-8")}&type=$type")
    }

    // ── All Active Loans (admin) ──────────────────────────────────────────
    get("/admin/loans") {
        val session     = call.requireAdmin() ?: return@get
        val activeLoans = LoanService.allActiveLoans()

        call.respondHtml {
            layout("All Active Loans", session) {
                div("page-content") {
                    h1 { +"All Active Loans (${activeLoans.size})" }
                    if (activeLoans.isEmpty()) {
                        div("empty-state") { p { +"No books currently on loan." } }
                    } else {
                        table("admin-table") {
                            thead {
                                tr {
                                    th { +"Book" }; th { +"Borrower" }
                                    th { +"Email" }; th { +"Borrowed" }; th { +"Due" }
                                }
                            }
                            tbody {
                                activeLoans.forEach { (loan, userName, userEmail) ->
                                    tr {
                                        td { a(href = "/books/${loan.bookId}") { +loan.bookTitle } }
                                        td { +userName }
                                        td { +userEmail }
                                        td { +loan.borrowedAt }
                                        td { +loan.dueAt }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Helpers ────────────────────────────────────────────────────────────────

private fun io.ktor.http.Parameters.toBookForm() = BookForm(
    isbn        = get("isbn")?.trim()        ?: "",
    title       = get("title")?.trim()       ?: "",
    author      = get("author")?.trim()      ?: "",
    genre       = get("genre")?.trim()       ?: "",
    location    = get("location")?.trim()    ?: "",
    totalCopies = get("totalCopies")?.toIntOrNull() ?: 1,
    description = get("description")?.trim().takeIf { !it.isNullOrBlank() },
    coverUrl    = get("coverUrl")?.trim().takeIf    { !it.isNullOrBlank() }
)

private fun BookForm.validate(): List<String> = buildList {
    if (isbn.isBlank())     add("ISBN is required.")
    if (title.isBlank())    add("Title is required.")
    if (author.isBlank())   add("Author is required.")
    if (genre.isBlank())    add("Genre is required.")
    if (location.isBlank()) add("Location is required.")
    if (totalCopies < 1)    add("Must have at least 1 copy.")
}

/** Reusable book add/edit form. Pass existingId for edit mode. */
private fun DIV.bookForm(prefill: BookForm?, existingId: Int? = null) {
    val action = if (existingId != null) "/admin/books/$existingId/edit" else "/admin/books/new"

    form(action = action, method = FormMethod.post, classes = "admin-form") {
        div("form-row") {
            div("form-group") {
                label { +"ISBN"; htmlFor = "isbn" }
                input(type = InputType.text, name = "isbn") {
                    id = "isbn"; required = true; value = prefill?.isbn ?: ""
                }
            }
            div("form-group") {
                label { +"Copies"; htmlFor = "totalCopies" }
                input(type = InputType.number, name = "totalCopies") {
                    id = "totalCopies"; required = true; min = "1"
                    value = (prefill?.totalCopies ?: 1).toString()
                }
            }
        }
        div("form-group") {
            label { +"Title"; htmlFor = "title" }
            input(type = InputType.text, name = "title") {
                id = "title"; required = true; value = prefill?.title ?: ""
            }
        }
        div("form-group") {
            label { +"Author"; htmlFor = "author" }
            input(type = InputType.text, name = "author") {
                id = "author"; required = true; value = prefill?.author ?: ""
            }
        }
        div("form-row") {
            div("form-group") {
                label { +"Genre"; htmlFor = "genre" }
                input(type = InputType.text, name = "genre") {
                    id = "genre"; required = true; value = prefill?.genre ?: ""
                    placeholder = "e.g. Fantasy"
                }
            }
            div("form-group") {
                label { +"Shelf Location"; htmlFor = "location" }
                input(type = InputType.text, name = "location") {
                    id = "location"; required = true; value = prefill?.location ?: ""
                    placeholder = "e.g. Shelf A-1"
                }
            }
        }
        div("form-group") {
            label { +"Description (optional)"; htmlFor = "description" }
            textArea(rows = "4") {
                id = "description"; name = "description"
                +(prefill?.description ?: "")
            }
        }
        div("form-group") {
            label { +"Cover Image URL (optional)"; htmlFor = "coverUrl" }
            input(type = InputType.url, name = "coverUrl") {
                id = "coverUrl"; value = prefill?.coverUrl ?: ""
                placeholder = "https://…"
            }
        }
        div("form-actions") {
            button(type = ButtonType.submit, classes = "btn-primary") {
                +(if (existingId != null) "Save Changes" else "Add Book")
            }
            a(href = "/admin", classes = "btn-outline") { +"Cancel" }
        }
    }
}
