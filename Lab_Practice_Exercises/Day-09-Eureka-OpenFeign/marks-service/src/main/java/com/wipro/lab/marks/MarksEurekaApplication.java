package com.wipro.lab.marks;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@SpringBootApplication
@RestController
@RequestMapping("/api/marks")
public class MarksEurekaApplication {
    public static void main(String[] args) { SpringApplication.run(MarksEurekaApplication.class, args); }

    @GetMapping("/student/{studentId}")
    public List<Map<String, Object>> getByStudent(@PathVariable Long studentId) {
        return List.of(Map.of("marksID", 1L, "studentID", studentId, "courseID", 101L, "score", 91.5, "grade", "A+"));
    }
}
