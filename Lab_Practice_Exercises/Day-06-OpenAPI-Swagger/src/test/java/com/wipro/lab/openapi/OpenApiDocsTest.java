package com.wipro.lab.openapi;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiDocsTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void testOpenApiJsonGenerated() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Student Management REST API"))
                .andExpect(jsonPath("$.paths['/students'].get").exists())
                .andExpect(jsonPath("$.paths['/students'].post").exists())
                .andExpect(jsonPath("$.paths['/students/{id}'].put").exists())
                .andExpect(jsonPath("$.paths['/students/{id}'].delete").exists());
    }
}
