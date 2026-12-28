package com.wipro.lab.exceptions.controller;

import com.wipro.lab.exceptions.exception.DuplicateStudentException;
import com.wipro.lab.exceptions.exception.InvalidMarksException;
import com.wipro.lab.exceptions.exception.StudentNotFoundException;
import com.wipro.lab.exceptions.model.Student;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/students")
public class StudentController {

    private final Map<Long, Student> store = new ConcurrentHashMap<>();
    private final AtomicLong idGen = new AtomicLong(1);

    public StudentController() {
        long id = idGen.getAndIncrement();
        store.put(id, new Student(id, "Aarav Sharma", "CSE", "aarav@wipro.edu", 88.5));
    }

    @GetMapping
    public List<Student> getAll() {
        return new ArrayList<>(store.values());
    }

    @GetMapping("/{id}")
    public Student getById(@PathVariable Long id) {
        Student s = store.get(id);
        if (s == null) {
            throw new StudentNotFoundException("Student not found with ID: " + id);
        }
        return s;
    }

    @PostMapping
    public ResponseEntity<Student> create(@Valid @RequestBody Student student) {
        boolean duplicate = store.values().stream()
                .anyMatch(existing -> existing.getEmail().equalsIgnoreCase(student.getEmail()));
        if (duplicate) {
            throw new DuplicateStudentException("Student already exists with email: " + student.getEmail());
        }
        long id = idGen.getAndIncrement();
        student.setStudentID(id);
        store.put(id, student);
        return ResponseEntity.status(HttpStatus.CREATED).body(student);
    }

    @PatchMapping("/{id}/marks")
    public Student updateMarks(@PathVariable Long id, @RequestParam Double marks) {
        Student s = store.get(id);
        if (s == null) {
            throw new StudentNotFoundException("Student not found with ID: " + id);
        }
        if (marks < 0 || marks > 100) {
            throw new InvalidMarksException("Marks must be between 0 and 100. Received: " + marks);
        }
        s.setMarks(marks);
        return s;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (store.remove(id) == null) {
            throw new StudentNotFoundException("Student not found with ID: " + id);
        }
        return ResponseEntity.noContent().build();
    }
}
