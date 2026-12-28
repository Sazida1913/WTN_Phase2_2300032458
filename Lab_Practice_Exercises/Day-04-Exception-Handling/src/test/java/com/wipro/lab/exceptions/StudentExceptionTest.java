package com.wipro.lab.exceptions;

import com.wipro.lab.exceptions.controller.StudentController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StudentController.class)
class StudentExceptionTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void testNotFoundException() throws Exception {
        mockMvc.perform(get("/students/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void testDuplicateException() throws Exception {
        String dup = """
                {"studentName":"Aarav Copy","department":"CSE","email":"aarav@wipro.edu","marks":80}
                """;
        mockMvc.perform(post("/students").contentType(MediaType.APPLICATION_JSON).content(dup))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflict"));
    }

    @Test
    void testValidationErrors() throws Exception {
        String invalid = """
                {"studentName":"","department":"CSE","email":"not-an-email","marks":150}
                """;
        mockMvc.perform(post("/students").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.validationErrors.studentName").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.marks").exists());
    }

    @Test
    void testInvalidMarksException() throws Exception {
        mockMvc.perform(patch("/students/1/marks").param("marks", "125"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid Marks"));
    }
}
