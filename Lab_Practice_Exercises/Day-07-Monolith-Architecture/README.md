# Day-07: Introduction to Microservices (Modular Monolith)

Single Spring Boot application containing four logical modules:
- **Student Module** (`/api/students`)
- **Course Module** (`/api/courses`)
- **Marks Module** (`/api/marks`)
- **Department Module** (`/api/departments`)

## Module Dependencies
- `Marks` depends on `Student` (`studentId`) and `Course` (`courseId`).
- `Student` depends on `Department` (`departmentId`).
- `Course` references `Department` (`department`).

## Monolithic Architecture Diagram

```mermaid
flowchart TB
    Client["Client (Postman / React / Angular)"] --> App["Single Spring Boot Monolith (:8080)"]
    subgraph App
      SM["Student Module"]
      CM["Course Module"]
      MM["Marks Module"]
      DM["Department Module"]
    end
    MM --> SM
    MM --> CM
    SM --> DM
    CM --> DM
    App --> DB[("Single Shared MySQL Database")]
```

## Monolithic vs. Microservices Comparison

| Aspect | Monolithic Architecture | Microservices Architecture |
|---|---|---|
| Deployment | Single WAR/JAR unit | Independent services deployed separately |
| Scaling | Scale entire app | Scale individual hot services (e.g., Student/Marks) |
| Database | Shared single database | Database-per-service / isolated schemas |
| Fault Isolation | Bug in one module can crash whole app | Failures isolated via Resilience4J circuit breakers |
| Complexity | Low initial ops complexity | Higher ops complexity (Eureka, Gateway, Kafka) |
| Team Autonomy | Tightly coupled release cycle | Independent teams and tech stacks |

## Run & Test
```powershell
mvn spring-boot:run
mvn test
```
