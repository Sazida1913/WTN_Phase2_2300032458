# Day-01: Spring REST API Fundamentals

Student Management CRUD REST API built with Spring Boot 4.1.4 and Java 21.

## Requirements Covered
- `Student` class with `studentID`, `studentName`, `department`, `email`, `marks`
- `StudentController` exposing:
  - `GET /students`
  - `GET /students/{id}`
  - `POST /students`
  - `PUT /students/{id}`
  - `DELETE /students/{id}`
- Postman collection in `postman/Student-REST-API.postman_collection.json`
- Automated `MockMvc` test in `StudentControllerTest.java`

## Run & Test
```powershell
mvn spring-boot:run
mvn test
```

## Sample Endpoints
- `GET http://localhost:8080/students`
- `GET http://localhost:8080/students/1`
- `POST http://localhost:8080/students`
- `PUT http://localhost:8080/students/4`
- `DELETE http://localhost:8080/students/4`

## Testing Evidence
See `screenshots/test-output.txt` (generated after running `mvn test`).
