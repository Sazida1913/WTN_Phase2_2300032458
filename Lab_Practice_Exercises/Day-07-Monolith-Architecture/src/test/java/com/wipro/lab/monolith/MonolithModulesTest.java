package com.wipro.lab.monolith;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class MonolithModulesTest {
    @Autowired private MockMvc mockMvc;

    @Test
    void testAllFourModules() throws Exception {
        mockMvc.perform(get("/api/students")).andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Aarav Sharma"));
        mockMvc.perform(get("/api/courses")).andExpect(status().isOk()).andExpect(jsonPath("$[0].code").value("CS101"));
        mockMvc.perform(get("/api/marks")).andExpect(status().isOk()).andExpect(jsonPath("$[0].score").value(88.5));
        mockMvc.perform(get("/api/departments")).andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("CSE"));
    }
}
