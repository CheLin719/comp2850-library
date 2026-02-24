package com.library

import com.library.plugins.*
import io.ktor.server.application.*
import io.ktor.server.netty.*

fun main(args: Array<String>): Unit = EngineMain.main(args)

fun Application.module() {
    configureDatabases()
    configureSecurity()
    configureRouting()
    configureTemplating()
    configureStatusPages()
}
