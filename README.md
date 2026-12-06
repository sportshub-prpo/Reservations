# SportHub - Reservation Service

## Overview

The Reservation Service is a microservice responsible for managing court and activity reservations within the SportHub platform.

The service supports:
- Court reservations for specific time slots.
- Activity reservations with limited participant capacity.
- Reservation cancellation and rescheduling.
- Court and activity availability checks.
- Retrieval of user reservations.
- Prevention of overlapping court reservations.
- Prevention of activity overbooking.

## REST API

Base path: `/v1`

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/v1/reservations` | Create a court or activity reservation |
| GET | `/v1/reservations/{id}` | Retrieve a reservation by ID |
| GET | `/v1/reservations/me` | Retrieve current user's reservations |
| DELETE | `/v1/reservations/{id}` | Cancel a reservation |
| PATCH | `/v1/reservations/{id}` | Reschedule a court reservation |
| GET | `/v1/reservations/courts/{courtId}/availability` | Retrieve available court time slots |
| GET | `/v1/reservations/activities/{activityId}/availability` | Retrieve remaining activity capacity |

## 1. Create a reservation

**POST** `/v1/reservations`

### Court reservation

```json
{
  "type": "COURT",
  "courtId": 12,
  "startAt": "2026-12-10T14:00:00+01:00",
  "endAt": "2026-12-10T15:00:00+01:00"
}
```

### Activity reservation

```json
{
  "type": "ACTIVITY",
  "activityId": 5
}
```

The user ID is obtained from the authentication token.

For activity reservations, the start and end times are determined by the scheduled activity.

### Response codes

- `201 Created` - Reservation successfully created.
- `400 Bad Request` - Invalid reservation data.
- `401 Unauthorized` - Authentication required.
- `404 Not Found` - Court or activity does not exist.
- `409 Conflict` - Court is unavailable or activity is full.

## 2. Retrieve a reservation

**GET** `/v1/reservations/{id}`

### Example response

```json
{
  "id": 1,
  "userId": 7,
  "type": "COURT",
  "courtId": 12,
  "activityId": null,
  "startAt": "2026-12-10T14:00:00+01:00",
  "endAt": "2026-12-10T15:00:00+01:00",
  "status": "CONFIRMED"
}
```

### Response codes

- `200 OK` - Reservation retrieved.
- `401 Unauthorized` - Authentication required.
- `403 Forbidden` - Access denied.
- `404 Not Found` - Reservation does not exist.

## 3. Retrieve my reservations

**GET** `/v1/reservations/me`

### Optional query parameters

| Parameter | Type | Description |
|-----------|------|-------------|
| type | String | COURT or ACTIVITY |
| status | String | Filter by reservation status |
| limit | Integer | Maximum number of results |
| offset | Integer | Pagination offset |

### Example

```http
GET /v1/reservations/me?type=COURT&status=CONFIRMED&limit=10
```

### Response codes

- `200 OK` - Reservations retrieved.
- `400 Bad Request` - Invalid query parameters.
- `401 Unauthorized` - Authentication required.

## 4. Cancel a reservation

**DELETE** `/v1/reservations/{id}`

Cancels an existing reservation and releases the reserved court time slot or activity capacity.

Cancelled reservations remain stored for historical purposes.

### Response codes

- `204 No Content` - Reservation successfully cancelled.
- `401 Unauthorized` - Authentication required.
- `403 Forbidden` - Access denied.
- `404 Not Found` - Reservation does not exist.
- `409 Conflict` - Reservation cannot be cancelled.

## 5. Reschedule a reservation

**PATCH** `/v1/reservations/{id}`

Updates the time slot of an existing court reservation.

Activity reservations cannot be rescheduled.

### Request body

```json
{
  "startAt": "2026-12-10T16:00:00+01:00",
  "endAt": "2026-12-10T17:00:00+01:00"
}
```

### Response codes

- `200 OK` - Reservation successfully updated.
- `400 Bad Request` - Invalid request.
- `401 Unauthorized` - Authentication required.
- `403 Forbidden` - Access denied.
- `404 Not Found` - Reservation does not exist.
- `409 Conflict` - Requested time slot is unavailable or reservation cannot be rescheduled.

## 6. Check court availability

**GET** `/v1/reservations/courts/{courtId}/availability`

### Query parameters

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| date | Date | Yes | Requested date |

### Example

```http
GET /v1/reservations/courts/12/availability?date=2026-12-10
```

### Example response

```json
{
  "courtId": 12,
  "facilityId": 3,
  "date": "2026-12-10",
  "availableSlots": [
    {
      "startAt": "2026-12-10T08:00:00+01:00",
      "endAt": "2026-12-10T10:00:00+01:00"
    },
    {
      "startAt": "2026-12-10T14:00:00+01:00",
      "endAt": "2026-12-10T16:00:00+01:00"
    }
  ]
}
```

### Response codes

- `200 OK` - Available time slots retrieved.
- `400 Bad Request` - Invalid date.
- `404 Not Found` - Court does not exist.

## 7. Check activity availability

**GET** `/v1/reservations/activities/{activityId}/availability`

### Example response

```json
{
  "activityId": 5,
  "capacity": 20,
  "reservedSpots": 14,
  "availableSpots": 6,
  "available": true
}
```

### Response codes

- `200 OK` - Activity availability retrieved.
- `404 Not Found` - Activity does not exist.

## Reservation types

| Type | Description |
|------|-------------|
| COURT | Reservation of a specific court for a selected time slot |
| ACTIVITY | Reservation of a participant spot in a scheduled activity |

## Reservation statuses

| Status | Description |
|--------|-------------|
| CONFIRMED | Reservation is active |
| CANCELLED | Reservation has been cancelled |
| COMPLETED | Reservation has been completed |

## Business rules

- A reservation must reference either a court or an activity, but not both.
- A court belongs to a facility.
- Courts must not have overlapping reservations.
- Court reservations must respect facility opening hours and court availability.
- Courts hosting scheduled activities must not be available for individual reservations during those activities.
- Activity reservations must not exceed the activity capacity.
- A user cannot register for the same activity more than once.
- Reservations cannot be created for past time slots.
- The reservation end time must be after its start time.
- Users can only manage their own reservations.
- Availability must be checked again when creating or rescheduling a reservation.
- Cancelled reservations do not affect availability.

## Microservice dependencies

| Service | Purpose |
|---------|---------|
| Facility Service | Retrieve facility information and opening hours |
| Court Service | Validate courts and retrieve court information |
| Activity Service | Retrieve activity schedules and capacity |
| User Service | Retrieve user information when required |

Communication between microservices is performed through REST APIs using MicroProfile REST Client.

Each microservice manages its own data independently.

## Authentication

The service uses JWT Bearer authentication for protected endpoints.

```http
Authorization: Bearer <access_token>
```

## Project structure

```text
reservation-service/
├── pom.xml
├── reservation-api/
│   ├── pom.xml
│   └── src/
├── reservation-services/
│   ├── pom.xml
│   └── src/
├── reservation-persistence/
│   ├── pom.xml
│   └── src/
├── Dockerfile
├── README.md
└── .github/
    └── workflows/
```

## Technologies

- Java
- Quarkus
- Jakarta REST
- Jakarta CDI
- Jakarta Persistence (JPA)
- Jakarta Transactions (JTA)
- MicroProfile REST Client
- OpenAPI
- PostgreSQL
- Liquibase
- Maven
- Docker
- Kubernetes
- GitHub Actions
