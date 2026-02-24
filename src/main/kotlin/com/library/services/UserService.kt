package com.library.services

import com.library.models.RegisterForm
import com.library.models.User
import com.library.models.Users
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.transactions.transaction
import org.mindrot.jbcrypt.BCrypt
import java.time.LocalDateTime

object UserService {
    fun register(form: RegisterForm): User? = transaction {
        if (Users.selectAll().where { Users.email eq form.email }.count() > 0L) return@transaction null
        val newId = Users.insertAndGetId {
            it[name] = form.name.trim(); it[email] = form.email.trim().lowercase()
            it[password] = BCrypt.hashpw(form.password, BCrypt.gensalt())
            it[address] = form.address.trim(); it[isAdmin] = false; it[createdAt] = LocalDateTime.now()
        }.value
        User(newId, form.name.trim(), form.email.trim(), form.address.trim(), false)
    }

    fun login(email: String, password: String): User? = transaction {
        val row = Users.selectAll().where { Users.email eq email.trim().lowercase() }.firstOrNull() ?: return@transaction null
        if (!BCrypt.checkpw(password, row[Users.password])) return@transaction null
        User(row[Users.id].value, row[Users.name], row[Users.email], row[Users.address], row[Users.isAdmin])
    }

    fun findById(id: Int): User? = transaction {
        Users.selectAll().where { Users.id eq id }.firstOrNull()?.let { row ->
            User(row[Users.id].value, row[Users.name], row[Users.email], row[Users.address], row[Users.isAdmin])
        }
    }

    fun updateProfile(userId: Int, name: String, address: String): Boolean = transaction {
        Users.update({ Users.id eq userId }) {
            it[Users.name] = name.trim(); it[Users.address] = address.trim()
        } > 0
    }

    fun changePassword(userId: Int, currentPassword: String, newPassword: String): Boolean = transaction {
        val row = Users.selectAll().where { Users.id eq userId }.firstOrNull() ?: return@transaction false
        if (!BCrypt.checkpw(currentPassword, row[Users.password])) return@transaction false
        Users.update({ Users.id eq userId }) { it[password] = BCrypt.hashpw(newPassword, BCrypt.gensalt()) } > 0
    }

    fun allUsers(): List<User> = transaction {
        Users.selectAll().orderBy(Users.id).map { row ->
            User(row[Users.id].value, row[Users.name], row[Users.email], row[Users.address], row[Users.isAdmin])
        }
    }
}
