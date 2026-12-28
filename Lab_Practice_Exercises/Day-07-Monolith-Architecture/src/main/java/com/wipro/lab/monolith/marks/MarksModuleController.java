package com.wipro.lab.monolith.marks;

import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/marks")
public class MarksModuleController {
    private final List<Map<String, Object>> marks = new ArrayList<>(List.of(
            Map.of("id", 1L, "studentId", 1L, "courseId", 101L, "score", 88.5),
            Map.of("id", 2L, "studentId", 2L, "courseId", 201L, "score", 92.0)
    ));

    @GetMapping
    public List<Map<String, Object>> getAll() { return marks; }

    @PostMapping
    public Map<String, Object> add(@RequestBody Map<String, Object> record) {
        marks.add(record);
        return record;
    }
}
