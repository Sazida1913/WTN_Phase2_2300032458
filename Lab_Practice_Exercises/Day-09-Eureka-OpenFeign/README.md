# Day-09: Netflix OSS and Spring Cloud (Eureka, LoadBalancer & OpenFeign)

- `eureka-server` (`8761`) — Service Discovery Server
- `student-service` (`8081`) — Registered with Eureka, calls `course-service` & `marks-service` via `@FeignClient` + `@LoadBalanced RestClient.Builder`
- `course-service` (`8082`) — Registered with Eureka
- `marks-service` (`8083`) — Registered with Eureka

## Run Order
1. `cd eureka-server && mvn spring-boot:run` → open `http://localhost:8761`
2. Start `course-service`, `marks-service`, and `student-service`
3. Verify all 3 services appear under **Instances currently registered with Eureka**
4. Call `GET http://localhost:8081/api/students/1/full-profile` to test OpenFeign + LoadBalancer communication.
