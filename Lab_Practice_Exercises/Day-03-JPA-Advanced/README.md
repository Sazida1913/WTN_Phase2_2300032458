# Day-03: Spring Data JPA Advanced Operations

Implements pagination, sorting, entity relationships, and custom JPQL queries.

## Requirements Covered
- **Pagination & Sorting:** `/students/page`, `/students/sort/name`, `/students/sort/marks`, `/students/department/{dept}`
- **Entity Relationships:**
  - `Student` ↔ `Address` (`@OneToOne`)
  - `Department` ↔ `Student` (`@OneToMany` / `@ManyToOne`)
  - `Student` ↔ `Course` (`@ManyToMany` with `student_courses` join table)
- **Custom JPQL Queries:** top scorers, keyword search, department averages, department sorted by marks
- SQL schema script: `sql/jpa_advanced_schema.sql`

## Run & Test
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
mvn spring-boot:run
mvn test
```
