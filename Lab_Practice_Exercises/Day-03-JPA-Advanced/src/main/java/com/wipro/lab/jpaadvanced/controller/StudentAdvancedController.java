package com.wipro.lab.jpaadvanced.controller;

import com.wipro.lab.jpaadvanced.entity.Student;
import com.wipro.lab.jpaadvanced.repository.StudentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/students")
@CrossOrigin(origins = "*")
public class StudentAdvancedController {

    private final StudentRepository repository;

    public StudentAdvancedController(StudentRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    public Student create(@RequestBody Student student) {
        return repository.save(student);
    }

    @GetMapping("/page")
    public Page<Student> getPaginated(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "studentName") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        return repository.findAll(PageRequest.of(page, size, sort));
    }

    @GetMapping("/sort/name")
    public List<Student> sortByName(@RequestParam(defaultValue = "asc") String direction) {
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by("studentName").descending()
                : Sort.by("studentName").ascending();
        return repository.findAll(sort);
    }

    @GetMapping("/sort/marks")
    public List<Student> sortByMarks(@RequestParam(defaultValue = "desc") String direction) {
        Sort sort = direction.equalsIgnoreCase("asc")
                ? Sort.by("marks").ascending()
                : Sort.by("marks").descending();
        return repository.findAll(sort);
    }

    @GetMapping("/department/{dept}")
    public Page<Student> byDepartment(
            @PathVariable String dept,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size) {
        return repository.findByDepartmentDepartmentName(dept, PageRequest.of(page, size, Sort.by("studentName")));
    }

    @GetMapping("/jpql/top-scorers")
    public List<Student> topScorers(@RequestParam(defaultValue = "80") Double minMarks) {
        return repository.findTopScorers(minMarks);
    }

    @GetMapping("/jpql/search")
    public List<Student> search(@RequestParam String keyword) {
        return repository.searchByNameKeyword(keyword);
    }

    @GetMapping("/jpql/department-avg")
    public List<Map<String, Object>> avgByDepartment() {
        return repository.getAverageMarksByDepartment().stream()
                .map(row -> Map.of("department", row[0], "averageMarks", row[1]))
                .toList();
    }
}
