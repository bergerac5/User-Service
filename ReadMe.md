# User Service

The user service is a Spring Boot authentication and authorization service for the Stock Order Matching Engine. It manages user registration and profiles, JWT access and refresh tokens, role-based access, a public JWKS endpoint, and an optional bootstrap administrator.

## Technology

- Java 25
- Spring Boot 4.2.0
- Spring Security with OAuth2 resource server support
- PostgreSQL
- Flyway
- Spring Data JPA
- Nimbus JOSE/JWT
- Spring Boot Actuator and Prometheus
- Maven

## Features

- Register traders and authenticated users
- Log in with email and password
- Issue signed RS256 access tokens
- Issue and revoke refresh tokens
- Refresh and log out sessions
- Expose public RSA keys through a JWKS endpoint
- Get the authenticated user's profile
- List users and change user roles as an administrator
- Create an initial administrator at startup
- Expose health, information, and Prometheus metrics

## Requirements

- JDK 25
- Maven 3.9 or newer, or the included Maven Wrapper
- PostgreSQL 13 or newer

No global Maven installation is required when using `mvnw` or `mvnw.cmd`.

## Configuration

The service reads environment variables and an optional `.env.properties` file from the service working directory.

```properties
DB_HOST=localhost
DB_PORT=5432
DB_NAME=user_service
DB_USER=postgres
DB_PASSWORD=change-me

JWT_ISSUER=http://localhost:8081

BOOTSTRAP_ADMIN_USERNAME=admin
BOOTSTRAP_ADMIN_EMAIL=admin@example.com
BOOTSTRAP_ADMIN_PASSWORD=change-this-password
```

Create PostgreSQL credentials and a database before starting the application:

```sql
CREATE DATABASE user_service;
```

### Environment variables

| Variable | Required | Default | Description |
|---|---:|---|---|
| `DB_HOST` | Yes | - | PostgreSQL host |
| `DB_PORT` | Yes | - | PostgreSQL port |
| `DB_NAME` | Yes | - | PostgreSQL database name |
| `DB_USER` | Yes | - | PostgreSQL username |
| `DB_PASSWORD` | Yes | - | PostgreSQL password |
| `JWT_ISSUER` | No | `http://localhost:8081` | Issuer placed in access tokens and used during validation |
| `JWT_PRIVATE_KEY` | No | Empty | PEM-encoded PKCS#8 RSA private key |
| `JWT_PUBLIC_KEY` | No | Empty | PEM-encoded X.509 RSA public key |
| `BOOTSTRAP_ADMIN_USERNAME` | No | Empty | Bootstrap administrator username |
| `BOOTSTRAP_ADMIN_EMAIL` | No | Empty | Bootstrap administrator email |
| `BOOTSTRAP_ADMIN_PASSWORD` | No | Empty | Bootstrap administrator password |

The access-token lifetime is 15 minutes and the refresh-token lifetime is 7 days.

## JWT key setup

Both `JWT_PRIVATE_KEY` and `JWT_PUBLIC_KEY` must be configured together for persistent signing across restarts.

Generate a development key pair with OpenSSL:

```bash
openssl genpkey -algorithm RSA -out private_key.pem -pkeyopt rsa_keygen_bits:2048
openssl rsa -pubout -in private_key.pem -out public_key.pem
```

Set the complete PEM file contents in `JWT_PRIVATE_KEY` and `JWT_PUBLIC_KEY`. If no key pair is configured, the service generates a temporary RSA key on every startup. This is suitable only for local development because existing access and refresh tokens become invalid after a restart.

## Running the service

From the `user-service` directory:

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

On Linux or macOS:

```bash
./mvnw spring-boot:run
```

The service listens on `http://localhost:8081` by default.

### Build and run a JAR

```bash
./mvnw clean package
java -jar target/user-service-0.0.1-SNAPSHOT.jar
```

On Windows, replace `./mvnw` with `.\mvnw.cmd`.

## Database migrations

Flyway automatically runs migrations from `src/main/resources/db/migration`.

The initial migration creates:

- `users`
- `refresh_tokens`
- case-insensitive unique indexes for usernames and email addresses
- a cascading relationship from refresh tokens to users

Hibernate is configured with `ddl-auto: validate`; Flyway owns the schema.

## API

All unauthenticated endpoints are under `/api/auth` unless stated otherwise.

### Public endpoints

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/auth/register` | Register a user |
| `POST` | `/api/auth/login` | Authenticate and receive tokens |
| `POST` | `/api/auth/refresh` | Exchange a refresh token for a new token pair |
| `POST` | `/api/auth/logout` | Revoke a refresh token |
| `GET` | `/.well-known/jwks.json` | Return the public signing keys |
| `GET` | `/actuator/health` | Return service health |
| `GET` | `/actuator/prometheus` | Return Prometheus metrics |

### Authenticated endpoints

Send the access token as a bearer token:

```http
Authorization: Bearer <access-token>
```

| Method | Endpoint | Authorization | Description |
|---|---|---|---|
| `GET` | `/api/users/me` | Any authenticated user | Return the current user's profile |
| `GET` | `/api/admin/users?page=0&size=20` | `ADMIN` | List users |
| `PUT` | `/api/admin/users/{id}/role` | `ADMIN` | Change a user's role |

The role values are `TRADER` and `ADMIN`.

### Register

```bash
curl -X POST http://localhost:8081/api/auth/register ^
  -H "Content-Type: application/json" ^
  -d "{\"fullName\":\"Test Trader\",\"username\":\"trader1\",\"email\":\"trader@example.com\",\"password\":\"strong-password\"}"
```

For PowerShell, use `Invoke-RestMethod` or convert the JSON body to a here-string.

Linux or macOS:

```bash
curl -X POST http://localhost:8081/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Test Trader","username":"trader1","email":"trader@example.com","password":"strong-password"}'
```

Registration constraints:

- `fullName`: 1-35 characters
- `username`: 3-20 characters; letters, digits, `_`, `.` and `-` only
- `email`: valid email, maximum 254 characters
- `password`: 10-72 characters

Usernames and email addresses are unique without regard to case.

### Login

```json
POST /api/auth/login
{
  "email": "trader@example.com",
  "password": "strong-password"
}
```

Example response:

```json
{
  "accessToken": "<jwt>",
  "refreshToken": "<refresh-token>",
  "tokenType": "Bearer",
  "expiresIn": 900
}
```

### Refresh

```json
POST /api/auth/refresh
{
  "refreshToken": "<refresh-token>"
}
```

### Logout

```json
POST /api/auth/logout
{
  "refreshToken": "<refresh-token>"
}
```

Logout returns HTTP `204 No Content`.

### Get the current user

```bash
curl http://localhost:8081/api/users/me \
  -H "Authorization: Bearer <access-token>"
```

### Change a role

```json
PUT /api/admin/users/{id}/role
{
  "role": "ADMIN"
}
```

## Bootstrap administrator

Set `BOOTSTRAP_ADMIN_USERNAME`, `BOOTSTRAP_ADMIN_EMAIL`, and `BOOTSTRAP_ADMIN_PASSWORD` before startup. When all values are present and no user with that email exists, the service creates an administrator once.

Later startups do not recreate or overwrite the administrator. Authentication is available at `/api/auth/login`.

## Error responses

The service uses RFC 7807 `application/problem+json` responses for handled errors.

| Status | Meaning |
|---|---|
| `400 Bad Request` | Request validation failed |
| `401 Unauthorized` | Credentials or token are invalid |
| `404 Not Found` | The requested user or resource does not exist |
| `409 Conflict` | Username or email is already in use |

Validation errors include an `errors` object containing the invalid field names and messages.

## Testing

Run the test suite:

```bash
./mvnw test
```

On Windows:

```powershell
.\mvnw.cmd test
```
