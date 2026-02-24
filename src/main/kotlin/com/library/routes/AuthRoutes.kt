package com.library.routes

import com.library.models.RegisterForm
import com.library.models.UserSession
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

fun Route.authRoutes() {

    get("/register") {
        val session = call.sessions.get<UserSession>()
        if (session != null) { call.respondRedirect("/"); return@get }

        call.respondHtml {
            layout("Create Account", null) {
                div("auth-container") {
                    h1 { +"Create your library account" }
                    p { +"Already have an account? "; a(href = "/login") { +"Sign in" } }

                    form(action = "/register", method = FormMethod.post, classes = "auth-form") {
                        div("form-group") {
                            label { +"Full Name" }
                            input(type = InputType.text, name = "name") {
                                required = true; placeholder = "e.g. Jane Smith"
                            }
                        }
                        div("form-group") {
                            label { +"Email Address" }
                            input(type = InputType.email, name = "email") {
                                required = true; placeholder = "jane@example.com"
                            }
                        }
                        div("form-group") {
                            label { +"Password" }
                            input(type = InputType.password, name = "password") {
                                required = true; placeholder = "At least 8 characters"
                            }
                        }
                        div("form-group") {
                            label { +"Home Address" }
                            textArea {
                                name = "address"; rows = "3"; required = true
                                placeholder = "Street, City, Postcode"
                            }
                        }
                        button(type = ButtonType.submit, classes = "btn-primary full-width") {
                            +"Create Account"
                        }
                    }
                }
            }
        }
    }

    post("/register") {
        val params   = call.receiveParameters()
        val name     = params["name"]?.trim()    ?: ""
        val email    = params["email"]?.trim()   ?: ""
        val password = params["password"]        ?: ""
        val address  = params["address"]?.trim() ?: ""

        val errors = mutableListOf<String>()
        if (name.isBlank())      errors += "Name is required."
        if (email.isBlank())     errors += "Email is required."
        if (password.length < 8) errors += "Password must be at least 8 characters."
        if (address.isBlank())   errors += "Address is required."

        if (errors.isNotEmpty()) {
            call.respondHtml(HttpStatusCode.BadRequest) {
                layout("Create Account", null) {
                    div("auth-container") {
                        flashMessage(errors.joinToString(" "), "error")
                        p { +"Please go "; a(href = "/register") { +"back" }; +" and try again." }
                    }
                }
            }
            return@post
        }

        val user = UserService.register(RegisterForm(name, email, password, address))
        if (user == null) {
            call.respondHtml(HttpStatusCode.Conflict) {
                layout("Create Account", null) {
                    div("auth-container") {
                        flashMessage("An account with this email already exists.", "error")
                        p { +"Please "; a(href = "/login") { +"sign in" }; +" instead." }
                    }
                }
            }
            return@post
        }

        call.sessions.set(UserSession(user.id, user.name, user.isAdmin))
        call.respondRedirect("/")
    }

    get("/login") {
        val session = call.sessions.get<UserSession>()
        if (session != null) { call.respondRedirect("/"); return@get }
        val error = call.parameters["error"]

        call.respondHtml {
            layout("Sign In", null) {
                div("auth-container") {
                    h1 { +"Sign in to your account" }
                    p { +"New here? "; a(href = "/register") { +"Create an account" } }

                    if (error == "invalid") flashMessage("Invalid email or password.", "error")

                    form(action = "/login", method = FormMethod.post, classes = "auth-form") {
                        div("form-group") {
                            label { +"Email Address" }
                            input(type = InputType.email, name = "email") { required = true }
                        }
                        div("form-group") {
                            label { +"Password" }
                            input(type = InputType.password, name = "password") { required = true }
                        }
                        button(type = ButtonType.submit, classes = "btn-primary full-width") {
                            +"Sign In"
                        }
                    }
                    p("hint") {
                        +"Admin demo: "; code { +"admin@library.com" }; +" / "; code { +"admin123" }
                    }
                }
            }
        }
    }

    post("/login") {
        val params   = call.receiveParameters()
        val email    = params["email"]    ?: ""
        val password = params["password"] ?: ""

        val user = UserService.login(email, password)
        if (user == null) {
            call.respondRedirect("/login?error=invalid")
            return@post
        }

        call.sessions.set(UserSession(user.id, user.name, user.isAdmin))
        call.respondRedirect("/")
    }

    get("/logout") {
        call.sessions.clear<UserSession>()
        call.respondRedirect("/")
    }
}
