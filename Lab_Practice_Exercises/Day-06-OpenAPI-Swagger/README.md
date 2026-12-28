# Day-06: API Documentation using OpenAPI (Swagger)

Integrates `springdoc-openapi-starter-webmvc-ui` into the Student Management API.

## Requirements Covered
- OpenAPI metadata (`OpenAPI` bean with title, version, description, contact)
- `@Tag`, `@Operation`, `@Parameter`, `@ApiResponses`, `@Schema` annotations on GET, POST, PUT, DELETE endpoints
- Swagger UI available at `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON spec at `http://localhost:8080/v3/api-docs`
- Automated test `OpenApiDocsTest` verifying `/v3/api-docs` documents all CRUD endpoints

## Run & Test
```powershell
mvn spring-boot:run
# Open http://localhost:8080/swagger-ui.html
mvn test
```
