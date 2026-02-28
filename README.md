# UserService

A Spring Boot microservice responsible for **User Authentication, Authorization, and Session Management** in an e-commerce platform. It acts as the central identity provider — handling signup/login, JWT-based sessions, role-based access control (RBAC), and OAuth2 authorization.

---

## What This Project Does

UserService is a dedicated authentication microservice that:

- **Registers and authenticates users** via email/password with BCrypt-hashed passwords
- **Issues JWT tokens** on login and tracks active sessions in the database
- **Validates and invalidates tokens** on each request and on logout
- **Manages roles** and assigns them to users (RBAC)
- **Acts as an OAuth2 Authorization Server** (Spring Authorization Server) supporting Authorization Code, Refresh Token, and Client Credentials grant types with OIDC support
- **Publishes Kafka events** (e.g., fires a `user-signup` topic event after a successful registration so downstream services like an Email Service can send a welcome email)
- **Manages database migrations** automatically via Flyway

---

## Tech Stack

| Layer              | Technology                                      |
|--------------------|-------------------------------------------------|
| Language           | Java 17                                         |
| Framework          | Spring Boot 3.2.1                               |
| Security           | Spring Security + Spring OAuth2 Authorization Server |
| JWT                | JJWT 0.12.3 + Auth0 Java JWT 3.18.1            |
| Persistence        | Spring Data JPA + Hibernate                     |
| Database           | MySQL                                           |
| DB Migrations      | Flyway                                          |
| Messaging          | Apache Kafka (spring-kafka 3.1.2)               |
| Utilities          | Lombok, Apache Commons Lang3                    |
| Build Tool         | Maven                                           |

---

## Architecture Overview

```
Client / Other Microservices
         │
         ▼
  ┌─────────────┐
  │ UserService  │  :9090
  │─────────────│
  │ AuthController   ──► AuthService ──► MySQL (sessions/users)
  │ UserController   ──► UserService
  │ RoleController   ──► RoleService
  │                  ──► Kafka Producer ──► "user-signup" topic
  │                                              │
  │ OAuth2 Authorization Server (Spring)         ▼
  └─────────────┘                    EmailServiceConsumerKafka
```

---

## API Endpoints

### Auth (`/auth`)

| Method | Endpoint              | Description                              |
|--------|-----------------------|------------------------------------------|
| POST   | `/auth/signup`        | Register a new user                      |
| POST   | `/auth/login`         | Login and receive a JWT token in headers |
| POST   | `/auth/logout/{id}`   | Logout — invalidates the user's session  |
| POST   | `/auth/validate`      | Validate a JWT token for a given userId  |
| GET    | `/auth/session`       | List all sessions *(dev/debug only)*     |
| GET    | `/auth/users`         | List all users *(dev/debug only)*        |

### Users (`/users`)

| Method | Endpoint             | Description                    |
|--------|----------------------|--------------------------------|
| GET    | `/users/{id}`        | Get details of a user by ID    |
| POST   | `/users/{id}/roles`  | Assign roles to a user         |

### Roles (`/roles`)

| Method | Endpoint  | Description       |
|--------|-----------|-------------------|
| POST   | `/roles`  | Create a new role |

---

## Database Schema

Managed by Flyway (migrations in `src/main/resources/db/migration/`):

- **`ecom_users`** — Stores user credentials (email, hashed password)
- **`role`** — Stores application roles
- **`ecom_users_roles`** — Many-to-many join table between users and roles
- **`session`** — Tracks JWT tokens, session status (ACTIVE/ENDED), and timestamps
- **Spring Authorization Server tables** — OAuth2 clients, authorizations, and consent records (`oauth2_registered_client`, `oauth2_authorization`, `oauth2_authorization_consent`)

---

## Kafka Integration

On successful user signup, the service publishes a JSON message to the **`user-signup`** Kafka topic:

```json
{
  "to": "user@example.com",
  "from": "dummymail01012000@gmail.com",
  "subject": "Signup Successful!",
  "body": "Welcome to our E-Commerce platform!"
}
```

A separate microservice (`EMailServiceConsumerKafka`) consumes this event and sends the welcome email.

---

## OAuth2 Authorization Server

The service is configured as a Spring OAuth2 Authorization Server supporting:

- **Authorization Code** grant
- **Refresh Token** grant
- **Client Credentials** grant
- **OpenID Connect (OIDC) 1.0**
- RSA-based JWK (2048-bit key pair) for token signing

OAuth2 client registration is stored in the database via `JpaRegisteredClientRepository`.

---

## Configuration

Configure `src/main/resources/application.properties`:

```properties
# Local MySQL
spring.datasource.url=jdbc:mysql://127.0.0.1:3306/ecomusers
spring.datasource.username=root
spring.datasource.password=<your-password>

# Server
server.port=9090
```

An AWS RDS configuration is also included (commented out) for cloud deployment.

---

## Running the Project

**Prerequisites:**
- Java 17+
- MySQL running with a database named `ecomusers`
- Apache Kafka running (default localhost)

```bash
# Build
./mvnw clean install

# Run
./mvnw spring-boot:run
```

Flyway will automatically apply all pending migrations on startup.

---

## Project Structure

```
src/main/java/com/shlok/UserService/
├── controller/        # REST controllers (Auth, User, Role)
├── service/           # Business logic (AuthService, UserService, RoleService)
├── model/             # JPA entities (User, Role, Session)
├── dto/               # Request/Response DTOs
├── repository/        # Spring Data JPA repositories
├── config/            # Kafka producer configuration
├── mapper/            # Entity-to-DTO mappers
├── exception/         # Custom exceptions
└── security/          # Spring Security & OAuth2 configuration
    ├── model/         # OAuth2 JPA entities (Client, Authorization, Consent)
    ├── repository/    # OAuth2 JPA repositories
    └── service/       # JPA-backed OAuth2 services
```