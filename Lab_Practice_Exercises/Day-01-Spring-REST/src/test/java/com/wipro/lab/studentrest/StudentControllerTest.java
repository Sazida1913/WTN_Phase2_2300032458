package com.wipro.lab.studentrest;

import com.wipro.lab.studentrest.controller.StudentController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StudentController.class)
class StudentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void testCrudLifecycle() throws Exception {
        // GET all
        mockMvc.perform(get("/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentName").value("Aarav Sharma"));

        // GET by ID
        mockMvc.perform(get("/students/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.department").value("CSE"));

        // POST create
        String newStudent = """
                {"studentName":"Meera Iyer","department":"EEE","email":"meera@wipro.edu","marks":93.0}
                """;
        mockMvc.perform(post("/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newStudent))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentName").value("Meera Iyer"));

        // PUT update
        String updateStudent = """
                {"studentName":"Meera Iyer","department":"CSE","email":"meera.iyer@wipro.edu","marks":95.5}
                """;
        mockMvc.perform(put("/students/4")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateStudent))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.marks").value(95.5));

        // DELETE
        mockMvc.perform(delete("/students/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Student deleted successfully"));

        // GET missing
        mockMvc.perform(get("/students/999"))
                .andExpect(status().isNotFound());
    }
}
