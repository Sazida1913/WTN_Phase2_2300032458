# Wipro TalentNext – Lab Practice Exercises Submission Checklist

> **Scope:** All **33** assigned Day-wise Lab Practice Exercises inside `Lab_Practice_Exercises/`.  
> **Repository:** `https://github.com/Sazida1913/WTN_Phase2_2300032458` (branch `main`).  
> **Safety Check:** `Capstone_Project` (StayPulse), root scripts, and Git remote were NOT modified or pushed.

## Overall Progress Summary

| Track | Days | Implemented | Verification Status |
|---|---|---|---|
| Backend Core (Spring Boot, JPA, Validation, Testing, OpenAPI) | Day-01 to Day-07 | 7 / 7 | **7 / 7 `mvn test` BUILD SUCCESS** (17 / 17 tests PASS; saved logs in `screenshots/`) |
| Backend Microservices & Mini Project | Day-08 to Day-14 | 7 / 7 | **16 / 16 modules compile PASS** + **Day-14 unit tests PASS** (`student-service` 2/2, `marks-service` 1/1) |
| React JS & Node.js | Day-15 to Day-23 | 9 / 9 | **9 / 9 `vite build` PASS** (BOM stripped from 45 files); Day-22 Node.js core concepts & HTTP servers (`3001`/`3002`) verified |
| TypeScript | Day-24 | 1 / 1 | **`tsc --noEmit` PASS** + Node 22 execution verified (`screenshots/typescript-output.txt`) |
| Angular 19 | Day-25 to Day-33 | 9 / 9 | **9 / 9 `ng build` PASS** (BOM stripped from 63 files; Day-29 lifecycle CD guard fixed) |

---

## Backend Hands-On Lab Exercises (Pages 1–6)

- [x] **Day-01-Spring-REST** — CRUD REST API + Postman + `MockMvc` test (**1/1 PASS**, existing log)
- [x] **Day-02-Spring-Data-JPA** — MySQL `studentdb`, `StudentRepository` + custom finders + SQL script + Mockito test (**1/1 PASS**, existing log)
- [x] **Day-03-JPA-Advanced** — Pagination, sorting, 1:1 / 1:N / N:M entities, custom JPQL + SQL schema + test (**1/1 PASS**, existing log)
- [x] **Day-04-Exception-Handling** — 3 custom exceptions, `@ControllerAdvice`, `@Valid` + `MockMvc` tests (**4/4 PASS**, existing log)
- [x] **Day-05-Spring-Testing** — JUnit 5 + Mockito service tests + `MockMvc` integration tests (**8/8 PASS**, existing log)
- [x] **Day-06-OpenAPI-Swagger** — Springdoc OpenAPI 3.1.1 + Swagger UI + `/v3/api-docs` test (**1/1 PASS**, existing log)
- [x] **Day-07-Monolith-Architecture** — 4 modules (Student, Course, Marks, Dept), Mermaid architecture diagram, comparison table (**1/1 PASS**, existing log)
- [x] **Day-08-Microservices-Split** — `student-service` (`8081`), `course-service` (`8082`), `marks-service` (`8083`) + Postman (**3/3 compile PASS**, existing logs)
- [x] **Day-09-Eureka-OpenFeign** — `eureka-server` (`8761`), `student-service` (OpenFeign + LoadBalancer), `course-service`, `marks-service` (**4/4 compile PASS**, existing logs)
- [x] **Day-10-API-Gateway** — Spring Cloud Gateway (`8080`) with `lb://` discovery routes + comparison table (**compile PASS**, existing log)
- [x] **Day-11-Resilience4J** — Circuit Breaker (`CLOSED`/`OPEN`/`HALF_OPEN`), fallback, actuator health endpoint (**compile PASS**, existing log)
- [x] **Day-12-Kafka-Event-Driven** — `docker-compose.yml`, `create-topic.ps1`, Producer (`8081`) & Consumer (`8083`) (**2/2 compile PASS**, existing logs)
- [x] **Day-13-GenAI-Backend-Evaluation** — REST test cases, exception debugging guide, verified SQL queries, service code review
- [x] **Day-14-Backend-Mini-Project** — All 5 microservices integrated: `student-service` (CRUD + Kafka Producer + Resilience4J Circuit Breaker & fallback; **2/2 unit tests PASS**), `course-service` (Eureka + Springdoc OpenAPI; **compile PASS**), `marks-service` (Eureka + Springdoc OpenAPI + Kafka Consumer `MarksEventConsumer`; **1/1 unit test PASS**), `eureka-server`, `api-gateway`, SQL init script, Docker Compose, Postman collection, Mermaid architecture doc

## React JS & Node.js Hands-On Lab Exercises (Pages 7–11)

- [x] **Day-15-React-Setup** — Vite React setup, structure docs, `Welcome` component (**`vite build` PASS**)
- [x] **Day-16-React-Components** — `Header`, `Footer`, `StudentList`, `StudentDetails`, reusable `StudentCard`, 5 records (**`vite build` PASS**)
- [x] **Day-17-React-Props-State** — Props `StudentCard`, counter, marks calculator, student search (**`vite build` PASS**)
- [x] **Day-18-React-Events-Refs-Lifecycle** — Events, `useRef` DOM access, Class lifecycle & `useEffect` (**`vite build` PASS**)
- [x] **Day-19-React-Forms** — Controlled & uncontrolled Student Registration Form with validations (**`vite build` PASS**)
- [x] **Day-20-React-HOC-RenderProps** — `withLogger` HOC, Render Props `DataProvider`, pattern comparison (**`vite build` PASS**)
- [x] **Day-21-React-Context-Router** — React Router, `AuthContext`, protected Student Dashboard (**`vite build` PASS**)
- [x] **Day-22-React-Routing-NodeJS** — Nested/dynamic routes (**`vite build` PASS**) + Node.js HTTP servers (`3001`/`3002`) & Buffers/Streams/`fs` demo (**verified**)
- [x] **Day-23-React-Backend-Integration** — Full CRUD React Student Management mini-project (`fetch` + loading/error handling) (**`vite build` PASS**)

## TypeScript & Angular Hands-On Lab Exercises (Pages 11–15)

- [x] **Day-24-TypeScript** — Variables, types, arrays, functions, loops, conditions, `Student` class, inheritance, interfaces (**`tsc --noEmit` PASS** + Node 22 run verified)
- [x] **Day-25-Angular-CLI** — Angular 19 structure + `Header`, `Footer`, `Home`, `Student` components (**`ng build` PASS**)
- [x] **Day-26-Angular-Data-Binding** — Interpolation, property, event, `ngModel` two-way binding + profile page (**`ng build` PASS**)
- [x] **Day-27-Angular-Directives-Pipes** — `@if/@for/@switch`, `*ngIf/*ngFor/*ngSwitch`, `ngClass`/`ngStyle`, 5 built-in pipes, department filter (**`ng build` PASS**)
- [x] **Day-28-Angular-Component-Communication** — `ParentComponent`, `ChildComponent`, `@Input`, `@Output`/`EventEmitter`, `StudentCard` (**`ng build` PASS**)
- [x] **Day-29-Angular-Lifecycle** — All 8 lifecycle hooks with `console.log()` & live UI log (fixed `NG0100` CD re-entry guard; **`ng build` PASS**)
- [x] **Day-30-Angular-Services-DI** — `StudentService` CRUD + DI into `AppComponent` (**`ng build` PASS**)
- [x] **Day-31-Angular-Routing-REST** — `/home`, `/students`, `/students/:id`, `/add-student` + `HttpClient` integration (**`ng build` PASS**)
- [x] **Day-32-Angular-Forms** — Template-Driven & Reactive forms with required/minLength/email/pattern/min/max validations (**`ng build` PASS**)
- [x] **Day-33-Angular-Material-MiniProject** — `MatToolbar`, `MatSidenav`, `MatTable`, `MatPaginator`, `MatSort`, `MatFormField`, `MatInput`, `MatButton`, `MatDialog` + CRUD REST integration (**`ng build` PASS**)

---

## Fixes Applied During Final Verification
1. **Day-14 Backend Mini Project:** Completed the missing integrations documented in `Day-14/README.md`:
   - Added `StudentIntegrationController` (Kafka producer for `student-events` + Resilience4J `@CircuitBreaker` & fallback for `course-service`) and `StudentIntegrationControllerTest` (2/2 tests PASS).
   - Added Eureka client & Springdoc OpenAPI dependencies/properties to `course-service` (`compile` PASS).
   - Added Eureka client, Springdoc OpenAPI, and Kafka consumer dependencies/properties to `marks-service`, plus `MarksEventConsumer` & `MarksEventConsumerTest` (1/1 test PASS).
2. **React (Days 15–23) & Angular (Days 25–33):** Stripped UTF-8 BOMs from 108 config/source files that caused Vite 6's JSON/PostCSS loader to fail (`SyntaxError: Unexpected token ''`).
3. **Day-29 Angular Lifecycle:** Deferred and deduplicated UI log emissions per input cycle in `LifecycleStudentComponent` to avoid `ExpressionChangedAfterItHasBeenCheckedError` (`NG0100`) and change-detection loops while keeping `console.log()` for all 8 hooks.

## Optional Runtime Notes Before Pushing
- Set `$env:DB_USERNAME` / `$env:DB_PASSWORD` for MySQL runtime (`Day-02`, `Day-03`, `Day-08`, `Day-14`) and `docker compose up -d` for Kafka (`Day-12`, `Day-14`).
- Run `npm install && npm run dev` (React) or `npm install && npm start` (Angular) inside any frontend folder to preview interactively or capture PNG screenshots.
- All build checks were executed using temporary scratch `node_modules` so OneDrive/repo folders remain clean.
- Review `git status`, commit, and push to `origin main` only when approved.
