package com.wipro.lab.student;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StudentMiniProjectUnitTest {
    @Test
    void testStudentCreationInController() {
        StudentController controller = new StudentController();
        var created = controller.create(java.util.Map.of(
                "studentName", "Diya Patel",
                "department", "CSE",
                "email", "diya@wipro.edu",
                "marks", 94.0
        ));
        assertEquals(201, created.getStatusCode().value());
        assertEquals("Diya Patel", created.getBody().get("studentName"));
        assertTrue(controller.getAll().size() >= 3);
    }
}
