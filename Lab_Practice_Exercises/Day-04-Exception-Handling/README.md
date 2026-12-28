# Day-04: Exception Handling and REST API Validation

Implements custom exceptions, global `@ControllerAdvice` exception handling, and Jakarta `@Valid` validation.

## Requirements Covered
- Custom Exceptions:
  - `StudentNotFoundException` (404)
  - `DuplicateStudentException` (409)
  - `InvalidMarksException` (400)
- `GlobalExceptionHandler` using `@ControllerAdvice` & `@ExceptionHandler`
- Validation annotations: `@NotBlank` (name/department), `@Email` (email), `@Min(0)`/`@Max(100)` (marks)
- `MockMvc` tests covering every exception and validation scenario

## Run & Test
```powershell
mvn spring-boot:run
mvn test
```
