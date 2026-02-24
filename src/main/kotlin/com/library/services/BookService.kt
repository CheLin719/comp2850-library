package com.library.services

import com.library.models.Book
import com.library.models.BookForm
import com.library.models.Books
import com.library.models.Loans
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.isNull
import org.jetbrains.exposed.sql.SqlExpressionBuilder.like
import org.jetbrains.exposed.sql.transactions.transaction
import java.time.LocalDateTime

object BookService {
    private fun activeLoanCount(bookId: Int): Long = transaction {
        Loans.selectAll().where { (Loans.bookId eq bookId) and (Loans.returnedAt.isNull()) }.count()
    }

    private fun ResultRow.toBook(): Book {
        val bid = this[Books.id].value
        return Book(bid, this[Books.isbn], this[Books.title], this[Books.author], this[Books.genre],
            this[Books.location], this[Books.totalCopies], this[Books.description], this[Books.coverUrl],
            maxOf(0, this[Books.totalCopies] - activeLoanCount(bid).toInt()))
    }

    fun allBooks(): List<Book> = transaction {
        Books.selectAll().orderBy(Books.title).map { it.toBook() }
    }

    fun search(query: String): List<Book> = transaction {
        val q = "%${query.trim()}%"
        Books.selectAll().where {
            (Books.title like q) or (Books.author like q) or (Books.isbn like q) or (Books.genre like q)
        }.orderBy(Books.title).map { it.toBook() }
    }

    fun findById(id: Int): Book? = transaction {
        Books.selectAll().where { Books.id eq id }.firstOrNull()?.toBook()
    }

    fun create(form: BookForm): Book? = transaction {
        if (Books.selectAll().where { Books.isbn eq form.isbn }.count() > 0L) return@transaction null
        val newId = Books.insertAndGetId {
            it[isbn] = form.isbn.trim(); it[title] = form.title.trim()
            it[author] = form.author.trim(); it[genre] = form.genre.trim()
            it[location] = form.location.trim(); it[totalCopies] = form.totalCopies
            it[description] = form.description?.trim(); it[coverUrl] = form.coverUrl?.trim()
            it[addedAt] = LocalDateTime.now()
        }.value
        findById(newId)
    }

    fun update(id: Int, form: BookForm): Boolean = transaction {
        Books.update({ Books.id eq id }) {
            it[isbn] = form.isbn.trim(); it[title] = form.title.trim()
            it[author] = form.author.trim(); it[genre] = form.genre.trim()
            it[location] = form.location.trim(); it[totalCopies] = form.totalCopies
            it[description] = form.description?.trim(); it[coverUrl] = form.coverUrl?.trim()
        } > 0
    }

    fun delete(id: Int): Pair<Boolean, String> = transaction {
        val active = Loans.selectAll().where { (Loans.bookId eq id) and (Loans.returnedAt.isNull()) }.count()
        if (active > 0L) return@transaction false to "Cannot delete: $active copy/copies on loan."
        Books.deleteWhere { Books.id eq id }
        true to "Book deleted successfully."
    }

    fun genres(): List<String> = transaction {
        Books.select(Books.genre).withDistinct().orderBy(Books.genre).map { it[Books.genre] }
    }

    fun booksByGenre(genre: String): List<Book> = transaction {
        Books.selectAll().where { Books.genre eq genre }.orderBy(Books.title).map { it.toBook() }
    }
}
