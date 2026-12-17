# LibraTrack — University Library Management System

Final Exam Project · Development of Web Applications in Java Spring

LibraTrack is a Spring Boot web application where readers search the library catalog, reserve books and track due dates, and librarians manage books and loans.

## Author

**Gabit Mukan** — individual project (UX/UI, backend, database, frontend, testing)

## Tech stack

Java 21 · Spring Boot 3 · Spring MVC · Thymeleaf · Spring Data JPA / Hibernate · PostgreSQL · Spring Security · Spring Validation · Lombok · Maven · JUnit 5 / Mockito · Postman

## Architecture

```
Frontend (Thymeleaf + JS) → Controller → Service → Repository → PostgreSQL
```

## Features

**Reader**
- registration, login and logout
- catalog with live search by title, author or ISBN and filters by genre and availability
- book reservation: up to 5 active loans, pick-up within 3 days
- "My loans": statuses, due dates, cancelling a reservation, one extension by 7 days
- profile editing

**Librarian**
- dashboard with statistics, pending reservations and books on loan
- issuing reserved books for 14 days and registering returns
- adding, editing and deleting books

Every hour the application marks late loans as overdue and cancels reservations that were not picked up.

## Package structure

```
src/main/java/kz/libratrack
├── config/        SecurityConfig, TimeConfig, DataInitializer
├── controller/    AuthController, CatalogController, LoanController, ProfileController, AdminController
│   └── api/       BookRestController, LoanRestController, ApiExceptionHandler
├── service/       BookService, LoanService, UserService
├── repository/    BookRepository, LoanRepository, UserRepository, GenreRepository
├── entity/        User, Book, Genre, Loan, Role, LoanStatus
├── dto/           BookDto, LoanDto, LibraryStats, RegisterForm, ProfileForm, BookForm, LoanRequest
└── exception/     BusinessException, NotFoundException
src/main/resources
├── templates/     login, register, catalog, book-details, loans, profile, error, admin/*
├── static/        css/, js/
└── application.yml, application-dev.yml, application-postgres.yml
```

## Run locally

Requirements: JDK 21 or newer. Maven is included as `./mvnw`.

1. Open the project in IntelliJ IDEA.
2. Run `src/main/java/kz/libratrack/LibraTrackApplication.java` or execute `./mvnw spring-boot:run`.
3. Open http://localhost:8080

Demo accounts:

| Role | Email | Password |
|---|---|---|
| Reader | `reader@libratrack.kz` | `password123` |
| Librarian | `librarian@libratrack.kz` | `password123` |

The default `dev` profile uses an in-memory H2 database, so all changes are reset after a restart.
Demo data is controlled by `app.demo-data` in `application.yml`.

### PostgreSQL

Create a database named `libratrack` and start the `postgres` profile:

```bash
SPRING_PROFILES_ACTIVE=postgres DB_URL=jdbc:postgresql://localhost:5432/libratrack DB_USERNAME=postgres DB_PASSWORD=postgres ./mvnw spring-boot:run
```

Change the port, user name and password to match your server.

## REST API

| Method | Endpoint | Description | Access |
|---|---|---|---|
| GET | `/api/books?q=&genre=&available=` | Search books | Any user |
| GET | `/api/books/{id}` | Book details | Any user |
| POST | `/api/books` | Create a book | Librarian |
| PUT / DELETE | `/api/books/{id}` | Update / delete a book | Librarian |
| POST | `/api/loans` | Reserve a book | Reader |
| GET | `/api/loans/my` | Current reader's loans | Reader |
| PATCH | `/api/loans/{id}/extend`, `/cancel` | Extend or cancel a loan | Reader |
| PATCH | `/api/loans/{id}/issue`, `/return` | Issue a book / register a return | Librarian |

Postman collection: [postman/LibraTrack.postman_collection.json](postman/LibraTrack.postman_collection.json)

## Tests

```bash
./mvnw test
```

## Links

- Proposal: [docs/LibraTrack_Proposal.pdf](docs/LibraTrack_Proposal.pdf)
- UX/UI design (Figma): https://www.figma.com/design/zWQs0Te1pTaZl7A6Xt5tWG/LibraTrack
- HTML prototype: https://gabit399.github.io/libratrack/docs/prototype/
