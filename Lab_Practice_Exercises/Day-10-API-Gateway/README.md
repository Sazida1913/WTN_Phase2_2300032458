# Day-10: Spring Cloud Gateway

Routes all microservice requests through a single API Gateway on port `8080` using Eureka discovery (`lb://`).

## Configured Routes
- `/api/students/**` → `lb://STUDENT-SERVICE`
- `/api/courses/**` → `lb://COURSE-SERVICE`
- `/api/marks/**` → `lb://MARKS-SERVICE`

## Direct Access vs. Gateway Access Comparison

| Aspect | Direct Access (`8081/8082/8083`) | API Gateway Access (`8080`) |
|---|---|---|
| Entry Point | Clients must know every port | Single unified entry URL |
| Load Balancing | Manual / client-side | Automatic via Eureka + `lb://` |
| Cross-Cutting Concerns | Duplicated in every service | Centralized (CORS, auth, rate limit, logging) |
| Service Refactoring | Breaks client URLs | Clients remain unaffected |

## Run
Start `Day-09-Eureka-OpenFeign` services first, then run `mvn spring-boot:run` in `api-gateway/` and test:
- `GET http://localhost:8080/api/students`
- `GET http://localhost:8080/api/courses`
- `GET http://localhost:8080/api/marks/student/1`
