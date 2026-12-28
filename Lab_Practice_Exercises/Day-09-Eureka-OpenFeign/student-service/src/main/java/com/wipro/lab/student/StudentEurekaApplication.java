package com.wipro.lab.student;

import com.wipro.lab.student.client.CourseFeignClient;
import com.wipro.lab.student.client.MarksFeignClient;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import java.util.*;

@SpringBootApplication
@EnableFeignClients
@RestController
@RequestMapping("/api/students")
public class StudentEurekaApplication {

    private final CourseFeignClient courseClient;
    private final MarksFeignClient marksClient;

    public StudentEurekaApplication(CourseFeignClient courseClient, MarksFeignClient marksClient) {
        this.courseClient = courseClient;
        this.marksClient = marksClient;
    }

    public static void main(String[] args) {
        SpringApplication.run(StudentEurekaApplication.class, args);
    }

    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }

    @GetMapping
    public List<Map<String, Object>> getAllStudents() {
        return List.of(Map.of("studentID", 1L, "studentName", "Aarav Sharma", "department", "CSE"));
    }

    @GetMapping("/{id}/full-profile")
    public Map<String, Object> getFullProfile(@PathVariable Long id) {
        return Map.of(
                "studentID", id,
                "studentName", "Aarav Sharma",
                "courses", courseClient.getAllCourses(),
                "marks", marksClient.getMarksByStudent(id)
        );
    }
}
