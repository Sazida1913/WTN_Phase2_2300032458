# Day-13: GenAI and Backend Evaluation

## Ex 1: Sample REST API Test Cases (Generated & Verified)

| ID | Endpoint | Method | Payload / Params | Expected Status | Expected Result |
|---|---|---|---|---|---|
| TC01 | `/students` | GET | None | 200 OK | JSON array of students |
| TC02 | `/students/1` | GET | `id=1` | 200 OK | Student object with `studentID=1` |
| TC03 | `/students/999` | GET | `id=999` | 404 Not Found | `ErrorResponse` with `status=404` |
| TC04 | `/students` | POST | Valid student JSON | 201 Created | Created student with generated ID |
| TC05 | `/students` | POST | Duplicate email | 409 Conflict | `DuplicateStudentException` message |
| TC06 | `/students` | POST | Empty name / invalid email / marks > 100 | 400 Bad Request | Field-level `validationErrors` map |
| TC07 | `/students/1` | PUT | Updated JSON body | 200 OK | Updated student record |
| TC08 | `/students/1` | DELETE | `id=1` | 200/204 | Student deleted cleanly |

## Ex 2: Spring Boot Exception Explanation & Debugging Steps

**Common Exception:** `org.springframework.dao.DataIntegrityViolationException: Duplicate entry 'aarav@wipro.edu' for key 'students.UK_email'`

- **Root Cause:** Attempting to insert/update a student with an `email` violating the `UNIQUE` column constraint.
- **Debugging Steps:**
  1. Check the root cause stack trace (`SQLIntegrityConstraintViolationException`).
  2. Inspect the failing SQL statement printed via `spring.jpa.show-sql=true`.
  3. Query existing rows (`SELECT * FROM students WHERE email = 'aarav@wipro.edu';`).
  4. Add an explicit uniqueness check in `StudentService` before saving and throw `DuplicateStudentException`.
  5. Map `DuplicateStudentException` to HTTP `409 Conflict` inside `@ControllerAdvice`.

## Ex 3: Sample SQL Queries

See [sql/genai_verified_queries.sql](./sql/genai_verified_queries.sql).

## Ex 4: Service Class Code Review & Improvements

### Before (Issues Found)
- Returned `null` when student ID was missing (risk of `NullPointerException`).
- Used field injection (`@Autowired StudentRepository repo;`) instead of constructor injection.
- Missing duplicate-email guard and transaction boundary (`@Transactional`).

### After (Improvements Applied across Days 02–14)
- Constructor injection for easier Mockito unit testing and immutability.
- Throws explicit `StudentNotFoundException` / `DuplicateStudentException` / `InvalidMarksException`.
- `@Valid` request validation at controller boundary.
- Paginated queries (`Pageable`) instead of unbounded `findAll()` on large datasets.

## Ex 5: Backend Mini Project Reference
Complete integrated mini project is implemented in [../Day-14-Backend-Mini-Project](../Day-14-Backend-Mini-Project).
