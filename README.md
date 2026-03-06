# Movie Ticket Booking Platform

> Domain Exercise Solution — XYZ Online Movie Booking Platform (B2B + B2C)

## Quick Start

```bash
# Prerequisites: Java 17+, PostgreSQL, Redis
git clone <your-repo-url>
cd movie-booking-platform

# Set up DB (create DB + run schema.sql)
createdb booking_db
psql booking_db < src/main/resources/schema.sql

# Run
./mvnw spring-boot:run

# Swagger UI
open http://localhost:8080/api/v1/swagger-ui.html
```

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────┐
│                        API Gateway                          │
│               (Rate Limiting, Auth, Routing)                │
└──────────────┬──────────────┬──────────────────────────────┘
               │              │
    ┌──────────▼──┐    ┌──────▼────────┐
    │  B2C Service│    │  B2B Service  │
    │  (Customers)│    │  (Theatres)   │
    └──────┬──────┘    └──────┬────────┘
           │                  │
    ┌──────▼──────────────────▼────────┐
    │         Core Domain Services     │
    │  ShowService | BookingService    │
    │  DiscountEngine | InventoryMgr   │
    └──────┬────────────────┬──────────┘
           │                │
    ┌──────▼──────┐  ┌──────▼──────┐
    │  PostgreSQL │  │   Redis     │
    │  (Primary)  │  │   (Cache)   │
    └─────────────┘  └─────────────┘
```

## Implemented Scenarios

### ✅ READ Scenario
**Browse theatres running a movie in a city on a selected date**

```
GET /api/v1/shows/browse?movieId=1&city=Mumbai&date=2024-12-20
```

Returns all theatres + timings grouped by theatre with applicable offer preview.

### ✅ WRITE Scenario
**Book movie tickets** (seat selection + discount + optimistic locking)

```
POST /api/v1/bookings
{
  "showId": 10,
  "userId": 5,
  "seatIds": [101, 102, 103]
}
```

Auto-applies best discount. 3-ticket booking for afternoon show → higher of 20% afternoon vs 50% third-ticket is selected.

**Show CRUD (Theatre Partners)**
```
POST   /api/v1/shows          # Create show
PUT    /api/v1/shows/{id}     # Update show
DELETE /api/v1/shows/{id}     # Cancel show
```

**Cancel bookings**
```
POST /api/v1/bookings/cancel  # Full or partial cancellation
```

---

## Design Patterns Used

| Pattern | Where | Why |
|---------|-------|-----|
| **Strategy** | `DiscountStrategy` | Add new offers without changing booking logic |
| **Builder** | All DTOs and Entities | Readable, immutable object construction |
| **Repository** | Data access layer | Abstraction over JPA queries |
| **Template Method** | `OncePerRequestFilter` (JWT) | Reusable filter lifecycle |
| **Facade** | Service layer | Single entry point for complex operations |

---

## Key Design Decisions

### Concurrency: Seat Double-Booking Prevention
Two-layer approach:
1. **Optimistic Locking** (`@Version` on `ShowSeatInventory`) — DB-level conflict detection
2. **Seat Locking with TTL** — Seats are LOCKED for 10 minutes during payment window

### Discount Engine
- Strategy Pattern — each offer is an independent strategy
- Engine selects **best applicable offer** (highest discount wins)
- Easily extensible: add new `DiscountStrategy` bean, zero code change needed elsewhere

### Caching
- Show browse results cached in Redis (5-min TTL)
- Cache evicted on show create/update/delete (B2B write operations)

### Soft Deletes
Shows are never hard-deleted. Status transitions: `SCHEDULED → CANCELLED`

---

## Data Model

```
movies          ──< shows >──  theatres
                      │              │
               show_seat_inventory   screens
                      │                │
                  booked_seats ──< seats
                      │
                  bookings
```

Key constraints:
- `show_seat_inventory` has `@Version` for optimistic locking
- `bookings` has unique `booking_reference`
- Composite unique on `(screen_id, row_number, seat_number)` for seats

---

## Non-Functional Requirements (Design Notes)

### Scalability
- Stateless services → horizontal scaling behind load balancer
- Redis cache reduces DB load on high-traffic browse endpoints
- DB connection pooling via HikariCP (pool size: 20)

### Availability (99.99% target)
- Multi-AZ deployment on AWS (RDS + ElastiCache in multiple AZs)
- Circuit breaker (Resilience4j) on payment gateway calls
- Health checks via Spring Actuator

### Security
- JWT-based stateless auth with role separation (CUSTOMER / THEATRE_PARTNER / ADMIN)
- OWASP: Input validation, parameterized queries (JPA), HTTPS enforced, rate limiting at gateway
- Secrets in environment variables (never in code)

### Payment Integration
- Booking created in `PENDING` status → redirect to payment gateway
- Payment webhook updates status to `CONFIRMED` or `PAYMENT_FAILED`
- Idempotent payment processing with unique `payment_id`

---

## API Reference

Full Swagger docs at: `http://localhost:8080/api/v1/swagger-ui.html`

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| GET | `/shows/browse` | Public | Browse shows by movie+city+date |
| POST | `/shows` | THEATRE_PARTNER | Create a show |
| PUT | `/shows/{id}` | THEATRE_PARTNER | Update a show |
| DELETE | `/shows/{id}` | THEATRE_PARTNER | Cancel a show |
| POST | `/bookings` | CUSTOMER | Book tickets |
| POST | `/bookings/cancel` | CUSTOMER | Cancel booking |

---

## Sections Skipped (with notes)
- **UI**: Not required per assignment instructions
- **Payment gateway actual integration**: Design explained in architecture doc; Stripe/Razorpay integration follows same webhook pattern
- **Internationalization**: Designed for via `language` field on Movie and city-based routing; full i18n library integration not implemented
- **Monitoring stack**: Actuator + Prometheus endpoints exposed; Grafana dashboard setup not included

---

## Tech Stack
- **Language**: Java 17
- **Framework**: Spring Boot 3.2
- **Database**: PostgreSQL 15
- **Cache**: Redis 7
- **Security**: Spring Security + JWT
- **Docs**: SpringDoc OpenAPI (Swagger UI)
- **Build**: Maven
