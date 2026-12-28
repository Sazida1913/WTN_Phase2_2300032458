package com.wipro.lab.studentrest.controller;

import com.wipro.lab.studentrest.model.Student;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/students")
@CrossOrigin(origins = "*")
public class StudentController {

    private final Map<Long, Student> store = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    public StudentController() {
        saveSeed("Aarav Sharma", "CSE", "aarav.sharma@wipro.edu", 88.5);
        saveSeed("Priya Nair", "ECE", "priya.nair@wipro.edu", 91.0);
        saveSeed("Rohan Verma", "IT", "rohan.verma@wipro.edu", 76.5);
    }

    private void saveSeed(String name, String dept, String email, double marks) {
        long id = idGenerator.getAndIncrement();
        store.put(id, new Student(id, name, dept, email, marks));
    }

    @GetMapping
    public ResponseEntity<List<Student>> getAllStudents() {
        return ResponseEntity.ok(new ArrayList<>(store.values()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Student> getStudentById(@PathVariable Long id) {
        Student student = store.get(id);
        if (student == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        return ResponseEntity.ok(student);
    }

    @PostMapping
    public ResponseEntity<Student> createStudent(@RequestBody Student student) {
        long id = student.getStudentID() != null ? student.getStudentID() : idGenerator.getAndIncrement();
        student.setStudentID(id);
        store.put(id, student);
        return ResponseEntity.status(HttpStatus.CREATED).body(student);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Student> updateStudent(@PathVariable Long id, @RequestBody Student updated) {
        if (!store.containsKey(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        updated.setStudentID(id);
        store.put(id, updated);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteStudent(@PathVariable Long id) {
        Student removed = store.remove(id);
        if (removed == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Student not found with ID: " + id));
        }
        return ResponseEntity.ok(Map.of("message", "Student deleted successfully", "studentID", String.valueOf(id)));
    }
}
