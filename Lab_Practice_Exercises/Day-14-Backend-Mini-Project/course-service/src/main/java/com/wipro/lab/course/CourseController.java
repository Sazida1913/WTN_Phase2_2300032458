package com.wipro.lab.course;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/api/courses")
@CrossOrigin(origins = "*")
public class CourseController {
    private final Map<Long, Map<String, Object>> store = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong(101);

    public CourseController() {
        create(Map.of("courseCode", "CS101", "courseName", "Spring Boot & REST", "credits", 4));
        create(Map.of("courseCode", "CS102", "courseName", "Microservices & Cloud", "credits", 4));
        create(Map.of("courseCode", "CS103", "courseName", "React & Angular", "credits", 3));
    }

    @GetMapping
    public List<Map<String, Object>> getAll() { return new ArrayList<>(store.values()); }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getById(@PathVariable Long id) {
        Map<String, Object> c = store.get(id);
        return c != null ? ResponseEntity.ok(c) : ResponseEntity.notFound().build();
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        long id = seq.getAndIncrement();
        Map<String, Object> course = new LinkedHashMap<>(body);
        course.put("courseID", id);
        store.put(id, course);
        return ResponseEntity.status(HttpStatus.CREATED).body(course);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        return store.remove(id) != null ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
