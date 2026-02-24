# 📚 City Library – Web App

A full-featured library management webapp built with **Ktor (Kotlin)** and **PostgreSQL**.

## Features

| Feature | Description |
|---------|-------------|
| 🔐 User Registration & Login | Secure bcrypt passwords, session-based auth |
| 🔍 Book Search & Browse | Search by title/author/ISBN/genre, filter by genre |
| 📖 Borrow & Return | Borrow books, view due dates, return with one click |
| 👤 Account Management | Edit profile, change password |
| 🛠️ Admin Dashboard | Add / Edit / Delete books, view all active loans |
| ♿ Accessibility | Large fonts, high contrast, keyboard navigation, skip links |

---

## Prerequisites

- **JDK 17+** (`java -version` to check)
- **PostgreSQL 13+** running locally (or via Docker)
- **Gradle** (or use the included `./gradlew` wrapper)

---

## Quick Start

### 1 – Create the database

```sql
-- Connect to psql and run:
CREATE DATABASE library_db;
CREATE USER library_user WITH PASSWORD 'yourpassword';
GRANT ALL PRIVILEGES ON DATABASE library_db TO library_user;
```

### 2 – Configure connection

Edit `src/main/resources/application.conf` **or** set environment variables:

```bash
export DATABASE_URL=jdbc:postgresql://localhost:5432/library_db
export DB_USER=library_user
export DB_PASSWORD=yourpassword
```

### 3 – Run the app

```bash
./gradlew run
# App starts at http://localhost:8080
```

The app automatically creates all tables and seeds sample data on first run.

---

## Default Admin Account

| Email | Password |
|-------|----------|
| `admin@library.com` | `admin123` |

> ⚠️ Change this password immediately in a real deployment!

---

## Project Structure

```
src/main/kotlin/com/library/
├── Application.kt          # Entry point
├── models/
│   └── Models.kt           # Database tables + data classes
├── plugins/
│   ├── Databases.kt        # DB connection, schema creation, seeding
│   ├── Routing.kt          # Route wiring
│   ├── Security.kt         # Session configuration
│   └── StatusPages.kt      # 404 / 500 error pages
├── services/
│   ├── UserService.kt      # Register, login, profile
│   ├── BookService.kt      # CRUD + search
│   └── LoanService.kt      # Borrow, return, history
├── routes/
│   ├── HomeRoutes.kt       # Landing page
│   ├── AuthRoutes.kt       # /register /login /logout
│   ├── BookRoutes.kt       # /books  /books/{id}
│   ├── LoanRoutes.kt       # /my-loans  /loans/borrow  /loans/return
│   ├── AdminRoutes.kt      # /admin  /admin/books/…
│   └── AccountRoutes.kt    # /account
└── views/
    └── Layout.kt           # Shared HTML layout + helpers
```

---

## User Stories Implemented

| Story | Route |
|-------|-------|
| Any visitor can search/browse books | `GET /books?q=…` |
| User can register with name, email, address | `POST /register` |
| User can log in and out | `POST /login`, `GET /logout` |
| Logged-in user can borrow an available book | `POST /loans/borrow` |
| Logged-in user can return a borrowed book | `POST /loans/return` |
| Logged-in user can view active loans + history | `GET /my-loans` |
| Admin can add a new book | `POST /admin/books/new` |
| Admin can edit a book | `POST /admin/books/{id}/edit` |
| Admin can delete a book (if no active loans) | `POST /admin/books/{id}/delete` |
| Admin can see all active loans | `GET /admin/loans` |

---

## Build a Fat JAR (for deployment)

```bash
./gradlew buildFatJar
java -jar build/libs/library-webapp-all.jar
```

---

## Environment Variables Reference

| Variable | Default | Description |
|----------|---------|-------------|
| `PORT` | `8080` | Server port |
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/library_db` | JDBC connection string |
| `DB_USER` | `postgres` | Database username |
| `DB_PASSWORD` | `postgres` | Database password |

---

## Accessibility Notes

This app was designed with elderly and disabled users in mind:
- Minimum 17px base font size
- Colour contrast ≥ 4.5:1 throughout
- All interactive elements have visible focus outlines
- Skip-navigation link support
- Mobile-responsive layout
