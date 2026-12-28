package com.wipro.lab.monolith.department;

import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/departments")
public class DepartmentModuleController {
    private final List<Map<String, Object>> departments = new ArrayList<>(List.of(
            Map.of("id", 1L, "name", "CSE", "hod", "Dr. Rao"),
            Map.of("id", 2L, "name", "ECE", "hod", "Dr. Menon"),
            Map.of("id", 3L, "name", "IT", "hod", "Dr. Kulkarni")
    ));

    @GetMapping
    public List<Map<String, Object>> getAll() { return departments; }

    @PostMapping
    public Map<String, Object> add(@RequestBody Map<String, Object> dept) {
        departments.add(dept);
        return dept;
    }
}
