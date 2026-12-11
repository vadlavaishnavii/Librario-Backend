# Librario – Library Management System (Backend)

Spring Boot REST API for the Librario Library Management System.

## Technology
- Java 17
- Spring Boot 3.2.0
- Spring Web, Spring Security and Spring Data JPA
- MySQL
- JWT authentication
- Maven

## Prerequisites
- JDK 17
- MySQL Server
- Git

## Configure local environment

The application reads database, JWT and optional email settings from environment variables. Do not put real passwords or secrets in source files or commit a local `.env` file.

Required variables:
- `DB_USERNAME`: MySQL username
- `DB_PASSWORD`: MySQL password
- `JWT_SECRET`: private signing secret of at least 32 characters

Optional variables:
- `DB_URL`: defaults to the local `librario` database URL
- `SERVER_PORT`: defaults to `8080`
- `JWT_EXPIRATION`: defaults to `86400000` milliseconds
- `MAIL_USERNAME`, `MAIL_PASSWORD`: Gmail/SMTP account settings for email features
- `MAIL_HOST`, `MAIL_PORT`, `JPA_SHOW_SQL`, `APP_LOG_LEVEL`
- `CORS_ALLOWED_ORIGINS`: comma-separated allowed browser origins; defaults include common local development origins

Create a database named `librario` in MySQL, then set the environment variables in the terminal or IDE run configuration.

### Windows PowerShell example

Replace the example values locally; do not commit them:

```powershell
$env:DB_USERNAME = "your_mysql_username"
$env:DB_PASSWORD = "your_mysql_password"
$env:JWT_SECRET = "replace-with-a-random-secret-at-least-32-characters"
$env:MAIL_USERNAME = ""
$env:MAIL_PASSWORD = ""
```

## Run locally

From the backend repository root:

```powershell
.\mvnw.cmd spring-boot:run
```

The API is configured to use port 8080 by default. The `.env.example` file is a reference template; Spring Boot does not automatically load it. Set the values in your terminal or IntelliJ run configuration.

## API overview

The code contains REST controllers for users/authentication, books, borrowing, members and related library operations. See the `src/main/java/com/librario/controller` package for the current endpoints.

## Security notes
- Never commit real database passwords, email app passwords, JWT secrets, access tokens or private keys.
- Public registration must not grant administrative roles.
- Configure CORS for only the frontend origins used in your deployment before publishing the service.
- Use HTTPS when deploying outside localhost.

## Frontend

The companion browser frontend is maintained separately:
https://github.com/vadlavaishnavii/Librario-Frontend

## Continuous integration

GitHub Actions runs `./mvnw verify` with Java 17 for pushes to the working branches and pull requests targeting the default branch.

## Verification status

This README documents the repository and local setup. The automated Maven build and unit tests are run by GitHub Actions. A live MySQL-backed runtime test and end-to-end browser test still require the application environment to be configured.
