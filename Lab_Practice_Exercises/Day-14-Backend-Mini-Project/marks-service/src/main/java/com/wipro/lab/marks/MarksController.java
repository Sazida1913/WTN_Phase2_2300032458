package com.wipro.lab.marks;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/api/marks")
@CrossOrigin(origins = "*")
public class MarksController {
    private final Map<Long, Map<String, Object>> store = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong(1);

    public MarksController() {
        create(Map.of("studentID", 1L, "courseID", 101L, "score", 88.5, "grade", "A"));
        create(Map.of("studentID", 2L, "courseID", 102L, "score", 92.0, "grade", "A+"));
    }

    @GetMapping
    public List<Map<String, Object>> getAll() { return new ArrayList<>(store.values()); }

    @GetMapping("/student/{studentId}")
    public List<Map<String, Object>> getByStudent(@PathVariable Long studentId) {
        return store.values().stream()
                .filter(m -> Objects.equals(String.valueOf(m.get("studentID")), String.valueOf(studentId)))
                .toList();
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        long id = seq.getAndIncrement();
        Map<String, Object> entry = new LinkedHashMap<>(body);
        entry.put("marksID", id);
        store.put(id, entry);
        return ResponseEntity.status(HttpStatus.CREATED).body(entry);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        return store.remove(id) != null ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
