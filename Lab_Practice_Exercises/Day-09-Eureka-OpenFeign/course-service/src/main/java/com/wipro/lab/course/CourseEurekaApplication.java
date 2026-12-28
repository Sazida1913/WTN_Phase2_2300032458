package com.wipro.lab.course;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@SpringBootApplication
@RestController
@RequestMapping("/api/courses")
public class CourseEurekaApplication {
    public static void main(String[] args) { SpringApplication.run(CourseEurekaApplication.class, args); }

    @GetMapping
    public List<Map<String, Object>> getAll() {
        return List.of(
                Map.of("courseID", 101L, "courseCode", "CS101", "courseName", "Spring Boot & Cloud"),
                Map.of("courseID", 102L, "courseCode", "CS102", "courseName", "React & Angular")
        );
    }

    @GetMapping("/{id}")
    public Map<String, Object> getById(@PathVariable Long id) {
        return Map.of("courseID", id, "courseCode", "CS" + id, "courseName", "Spring Boot & Cloud");
    }
}
