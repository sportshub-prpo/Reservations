# SportHub – Reservation Service
SportHub is a microservice-based platform for finding sports facilities, booking sports spaces and joining scheduled activities. The Reservation Service manages the reservation lifecycle and checks availability and activity capacity.

## Features

- Create, retrieve, cancel and reschedule space reservations.
- Register for scheduled activities and check remaining capacity.
- List user reservations with filtering and pagination.
- Check space availability against opening hours, slot duration, existing reservations and scheduled activities.
- Reject conflicting space bookings, duplicate active activity registrations and bookings above the activity capacity.
- Store reservations and their statuses in PostgreSQL.

## Project structure

```text
reservation-service/
├── reservation-api/          # REST endpoints, OpenAPI, DTOs, REST tests
├── reservation-services/     # CDI business logic, transactions, unit tests
├── reservation-persistence/  # DAO, JPA entities, mapper, Panache, Liquibase
├── deployment/
│   └── docker-compose.yml    # Local PostgreSQL
├── .github/workflows/       # CI workflows
├── pom.xml                  # Parent Maven configuration
├── README.md
├── ADR-001.md
└── C4-context.md
```

Module dependencies: `reservation-api → reservation-services → reservation-persistence`.

## Getting started

Requirements: JDK matching the parent `pom.xml`, Docker with Docker Compose, and Git. The Maven Wrapper is included, so a separate Maven installation is not required.

Run the following commands from the repository root (Windows PowerShell):

```powershell
docker compose -f deployment/docker-compose.yml up -d
.\mvnw.cmd clean install -DskipTests
.\mvnw.cmd -pl reservation-api quarkus:dev
```

On Linux/macOS, replace `.\mvnw.cmd` with `./mvnw`.

Local application: `http://localhost:8080` (default Quarkus port).

The local PostgreSQL database is `reservations`, exposed on `localhost:5433`. Liquibase applies database migrations at startup; Hibernate validates the schema. The Docker volume preserves data across container restarts. Database credentials must match the local Compose and application configurations; development credentials must not be used in production.

To stop the development database without deleting its data:

```powershell
docker compose -f deployment/docker-compose.yml down
```

## REST API

The paths below match the current REST tests. A versioned API prefix may be introduced separately. Refer to the OpenAPI specification in `reservation-api` for the request and response schemas.

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/reservations` | Create a space or activity reservation |
| GET | `/reservations/{id}` | Retrieve a reservation |
| GET | `/reservations/me` | List a user's reservations |
| PATCH | `/reservations/{id}` | Reschedule a space reservation |
| DELETE | `/reservations/{id}` | Cancel a reservation |
| GET | `/reservations/spaces/{spaceId}/availability?date=YYYY-MM-DD` | Check available time slots |
| GET | `/reservations/activities/{activityId}/availability` | Check remaining capacity |

Reservation types: `SPACE`, `ACTIVITY`. Reservation statuses: `CONFIRMED`, `CANCELLED`, `COMPLETED`. Activity reservation times are taken from the activity schedule. Cancelled reservations are retained for history.

## Build and test

Run the full build and test suite:

```powershell
.\mvnw.cmd clean verify
```

Run business logic unit tests only:

```powershell
.\mvnw.cmd -pl reservation-services -am test
```

- `ReservationServiceTest`: JUnit and Mockito tests of CDI business logic, with a mocked DAO.
- `ReservationResourceTest`: Quarkus and RestAssured HTTP tests using JPA and PostgreSQL, with activity data mocked.

REST tests require Docker and an isolated test database (Quarkus Dev Services). They clear reservation data before each test; never point the test profile at a development or production database.

## Technologies

Java · Quarkus · Jakarta REST/CDI/JPA/JTA · Hibernate ORM with Panache · OpenAPI · PostgreSQL · Liquibase · Maven · JUnit · Mockito · RestAssured · Docker
