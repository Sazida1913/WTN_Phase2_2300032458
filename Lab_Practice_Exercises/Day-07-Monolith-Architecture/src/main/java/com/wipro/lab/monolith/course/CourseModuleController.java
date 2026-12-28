package com.wipro.lab.monolith.course;

import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/courses")
public class CourseModuleController {
    private final List<Map<String, Object>> courses = new ArrayList<>(List.of(
            Map.of("id", 101L, "code", "CS101", "name", "Spring Boot & REST", "department", "CSE"),
            Map.of("id", 102L, "code", "CS102", "name", "Microservices Architecture", "department", "CSE"),
            Map.of("id", 201L, "code", "EC201", "name", "Embedded Systems", "department", "ECE")
    ));

    @GetMapping
    public List<Map<String, Object>> getAll() { return courses; }

    @PostMapping
    public Map<String, Object> add(@RequestBody Map<String, Object> course) {
        courses.add(course);
        return course;
    }
}
