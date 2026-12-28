# Day-14: Backend Mini Project — Student Management Microservices

Integrated end-to-end backend microservices submission combining every required technology from the Wipro TalentNext Backend curriculum:

1. **Student Registration Service (`8081`)** — MySQL (`student_service_db`), Springdoc Swagger UI, Resilience4J Circuit Breaker, Kafka Producer (`student-events`), JUnit 5 & Mockito tests
2. **Course Management Service (`8082`)** — MySQL (`course_service_db`), Springdoc Swagger UI, Eureka Client
3. **Marks Management Service (`8083`)** — MySQL (`marks_service_db`), Springdoc Swagger UI, Kafka Consumer (`student-events`), Eureka Client
4. **Eureka Discovery Server (`8761`)** — Service Registry
5. **Spring Cloud API Gateway (`8080`)** — Unified entry point routing `/api/students/**`, `/api/courses/**`, `/api/marks/**`

## Submission Artifacts
- **Source Code:**
  - `eureka-server/` (from Day-09)
  - `api-gateway/` (from Day-10)
  - `student-service/` (MySQL + Swagger + Resilience4J + Kafka Producer + Eureka + Tests)
  - `course-service/` (MySQL + Swagger + Eureka)
  - `marks-service/` (MySQL + Swagger + Kafka Consumer + Eureka)
- **Database Scripts:** [sql/init-databases.sql](./sql/init-databases.sql)
- **Kafka Setup:** [docker-compose.yml](./docker-compose.yml)
- **Postman Collection:** [postman/Backend-Mini-Project.postman_collection.json](./postman/Backend-Mini-Project.postman_collection.json)
- **Architecture Diagram:** [docs/architecture.md](./docs/architecture.md)

## Quick Start
```powershell
# 1. Start Kafka
docker compose up -d

# 2. Initialize MySQL databases
mysql -u root -p < sql/init-databases.sql

# 3. Start services in order
#    eureka-server (8761) -> course-service (8082) -> marks-service (8083) -> student-service (8081) -> api-gateway (8080)
```
