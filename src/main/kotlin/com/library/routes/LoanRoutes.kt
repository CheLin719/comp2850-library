package com.library.routes

import com.library.models.UserSession
import com.library.services.LoanService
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

fun Route.loanRoutes() {

    // ── My Loans (requires login) ─────────────────────────────────────────
    get("/my-loans") {
        val session = call.sessions.get<UserSession>()
            ?: return@get call.respondRedirect("/login")

        val activeLoans    = LoanService.activeLoansForUser(session.userId)
        val historicalLoans = LoanService.allLoansForUser(session.userId)
            .filter { it.returnedAt != null }

        val flash   = call.parameters["msg"]
        val msgType = call.parameters["type"] ?: "info"

        call.respondHtml {
            layout("My Loans", session) {
                div("page-content") {
                    flashMessage(flash, msgType)

                    h1 { +"My Loans" }

                    // ── Active Loans ─────────────────────────────────────
                    h2 { +"Currently Borrowed (${activeLoans.size})" }
                    if (activeLoans.isEmpty()) {
                        div("empty-state") {
                            p { +"You have no books on loan." }
                            a(href = "/books", classes = "btn-primary") { +"Browse books" }
                        }
                    } else {
                        div("loans-table-wrapper") {
                            table("loans-table") {
                                thead {
                                    tr {
                                        th { +"Title" }
                                        th { +"Author" }
                                        th { +"Borrowed" }
                                        th { +"Due Date" }
                                        th { +"Action" }
                                    }
                                }
                                tbody {
                                    activeLoans.forEach { loan ->
                                        tr {
                                            td { a(href = "/books/${loan.bookId}") { +loan.bookTitle } }
                                            td { +loan.bookAuthor }
                                            td { +loan.borrowedAt }
                                            td("due-date") { +loan.dueAt }
                                            td {
                                                form(action = "/loans/return", method = FormMethod.post) {
                                                    hiddenInput { name = "loanId"; value = loan.id.toString() }
                                                    button(type = ButtonType.submit, classes = "btn-return") {
                                                        +"Return"
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ── Loan History ─────────────────────────────────────
                    if (historicalLoans.isNotEmpty()) {
                        h2 { +"Loan History (${historicalLoans.size})" }
                        div("loans-table-wrapper") {
                            table("loans-table history") {
                                thead {
                                    tr {
                                        th { +"Title" }
                                        th { +"Author" }
                                        th { +"Borrowed" }
                                        th { +"Returned" }
                                    }
                                }
                                tbody {
                                    historicalLoans.forEach { loan ->
                                        tr {
                                            td { a(href = "/books/${loan.bookId}") { +loan.bookTitle } }
                                            td { +loan.bookAuthor }
                                            td { +loan.borrowedAt }
                                            td { +(loan.returnedAt ?: "–") }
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

    // ── Borrow a Book ─────────────────────────────────────────────────────
    post("/loans/borrow") {
        val session = call.sessions.get<UserSession>()
            ?: return@post call.respondRedirect("/login")

        val params = call.receiveParameters()
        val bookId = params["bookId"]?.toIntOrNull()
            ?: return@post call.respond(HttpStatusCode.BadRequest)

        val (success, message) = LoanService.borrow(session.userId, bookId)
        val type = if (success) "success" else "error"
        call.respondRedirect("/books/$bookId?msg=${URLEncoder.encode(message, "UTF-8")}&type=$type")
    }

    // ── Return a Book ─────────────────────────────────────────────────────
    post("/loans/return") {
        val session = call.sessions.get<UserSession>()
            ?: return@post call.respondRedirect("/login")

        val params = call.receiveParameters()
        val loanId = params["loanId"]?.toIntOrNull()
            ?: return@post call.respond(HttpStatusCode.BadRequest)

        val (success, message) = LoanService.returnBook(session.userId, loanId)
        val type = if (success) "success" else "error"
        call.respondRedirect("/my-loans?msg=${URLEncoder.encode(message, "UTF-8")}&type=$type")
    }
}
