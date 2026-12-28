# Day-08: Convert Monolith into Microservices

Splits the monolithic Student Management application into 3 independent Spring Boot microservices with separate databases/schemas.

| Service | Port | Database Schema | Base Path |
|---|---|---|---|
| `student-service` | `8081` | `student_service_db` | `/api/students` |
| `course-service` | `8082` | `course_service_db` | `/api/courses` |
| `marks-service` | `8083` | `marks_service_db` | `/api/marks` |

## Run Each Service Independently
```powershell
cd student-service; mvn spring-boot:run
cd course-service;  mvn spring-boot:run
cd marks-service;   mvn spring-boot:run
```

## Postman Testing
Import `postman/Microservices-Split.postman_collection.json`.
