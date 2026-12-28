# Day-23: ReactJS Evaluation and Backend Integration Mini Project

Full CRUD Student Management frontend integrated with Spring Boot REST API (`http://localhost:8080/students`) using `fetch()`.

## Features
- Student Registration (`POST /students`)
- Student List (`GET /students`)
- Student Update (`PUT /students/{id}`)
- Student Delete (`DELETE /students/{id}`)
- Live Student Search
- Loading indicator & error message handling

## Run
1. Start the backend (`Day-01-Spring-REST` or `Day-02-Spring-Data-JPA`): `mvn spring-boot:run`
2. Run this React app:
   ```powershell
   npm install
   npm run dev
   ```
