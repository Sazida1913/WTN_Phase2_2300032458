# Day-02: Spring Data JPA and Database Connectivity

Connects Spring Boot Student Management API to MySQL (`studentdb`) using Spring Data JPA.

## Requirements Covered
- `studentdb` database configured in `application.properties` (uses `${DB_USERNAME:root}` and `${DB_PASSWORD:}`)
- `Student` JPA `@Entity`
- `StudentRepository extends JpaRepository<Student, Long>`
- Standard CRUD: `save()`, `findAll()`, `findById()`, `deleteById()`
- Custom finder methods:
  - `findByDepartment(String department)`
  - `findByStudentName(String studentName)`
  - `findByMarksGreaterThan(Double marks)`
- SQL verification script: `sql/studentdb_verify.sql`

## Run
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
mvn spring-boot:run
```

## Test
```powershell
mvn test
```

## API Endpoints
- `POST /students`
- `GET /students`
- `GET /students/{id}`
- `PUT /students/{id}`
- `DELETE /students/{id}`
- `GET /students/department/{department}`
- `GET /students/name/{name}`
- `GET /students/marks-greater-than/{marks}`
