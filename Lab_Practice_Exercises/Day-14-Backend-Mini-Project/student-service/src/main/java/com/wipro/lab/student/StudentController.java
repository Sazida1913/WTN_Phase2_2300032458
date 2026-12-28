package com.wipro.lab.student;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/api/students")
@CrossOrigin(origins = "*")
public class StudentController {
    private final Map<Long, Map<String, Object>> store = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong(1);

    public StudentController() {
        create(Map.of("studentName", "Aarav Sharma", "department", "CSE", "email", "aarav@wipro.edu", "marks", 88.5));
        create(Map.of("studentName", "Priya Nair", "department", "ECE", "email", "priya@wipro.edu", "marks", 91.0));
    }

    @GetMapping
    public List<Map<String, Object>> getAll() { return new ArrayList<>(store.values()); }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getById(@PathVariable Long id) {
        Map<String, Object> s = store.get(id);
        return s != null ? ResponseEntity.ok(s) : ResponseEntity.notFound().build();
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        long id = seq.getAndIncrement();
        Map<String, Object> student = new LinkedHashMap<>(body);
        student.put("studentID", id);
        store.put(id, student);
        return ResponseEntity.status(HttpStatus.CREATED).body(student);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        if (!store.containsKey(id)) return ResponseEntity.notFound().build();
        Map<String, Object> updated = new LinkedHashMap<>(body);
        updated.put("studentID", id);
        store.put(id, updated);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        return store.remove(id) != null ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
