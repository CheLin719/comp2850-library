package com.library.models

import kotlinx.serialization.Serializable
import org.jetbrains.exposed.dao.id.IntIdTable
import org.jetbrains.exposed.sql.javatime.datetime

object Users : IntIdTable("users") {
    val name      = varchar("name", 100)
    val email     = varchar("email", 200).uniqueIndex()
    val password  = varchar("password", 255)
    val address   = varchar("address", 300)
    val isAdmin   = bool("is_admin").default(false)
    val createdAt = datetime("created_at")
}

object Books : IntIdTable("books") {
    val isbn        = varchar("isbn", 20).uniqueIndex()
    val title       = varchar("title", 255)
    val author      = varchar("author", 200)
    val genre       = varchar("genre", 100)
    val location    = varchar("location", 50)
    val totalCopies = integer("total_copies").default(1)
    val description = text("description").nullable()
    val coverUrl    = varchar("cover_url", 500).nullable()
    val addedAt     = datetime("added_at")
}

object Loans : IntIdTable("loans") {
    val userId     = integer("user_id").references(Users.id)
    val bookId     = integer("book_id").references(Books.id)
    val borrowedAt = datetime("borrowed_at")
    val dueAt      = datetime("due_at")
    val returnedAt = datetime("returned_at").nullable()
}

data class User(val id: Int, val name: String, val email: String, val address: String, val isAdmin: Boolean)
data class Book(val id: Int, val isbn: String, val title: String, val author: String, val genre: String,
    val location: String, val totalCopies: Int, val description: String?, val coverUrl: String?, val availableCopies: Int)
data class Loan(val id: Int, val userId: Int, val bookId: Int, val bookTitle: String, val bookAuthor: String,
    val borrowedAt: String, val dueAt: String, val returnedAt: String?)

@Serializable
data class UserSession(val userId: Int, val userName: String, val isAdmin: Boolean)

data class RegisterForm(val name: String, val email: String, val password: String, val address: String)
data class BookForm(val isbn: String, val title: String, val author: String, val genre: String,
    val location: String, val totalCopies: Int, val description: String?, val coverUrl: String?)
