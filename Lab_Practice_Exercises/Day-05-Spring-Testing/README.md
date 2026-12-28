# Day-05: Spring Testing and Mocking

Unit and integration tests for the Student Management application using JUnit 5, Mockito, and `MockMvc`.

## Requirements Covered
- `StudentServiceTest`: JUnit 5 + Mockito (`@Mock`, `@InjectMocks`, `when()`, `thenReturn()`, `verify()`) covering:
  1. Student creation
  2. Student retrieval
  3. Student not found
  4. Student deletion
- `StudentControllerMockMvcTest`: REST integration tests using `MockMvc`

## Run Tests
```powershell
mvn test
```
