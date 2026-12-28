# Student Management Microservices Architecture

```mermaid
flowchart TB
    Client["Client (React / Angular / Postman)"] --> GW["API Gateway (:8080)"]
    GW --> Eureka["Eureka Discovery Server (:8761)"]
    GW -->|/api/students/**| Student["Student Service (:8081)\nSwagger + Resilience4J + Kafka Producer"]
    GW -->|/api/courses/**| Course["Course Service (:8082)\nSwagger"]
    GW -->|/api/marks/**| Marks["Marks Service (:8083)\nSwagger + Kafka Consumer"]
    Student -.->|Circuit Breaker + OpenFeign| Course
    Student -->|student-events topic| Kafka[["Apache Kafka (:9092)"]]
    Kafka --> Marks
    Student --> SDB[("MySQL: student_service_db")]
    Course --> CDB[("MySQL: course_service_db")]
    Marks --> MDB[("MySQL: marks_service_db")]
```
