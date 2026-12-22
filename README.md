# Study Slot

A study room reservation backend built with Spring Boot. Early stage: the database schema is defined and CRUD endpoints with DTOs, request validation, global error handling, and reservation rules (no overlaps, cancellation with minimum notice) are available for rooms, users, and reservations. The API is documented with OpenAPI (Swagger UI) and protected with HTTP Basic. A JWT login endpoint is in progress.

## Stack

- Java 21
- Spring Boot 4.1.2 (Web MVC, Data JPA, Validation, Security)
- PostgreSQL 18
- Flyway (schema migrations)
- Lombok
- springdoc-openapi (Swagger UI)
- jjwt (JSON Web Tokens)
- Maven

## Getting started

Start the database:

```bash
docker compose up -d
```

Create the environment file with the JWT secret (it is git-ignored):

```bash
cp study-slot/.env.example study-slot/.env
```

Then replace `CHANGE_ME` in `study-slot/.env` with a generated secret (`openssl rand -base64 32`). The application does not start without a secret of at least 32 bytes.

Run the application (from the `study-slot/` directory):

```bash
./mvnw spring-boot:run
```

Flyway applies the migrations on startup. Connection settings live in `study-slot/src/main/resources/application.properties`.

The `.env` file is looked up in the working directory, so start the application from `study-slot/` or from the repository root. In an IDE, open the repository root folder.

> **Upgrading from an older version?** The migrations were reorganized while the project was still in early development. If you already ran the database before authentication was added, recreate it with `docker compose down -v` and start it again.

Once the application is running, the API documentation is available at:

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI spec (JSON): http://localhost:8080/api-docs

## Authentication

All `/api/v1` routes require HTTP Basic authentication, except `POST /api/v1/users` (sign-up) and `POST /api/v1/auth/login`. Swagger UI and the OpenAPI spec are public.

The username is the user's **e-mail**. Passwords are stored as BCrypt hashes and are never returned by the API. Every new user gets the `USER` role; the role cannot be chosen at sign-up.

```bash
# sign up (public)
curl -X POST http://localhost:8080/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{"name": "Maria Souza", "email": "maria.souza@email.com", "password": "my-password-123"}'

# call a protected route
curl -u maria.souza@email.com:my-password-123 http://localhost:8080/api/v1/rooms
```

Missing or wrong credentials return `401`.

### Login (JWT)

`POST /api/v1/auth/login` checks the e-mail and password and returns a signed JWT. The token carries the e-mail (`sub`), the `role`, and the issue and expiration times. It is valid for the time set in `jwt.expiration` (default `1h`).

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email": "maria.souza@email.com", "password": "my-password-123"}'
```

```json
{ "token": "eyJhbGciOiJIUzI1NiJ9..." }
```

A wrong password and an unknown e-mail return the same `401`, so the response does not reveal which e-mails exist.

**The token is not accepted by the API yet.** Protected routes still require HTTP Basic until the JWT filter is added.

CSRF protection is disabled. HTTP Basic is a temporary step until the JWT filter replaces it.

## API

All routes are under `/api/v1`. `POST` returns a `Location` header pointing to the new resource.

### Rooms

| Method | Path                  | Description    | Success |
|--------|-----------------------|----------------|---------|
| GET    | `/api/v1/rooms`       | List all rooms | 200     |
| GET    | `/api/v1/rooms/{id}`  | Get a room     | 200     |
| POST   | `/api/v1/rooms`       | Create a room  | 201     |
| PUT    | `/api/v1/rooms/{id}`  | Update a room  | 200     |
| DELETE | `/api/v1/rooms/{id}`  | Delete a room  | 204     |

### Users

| Method | Path                  | Description    | Success |
|--------|-----------------------|----------------|---------|
| GET    | `/api/v1/users`       | List all users | 200     |
| GET    | `/api/v1/users/{id}`  | Get a user     | 200     |
| POST   | `/api/v1/users`       | Create a user  | 201     |
| PUT    | `/api/v1/users/{id}`  | Update a user  | 200     |
| DELETE | `/api/v1/users/{id}`  | Delete a user  | 204     |

### Reservations

| Method | Path                          | Description            | Success |
|--------|-------------------------------|------------------------|---------|
| GET    | `/api/v1/reservations`        | List all reservations  | 200     |
| GET    | `/api/v1/reservations/{id}`   | Get a reservation      | 200     |
| POST   | `/api/v1/reservations`        | Create a reservation   | 201     |
| PUT    | `/api/v1/reservations/{id}`   | Reschedule a reservation | 200   |
| PATCH  | `/api/v1/reservations/{id}/cancel` | Cancel a reservation | 200 |
| DELETE | `/api/v1/reservations/{id}`   | Delete a reservation   | 204     |

### Request examples

Request and response bodies are DTOs, and request bodies are validated with Bean Validation (invalid input returns `400`, see [Error handling](#error-handling)).

#### Create a room

`active` is not sent on create: new rooms are always active.

```json
{ "name": "Study Room 01", "capacity": 6 }
```

#### Update a room

```json
{ "name": "Study Room 01", "capacity": 8, "active": false }
```

#### Create a user

This route is public. `password` must have 8 to 72 characters (see [Current limitations](#current-limitations)). The response includes the user's `role` and never the password.

```json
{ "name": "Maria Souza", "email": "maria.souza@email.com", "password": "my-password-123" }
```

`PUT /api/v1/users/{id}` updates only `name` and `email`.

#### Create a reservation

The user and room are sent by id. `startsAt` must be in the future and `endsAt` must be after `startsAt`. The room must be active. New reservations start as `ACTIVE`.

```json
{
  "userId": 1,
  "roomId": 1,
  "startsAt": "2027-03-10T10:00:00Z",
  "endsAt": "2027-03-10T11:00:00Z"
}
```

Response:

```json
{
  "id": 1,
  "user": { "id": 1, "name": "Maria Souza" },
  "room": { "id": 1, "name": "Study Room 01" },
  "startsAt": "2027-03-10T10:00:00Z",
  "endsAt": "2027-03-10T11:00:00Z",
  "status": "ACTIVE",
  "createdAt": "2026-11-16T15:00:00Z"
}
```

`PUT /api/v1/reservations/{id}` only reschedules: it accepts `startsAt` and `endsAt`. The status is not editable through it. Rescheduling follows the same rules as cancelling (see [Business rules](#business-rules)).

### Business rules

- A room cannot have two overlapping `ACTIVE` reservations. This is checked on create and on reschedule (a reservation never conflicts with itself).
- Back-to-back reservations are allowed: one ending at 11:00 does not conflict with one starting at 11:00.
- `CANCELLED` reservations do not block the room.
- The overlap check happens in the service and is not safe under concurrent requests yet.
- A reservation can only be cancelled through `PATCH /api/v1/reservations/{id}/cancel`. The status changes to `CANCELLED`.
- Cancelling and rescheduling share the same rule: the reservation must be `ACTIVE` and its **current** start time must be more than 2 hours away. Rescheduling is checked against the saved start time, not the new one, so a late reservation cannot be moved and then cancelled.
- Reservations can only be created or rescheduled for active rooms. Cancelling is still allowed after a room is deactivated.

### Error handling

Errors share one JSON format. `errors` is only present for validation failures.

```json
{
  "timestamp": "2026-11-21T20:45:53Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/rooms",
  "errors": [
    { "field": "capacity", "message": "Room capacity must be at least 1" }
  ]
}
```

| Status | When                                                                 | `message`                          |
|--------|----------------------------------------------------------------------|------------------------------------|
| 400    | Request body fails validation                                        | `Validation failed` (plus `errors`) |
| 400    | Malformed JSON, wrong types or invalid enum/date format              | `Malformed JSON request`           |
| 404    | Room, user or reservation id does not exist                          | `Room with id 9999 not found`      |
| 401    | Login with a wrong password or an unknown e-mail                     | generic message, does not say which one is wrong |
| 409    | Deleting a room or user that has reservations                        | `Data integrity violation`         |
| 409    | Creating or updating a user with an e-mail already in use            | `The email is already in use`      |
| 409    | Reservation overlaps an active reservation in the same room          | `The room is already reserved for the given time range` |
| 409    | Cancelling or rescheduling a reservation that is not active          | `Only active reservations can be changed` |
| 409    | Cancelling or rescheduling less than 2 hours before it starts        | `Reservations can only be changed up to 2 hours before the start time` |
| 409    | Creating or rescheduling a reservation for an inactive room          | `Cannot create or update a reservation for an inactive room` |

### Current limitations

- Roles (`USER`, `ADMIN`) are stored but not enforced yet: any authenticated user can call any protected route, and there is no way to create an administrator.
- A user's password cannot be changed yet.
- Passwords longer than 72 bytes (the BCrypt limit) cause a server error. Accented characters take more than one byte, so the limit can be reached with fewer than 72 characters.
- `401` responses from protected routes (missing or invalid credentials) do not follow the standard error format. Only login failures do.
- The JWT is issued but not validated yet, and the login `401` message comes from Spring and changes with the JVM language.
- Unexpected server errors are not handled globally and fall back to Spring's default error body.
- Invalid path variables (e.g. `GET /api/v1/rooms/abc`) and unknown routes also return Spring's default error body instead of the standard format.
- `DELETE` on a reservation ignores the cancellation rules. It will be restricted to administrators once authentication is added.
- Deactivating a room does not cancel its existing reservations: they stay `ACTIVE` and can be cancelled, but not rescheduled.
- E-mail uniqueness is case-sensitive: `Ana@email.com` and `ana@email.com` are accepted as different addresses.

## Database schema

Defined in `V1__create_tables.sql` and `V2__add_auth_to_users.sql`:

- `users`: name, unique email, password hash, role (`USER` or `ADMIN`)
- `room`: name, capacity (> 0), active flag
- `reservation`: user, room, status (`ACTIVE`, `CANCELLED`, `COMPLETED`), start/end time (end must be after start)
