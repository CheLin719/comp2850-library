package com.library.services

import com.library.models.Books
import com.library.models.Loan
import com.library.models.Loans
import com.library.models.Users
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.isNull
import org.jetbrains.exposed.sql.transactions.transaction
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object LoanService {
    private val fmt = DateTimeFormatter.ofPattern("dd MMM yyyy")

    private fun ResultRow.toLoan() = Loan(
        id = this[Loans.id].value,
        userId = this[Loans.userId],
        bookId = this[Loans.bookId],
        bookTitle = this[Books.title],
        bookAuthor = this[Books.author],
        borrowedAt = this[Loans.borrowedAt].format(fmt),
        dueAt = this[Loans.dueAt].format(fmt),
        returnedAt = this[Loans.returnedAt]?.format(fmt)
    )

    fun borrow(userId: Int, bookId: Int): Pair<Boolean, String> = transaction {
        val book = Books.selectAll().where { Books.id eq bookId }.firstOrNull()
            ?: return@transaction false to "Book not found."
        val alreadyBorrowed = Loans.selectAll().where {
            (Loans.userId eq userId) and (Loans.bookId eq bookId) and (Loans.returnedAt.isNull())
        }.count()
        if (alreadyBorrowed > 0L) return@transaction false to "You already have this book on loan."
        val active = Loans.selectAll().where { (Loans.bookId eq bookId) and (Loans.returnedAt.isNull()) }.count()
        if (active >= book[Books.totalCopies]) return@transaction false to "No copies available."
        val now = LocalDateTime.now()
        Loans.insert { it[Loans.userId] = userId; it[Loans.bookId] = bookId; it[borrowedAt] = now; it[dueAt] = now.plusWeeks(2) }
        true to "Borrowed \"${book[Books.title]}\". Due ${now.plusWeeks(2).format(fmt)}."
    }

    fun returnBook(userId: Int, loanId: Int): Pair<Boolean, String> = transaction {
        val loan = Loans.selectAll().where {
            (Loans.id eq loanId) and (Loans.userId eq userId) and (Loans.returnedAt.isNull())
        }.firstOrNull() ?: return@transaction false to "Active loan not found."
        val title = Books.selectAll().where { Books.id eq loan[Loans.bookId] }.firstOrNull()?.get(Books.title) ?: "Unknown"
        Loans.update({ Loans.id eq loanId }) { it[returnedAt] = LocalDateTime.now() }
        true to "\"$title\" returned successfully!"
    }

    fun activeLoansForUser(userId: Int): List<Loan> = transaction {
        (Loans innerJoin Books).selectAll().where {
            (Loans.userId eq userId) and (Loans.returnedAt.isNull())
        }.orderBy(Loans.dueAt).map { it.toLoan() }
    }

    fun allLoansForUser(userId: Int): List<Loan> = transaction {
        (Loans innerJoin Books).selectAll().where { Loans.userId eq userId }
            .orderBy(Loans.borrowedAt, SortOrder.DESC).map { it.toLoan() }
    }

    fun allActiveLoans(): List<Triple<Loan, String, String>> = transaction {
        (Loans innerJoin Books innerJoin Users).selectAll().where { Loans.returnedAt.isNull() }
            .orderBy(Loans.dueAt).map { row -> Triple(row.toLoan(), row[Users.name], row[Users.email]) }
    }
}
