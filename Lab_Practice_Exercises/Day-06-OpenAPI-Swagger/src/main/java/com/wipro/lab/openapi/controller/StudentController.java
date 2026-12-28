package com.wipro.lab.openapi.controller;

import com.wipro.lab.openapi.model.Student;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/students")
@Tag(name = "Student Management", description = "CRUD operations for managing students")
public class StudentController {

    private final Map<Long, Student> store = new ConcurrentHashMap<>();
    private final AtomicLong idGen = new AtomicLong(1);

    public StudentController() {
        long id = idGen.getAndIncrement();
        store.put(id, new Student(id, "Aarav Sharma", "CSE", "aarav.sharma@wipro.edu", 88.5));
    }

    @GetMapping
    @Operation(summary = "Get all students", description = "Returns the complete list of registered students.")
    @ApiResponse(responseCode = "200", description = "Students retrieved successfully")
    public List<Student> getAll() {
        return new ArrayList<>(store.values());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get student by ID", description = "Returns a single student matching the provided ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Student found",
                    content = @Content(schema = @Schema(implementation = Student.class))),
            @ApiResponse(responseCode = "404", description = "Student not found")
    })
    public ResponseEntity<Student> getById(
            @Parameter(description = "Student ID", example = "1") @PathVariable Long id) {
        Student s = store.get(id);
        return s != null ? ResponseEntity.ok(s) : ResponseEntity.notFound().build();
    }

    @PostMapping
    @Operation(summary = "Create a new student", description = "Adds a new student record to the system.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Student created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request payload")
    })
    public ResponseEntity<Student> create(@RequestBody Student student) {
        long id = idGen.getAndIncrement();
        student.setStudentID(id);
        store.put(id, student);
        return ResponseEntity.status(HttpStatus.CREATED).body(student);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing student", description = "Updates student details for the specified ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Student updated successfully"),
            @ApiResponse(responseCode = "404", description = "Student not found")
    })
    public ResponseEntity<Student> update(
            @Parameter(description = "Student ID", example = "1") @PathVariable Long id,
            @RequestBody Student updated) {
        if (!store.containsKey(id)) return ResponseEntity.notFound().build();
        updated.setStudentID(id);
        store.put(id, updated);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a student", description = "Deletes the student with the specified ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Student deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Student not found")
    })
    public ResponseEntity<Void> delete(
            @Parameter(description = "Student ID", example = "1") @PathVariable Long id) {
        return store.remove(id) != null ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
