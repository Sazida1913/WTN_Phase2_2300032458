# StayPulse — Hotel Booking & Management System

Full-stack **React + Vite + Bootstrap** and **Java 21 / Spring Boot 4.1.4** microservices platform with JWT authentication, role-based access control (`CUSTOMER`, `MANAGER`, `ADMIN`), real hotel browsing/search, room availability, transactional bookings, and optional extended microservices (Payments, Reviews, Notifications/Kafka, Eureka, API Gateway).

---

## Project Architecture

| Module | Port | Database (MySQL 8) | Role |
|---|---:|---|---|
| `StayPulse/` | `5173` | — | React 19 + Vite + Bootstrap 5 frontend |
| `auth-service/` | `8081` | `staypulse_auth` | Registration, BCrypt login, JWT issuance, profile, admin user role management |
| `hotel-service/` | `8082` | `staypulse_hotel` | Hotel CRUD, manager ownership, admin approval, real search (`OpenStreetMap` + optional `SerpApi Google Hotels`) |
| `room-service/` | `8083` | `staypulse_room` | Room CRUD, categories, pricing, capacity, availability by date |
| `booking-service/` | `8084` | `staypulse_booking` | Server-side price calculation, overlap prevention, pessimistic/in-process locking, cancel/check-in/check-out |
| `payment-service/` *(extended)* | `8085` | `staypulse_payment` | Razorpay Sandbox order/verify/refund, invoices, Kafka `PaymentCompleted` producer |
| `review-service/` *(extended)* | `8086` | `staypulse_review` | Verified stay reviews (`CHECKED_OUT` only) & rating aggregation |
| `notification-service/` *(extended)* | `8087` | `staypulse_notification` | Kafka consumer with idempotent `processed_events` deduplication + DLT retry handler |
| `eureka-server/` *(cloud)* | `8761` | — | Netflix Eureka service discovery |
| `api-gateway/` *(cloud)* | `8080` | — | Spring Cloud Gateway WebMVC router |

---

## Quick Start (Local Development)

### Prerequisites
- Java 21 (`JAVA_HOME` configured)
- Node.js 20+ / npm
- MySQL 8.0 running on `localhost:3306`

### 1. Environment Variables (Never Commit `.env`)
Each microservice reads an optional gitignored `.env` file via `spring.config.import=optional:file:.env[.properties]`. Copy `.env.example` → `.env` in each service and set:

- `DB_PASSWORD` — your MySQL `root` password
- `JWT_SECRET` — **same** Base64 secret (≥ 256-bit / 32 bytes) across all backend services  
  Generate in PowerShell:
  ```powershell
  [Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Minimum 0 -Maximum 256 }))
  ```
- `INTERNAL_SERVICE_KEY` — **same** shared secret across `room-service`, `booking-service`, `payment-service`
- `EUREKA_ENABLED=false` (default for standalone local development; set `true` when running `eureka-server`)
- Optional `SERPAPI_KEY` in `hotel-service/.env` for live nightly prices & Google Hotels photos (otherwise uses zero-key OpenStreetMap)
- Optional `RAZORPAY_KEY_ID` / `RAZORPAY_KEY_SECRET` in `payment-service/.env` for Razorpay test-mode payments

### 2. Start Everything in One Command
From the project root (`hotel booking/`):
```powershell
.\start-staypulse.ps1
```
Optional flags:
- `.\start-staypulse.ps1 -IncludeExtended` — also starts `payment-service`, `review-service`, `notification-service`
- `.\start-staypulse.ps1 -IncludeCloud` — also starts `eureka-server` (`8761`) and `api-gateway` (`8080`, skipped if port `8080` is already in use)

To stop all StayPulse backend services without stopping MySQL:
```powershell
.\stop-staypulse.ps1
```

---

## Key REST API Endpoints

Each running microservice exposes Swagger/OpenAPI docs at `http://localhost:<port>/swagger-ui/index.html` and JSON at `http://localhost:<port>/v3/api-docs`.

### Auth Service (`http://localhost:8081`)
- `POST /api/auth/register` — Register a customer (`CUSTOMER` role enforced server-side)
- `POST /api/auth/login` — Authenticate with BCrypt & receive signed JWT `{ token, tokenType, expiresIn, user }`
- `GET /api/users/me` — Authenticated user profile (requires `Bearer <jwt>`)
- `GET /api/admin/users` | `PATCH /api/admin/users/{id}/role` — Admin user role management

### Hotel Service (`http://localhost:8082`)
- `GET /api/hotels/search?city=&name=&minPrice=&maxPrice=&minRating=&includeExternal=true&includeUnrated=false` — Combined StayPulse + real hotel directory search with typo-tolerant name matching
- `GET /api/hotels` | `GET /api/hotels/{id}` — Approved StayPulse hotels
- `GET /api/hotels/my` | `POST /api/hotels` | `PUT /api/hotels/{id}` | `DELETE /api/hotels/{id}` — Manager/Admin hotel CRUD
- `GET /api/admin/hotels` | `PATCH /api/admin/hotels/{id}/approval` — Admin approval/rejection

### Room Service (`http://localhost:8083`)
- `GET /api/rooms/hotel/{hotelId}` | `GET /api/rooms/hotel/{hotelId}/available?checkIn=&checkOut=&guests=`
- `POST /api/rooms` | `PUT /api/rooms/{id}` | `PATCH /api/rooms/{id}/availability` | `DELETE /api/rooms/{id}`

### Booking Service (`http://localhost:8084`)
- `POST /api/bookings` — Server-side price calculation + overlap/concurrency protection
- `GET /api/bookings/my` | `GET /api/bookings/{id}` | `PATCH /api/bookings/{id}/cancel`
- `GET /api/bookings/manager` | `PATCH /api/bookings/{id}/check-in` | `PATCH /api/bookings/{id}/check-out`
- `GET /api/admin/bookings` — Admin booking monitoring

### Extended Services (`8085`, `8086`, `8087`)
- `payment-service`: `POST /api/payments/initiate`, `POST /api/payments/verify`, `GET /api/payments/my`, `GET /api/payments/{id}/invoice`, `POST /api/payments/{id}/refund`
- `review-service`: `GET /api/reviews/hotel/{hotelId}`, `GET /api/reviews/my`, `POST /api/reviews`, `DELETE /api/reviews/{id}`
- `notification-service`: `GET /api/notifications/my`, `PATCH /api/notifications/{id}/read`, `GET /api/admin/notifications`

---

## Security Highlights
- Passwords hashed with BCrypt and marked `@JsonIgnore`; never returned in any API response.
- JWT secrets and DB credentials live strictly outside Git in `.env` files.
- Roles are enforced server-side with Spring Security; `auth-service` reloads authoritative roles from MySQL on every request.
- Self-registration always assigns `CUSTOMER`; booking totals are always computed server-side from `room-service` prices; payment verification validates Razorpay HMAC-SHA256 signatures server-side.
- No raw card details are ever handled or stored.

---

## Running Tests
```powershell
# Backend (per service)
cd auth-service; .\mvnw.cmd "-Dtest=JwtServiceTest,AuthServiceTest,AuthSecurityIntegrationTest" test
cd ..\hotel-service; .\mvnw.cmd test
cd ..\room-service; .\mvnw.cmd test
cd ..\booking-service; .\mvnw.cmd test

# Frontend
cd ..\StayPulse; npm.cmd run build; npm.cmd run lint
```

## Notes / Known Limitations
- If `SERPAPI_KEY` is blank in `hotel-service/.env`, real hotel listings come from OpenStreetMap (no fabricated prices/ratings; cards provide direct Booking.com & Google Hotels links).
- `payment-service` requires valid Razorpay test credentials (`RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`) — it intentionally fails with HTTP `503` instead of returning fake payment success.
- `notification-service` requires a running Kafka broker (`KAFKA_BOOTSTRAP_SERVERS`) when `KAFKA_AUTO_STARTUP=true`.
- Note on `booking-service`, `payment-service`, `review-service`, `notification-service`, `eureka-server`, and `api-gateway`: verify tests/startup after adding external dependencies (Kafka/Eureka/Razorpay) if enabling those optional services.
