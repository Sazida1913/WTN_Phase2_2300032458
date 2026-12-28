package com.wipro.lab.testing;

import com.wipro.lab.testing.controller.StudentController;
import com.wipro.lab.testing.entity.Student;
import com.wipro.lab.testing.service.StudentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StudentController.class)
class StudentControllerMockMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudentService studentService;

    @Test
    void testGetAllStudents() throws Exception {
        when(studentService.getAllStudents())
                .thenReturn(List.of(new Student(1L, "Aarav Sharma", "CSE", "aarav@wipro.edu", 89.0)));

        mockMvc.perform(get("/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentName").value("Aarav Sharma"));
    }

    @Test
    void testCreateStudent() throws Exception {
        when(studentService.createStudent(any(Student.class)))
                .thenReturn(new Student(2L, "Priya Nair", "ECE", "priya@wipro.edu", 92.0));

        String body = """
                {"studentName":"Priya Nair","department":"ECE","email":"priya@wipro.edu","marks":92.0}
                """;
        mockMvc.perform(post("/students").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentID").value(2));
    }

    @Test
    void testGetStudentNotFound() throws Exception {
        when(studentService.getStudentById(99L)).thenThrow(new RuntimeException("Student not found"));
        mockMvc.perform(get("/students/99")).andExpect(status().isNotFound());
    }

    @Test
    void testDeleteStudent() throws Exception {
        doNothing().when(studentService).deleteStudent(1L);
        mockMvc.perform(delete("/students/1")).andExpect(status().isNoContent());
        verify(studentService).deleteStudent(1L);
    }
}
