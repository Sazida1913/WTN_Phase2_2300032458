package com.wipro.lab.studentjpa.controller;

import com.wipro.lab.studentjpa.entity.Student;
import com.wipro.lab.studentjpa.service.StudentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/students")
@CrossOrigin(origins = "*")
public class StudentController {

    private final StudentService service;

    public StudentController(StudentService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Student> create(@RequestBody Student student) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.save(student));
    }

    @GetMapping
    public List<Student> getAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Student> getById(@PathVariable Long id) {
        return service.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Student> update(@PathVariable Long id, @RequestBody Student updated) {
        return service.findById(id)
                .map(existing -> {
                    existing.setStudentName(updated.getStudentName());
                    existing.setDepartment(updated.getDepartment());
                    existing.setEmail(updated.getEmail());
                    existing.setMarks(updated.getMarks());
                    return ResponseEntity.ok(service.save(existing));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (service.findById(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        service.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/department/{department}")
    public List<Student> byDepartment(@PathVariable String department) {
        return service.findByDepartment(department);
    }

    @GetMapping("/name/{name}")
    public List<Student> byName(@PathVariable String name) {
        return service.findByStudentName(name);
    }

    @GetMapping("/marks-greater-than/{marks}")
    public List<Student> byMarksGreaterThan(@PathVariable Double marks) {
        return service.findByMarksGreaterThan(marks);
    }
}
