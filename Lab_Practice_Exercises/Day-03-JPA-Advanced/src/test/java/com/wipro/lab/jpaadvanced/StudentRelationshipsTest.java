package com.wipro.lab.jpaadvanced;

import com.wipro.lab.jpaadvanced.entity.Address;
import com.wipro.lab.jpaadvanced.entity.Course;
import com.wipro.lab.jpaadvanced.entity.Department;
import com.wipro.lab.jpaadvanced.entity.Student;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StudentRelationshipsTest {
    @Test
    void testEntityRelationships() {
        Address addr = new Address("12 MG Road", "Bengaluru", "Karnataka", "560001");
        Department dept = new Department("CSE", "Dr. Rao");
        Course javaCourse = new Course("CS101", "Spring Boot", 4);
        Course reactCourse = new Course("CS102", "React JS", 3);

        Student student = new Student(1L, "Aarav Sharma", "aarav@wipro.edu", 90.0, addr, dept);
        student.getCourses().add(javaCourse);
        student.getCourses().add(reactCourse);
        dept.getStudents().add(student);

        assertEquals("Bengaluru", student.getAddress().getCity());
        assertEquals("CSE", student.getDepartment().getDepartmentName());
        assertEquals(2, student.getCourses().size());
        assertEquals(1, dept.getStudents().size());
    }
}
