package com.library.plugins

import com.library.models.Books
import com.library.models.Loans
import com.library.models.Users
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.server.application.*
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.transactions.transaction
import org.mindrot.jbcrypt.BCrypt
import java.time.LocalDateTime

fun Application.configureDatabases() {
    val config = environment.config
    val hikariConfig = HikariConfig().apply {
        jdbcUrl = config.propertyOrNull("db.jdbcUrl")?.getString() ?: "jdbc:h2:file:./library_data;DB_CLOSE_DELAY=-1"
        driverClassName = "org.h2.Driver"
        username = config.propertyOrNull("db.user")?.getString() ?: "sa"
        password = config.propertyOrNull("db.password")?.getString() ?: ""
        maximumPoolSize = 10; isAutoCommit = false
        transactionIsolation = "TRANSACTION_REPEATABLE_READ"; validate()
    }
    Database.connect(HikariDataSource(hikariConfig))
    transaction {
        SchemaUtils.create(Users, Books, Loans)
        if (Users.selectAll().where { Users.email eq "admin@library.com" }.count() == 0L) {
            Users.insert {
                it[name] = "Library Admin"; it[email] = "admin@library.com"
                it[password] = BCrypt.hashpw("admin123", BCrypt.gensalt())
                it[address] = "Library, Main Street"; it[isAdmin] = true; it[createdAt] = LocalDateTime.now()
            }
        }
        if (Books.selectAll().count() == 0L) {
            listOf(
                listOf("9780261102217","The Lord of the Rings","J.R.R. Tolkien","Fantasy","Shelf A-1",3,"Epic high-fantasy trilogy."),
                listOf("9780747532743","Harry Potter and the Philosopher's Stone","J.K. Rowling","Fantasy","Shelf A-2",5,"A boy discovers he is a wizard."),
                listOf("9780061965548","To Kill a Mockingbird","Harper Lee","Fiction","Shelf B-1",2,"A classic of Southern literature."),
                listOf("9780141439518","Pride and Prejudice","Jane Austen","Romance","Shelf B-2",4,"A story of love and manners."),
                listOf("9780451524935","1984","George Orwell","Dystopia","Shelf C-1",3,"A dystopian novel."),
                listOf("9780316769174","The Catcher in the Rye","J.D. Salinger","Fiction","Shelf C-2",2,"A teenager in New York."),
                listOf("9780062316097","The Alchemist","Paulo Coelho","Adventure","Shelf D-1",4,"A shepherd seeks treasure."),
                listOf("9780679720201","One Hundred Years of Solitude","Gabriel Garcia Marquez","Literary","Shelf D-2",2,"Magical realism masterpiece.")
            ).forEach { s ->
                Books.insert {
                    it[isbn] = s[0] as String; it[title] = s[1] as String; it[author] = s[2] as String
                    it[genre] = s[3] as String; it[location] = s[4] as String; it[totalCopies] = s[5] as Int
                    it[description] = s[6] as String; it[addedAt] = LocalDateTime.now()
                }
            }
        }
    }
}
