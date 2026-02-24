package com.library.routes

import com.library.models.UserSession
import com.library.services.UserService
import com.library.views.flashMessage
import com.library.views.layout
import io.ktor.server.html.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.sessions.*
import kotlinx.html.*
import java.net.URLEncoder

fun Route.accountRoutes() {

    get("/account") {
        val session = call.sessions.get<UserSession>()
            ?: return@get call.respondRedirect("/login")

        val user  = UserService.findById(session.userId) ?: return@get call.respondRedirect("/logout")
        val flash = call.parameters["msg"]
        val type  = call.parameters["type"] ?: "info"

        call.respondHtml {
            layout("My Account", session) {
                div("page-content account-page") {
                    flashMessage(flash, type)
                    h1 { +"My Account" }

                    div("account-grid") {
                        div("account-card") {
                            h2 { +"Profile" }
                            form(action = "/account/profile", method = FormMethod.post, classes = "auth-form") {
                                div("form-group") {
                                    label { +"Full Name" }
                                    input(type = InputType.text, name = "name") {
                                        required = true; value = user.name
                                    }
                                }
                                div("form-group") {
                                    label { +"Email" }
                                    input(type = InputType.email) {
                                        value = user.email
                                        attributes["disabled"] = "disabled"
                                    }
                                }
                                div("form-group") {
                                    label { +"Home Address" }
                                    textArea {
                                        name = "address"; rows = "3"; required = true
                                        +user.address
                                    }
                                }
                                button(type = ButtonType.submit, classes = "btn-primary") { +"Save Changes" }
                            }
                        }

                        div("account-card") {
                            h2 { +"Change Password" }
                            form(action = "/account/password", method = FormMethod.post, classes = "auth-form") {
                                div("form-group") {
                                    label { +"Current Password" }
                                    input(type = InputType.password, name = "current") { required = true }
                                }
                                div("form-group") {
                                    label { +"New Password" }
                                    input(type = InputType.password, name = "new") { required = true }
                                }
                                div("form-group") {
                                    label { +"Confirm New Password" }
                                    input(type = InputType.password, name = "confirm") { required = true }
                                }
                                button(type = ButtonType.submit, classes = "btn-primary") { +"Change Password" }
                            }
                        }
                    }
                }
            }
        }
    }

    post("/account/profile") {
        val session = call.sessions.get<UserSession>()
            ?: return@post call.respondRedirect("/login")

        val params  = call.receiveParameters()
        val name    = params["name"]?.trim()    ?: ""
        val address = params["address"]?.trim() ?: ""

        UserService.updateProfile(session.userId, name, address)
        call.sessions.set(session.copy(userName = name))
        call.respondRedirect("/account?msg=${URLEncoder.encode("Profile updated successfully.", "UTF-8")}&type=success")
    }

    post("/account/password") {
        val session = call.sessions.get<UserSession>()
            ?: return@post call.respondRedirect("/login")

        val params  = call.receiveParameters()
        val current = params["current"] ?: ""
        val newPw   = params["new"]     ?: ""
        val confirm = params["confirm"] ?: ""

        if (newPw != confirm) {
            call.respondRedirect("/account?msg=${URLEncoder.encode("New passwords do not match.", "UTF-8")}&type=error")
            return@post
        }
        if (newPw.length < 8) {
            call.respondRedirect("/account?msg=${URLEncoder.encode("Password must be at least 8 characters.", "UTF-8")}&type=error")
            return@post
        }

        val ok = UserService.changePassword(session.userId, current, newPw)
        if (!ok) {
            call.respondRedirect("/account?msg=${URLEncoder.encode("Current password is incorrect.", "UTF-8")}&type=error")
            return@post
        }
        call.respondRedirect("/account?msg=${URLEncoder.encode("Password changed successfully.", "UTF-8")}&type=success")
    }
}
