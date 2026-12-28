package com.wipro.lab.monolith.student;

import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/students")
public class StudentModuleController {
    private final List<Map<String, Object>> students = new ArrayList<>(List.of(
            Map.of("id", 1L, "name", "Aarav Sharma", "departmentId", 1L, "email", "aarav@wipro.edu"),
            Map.of("id", 2L, "name", "Priya Nair", "departmentId", 2L, "email", "priya@wipro.edu")
    ));

    @GetMapping
    public List<Map<String, Object>> getAll() { return students; }

    @PostMapping
    public Map<String, Object> add(@RequestBody Map<String, Object> student) {
        students.add(student);
        return student;
    }
}
