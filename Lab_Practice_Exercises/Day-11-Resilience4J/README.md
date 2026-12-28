# Day-11: Circuit Breaker using Resilience4J

Protects `student-service` calls to `course-service` using Resilience4J Circuit Breaker with fallback and state monitoring.

## Configuration (`application.properties`)
- `slidingWindowSize=5`
- `minimumNumberOfCalls=3`
- `failureRateThreshold=50`
- `waitDurationInOpenState=10s`
- `permittedNumberOfCallsInHalfOpenState=2`

## Observe States (`CLOSED` → `OPEN` → `HALF_OPEN`)
1. **CLOSED:** `GET http://localhost:8081/api/students/circuit-state`
2. **Simulate failures (3+ calls):** `GET http://localhost:8081/api/students/1/courses?simulateFailure=true`
   - Returns fallback JSON with `"source": "FALLBACK"`
3. **OPEN:** Call `/api/students/circuit-state` → `"state": "OPEN"`
4. **HALF_OPEN:** Wait `10s`, then call `/api/students/1/courses` again.
5. **Actuator:** `GET http://localhost:8081/actuator/circuitbreakers`
