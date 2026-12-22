# Event Booking API

A high-concurrency Hotel & Event Venue Reservation REST API built with **Java 21**, **Spring Boot 3**, **PostgreSQL 16**, and **JWT**, engineered with pessimistic database row locking to prevent double-bookings under simultaneous traffic.

## Key Engineering Highlights
- **Double-Booking Prevention:** Uses `@Lock(LockModeType.PESSIMISTIC_WRITE)` and transactional isolation so overlapping reservation requests on the same venue cannot both succeed.
- **Dynamic Pricing Engine:** Implements an extensible Strategy Pattern for weekend surge pricing, seasonal rates, and multi-day discounts.
- **Parallel Availability Search:** Uses `CompletableFuture` to check availability and compute dynamic quotes concurrently across venues, plus `@Async` event listeners for post-commit booking confirmations.
- **Stateless RBAC Security:** JWT authentication separating `ROLE_USER` (browse venues, create/cancel own bookings) and `ROLE_ADMIN` (manage venues, view occupancy).

## Tech Stack
- **Language & Framework:** Java 21, Spring Boot 3, Spring Web, Spring Security, Spring Data JPA, Bean Validation
- **Database & Migrations:** PostgreSQL 16, Flyway (with automatic demo seed data)
- **Testing & DevOps:** JUnit 5, Mockito, AssertJ, MockMvc, Testcontainers, JaCoCo, Docker Compose, GitHub Actions CI

## Quickstart

### Prerequisites
- Java 21+
- Docker & Docker Compose

### Run Locally
```bash
docker compose up -d
./mvnw spring-boot:run
```

### Pre-Seeded Demo Accounts
Flyway automatically seeds test users and sample venues on startup:

| Role | Email | Password |
| :--- | :--- | :--- |
| **User** | `demo@eventbooking.local` | `Password123!` |
| **Admin** | `admin@eventbooking.local` | `Password123!` |
