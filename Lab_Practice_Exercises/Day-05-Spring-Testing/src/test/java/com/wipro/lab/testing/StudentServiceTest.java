package com.wipro.lab.testing;

import com.wipro.lab.testing.entity.Student;
import com.wipro.lab.testing.repository.StudentRepository;
import com.wipro.lab.testing.service.StudentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @InjectMocks
    private StudentService studentService;

    private Student sample;

    @BeforeEach
    void setUp() {
        sample = new Student(1L, "Aarav Sharma", "CSE", "aarav@wipro.edu", 89.0);
    }

    @Test
    void testStudentCreation() {
        when(studentRepository.save(sample)).thenReturn(sample);
        Student created = studentService.createStudent(sample);
        assertNotNull(created);
        assertEquals("Aarav Sharma", created.getStudentName());
        verify(studentRepository, times(1)).save(sample);
    }

    @Test
    void testStudentRetrieval() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(sample));
        Student found = studentService.getStudentById(1L);
        assertEquals("CSE", found.getDepartment());
        verify(studentRepository, times(1)).findById(1L);
    }

    @Test
    void testStudentNotFound() {
        when(studentRepository.findById(99L)).thenReturn(Optional.empty());
        RuntimeException ex = assertThrows(RuntimeException.class, () -> studentService.getStudentById(99L));
        assertTrue(ex.getMessage().contains("99"));
        verify(studentRepository, times(1)).findById(99L);
    }

    @Test
    void testStudentDeletion() {
        when(studentRepository.existsById(1L)).thenReturn(true);
        doNothing().when(studentRepository).deleteById(1L);
        studentService.deleteStudent(1L);
        verify(studentRepository, times(1)).existsById(1L);
        verify(studentRepository, times(1)).deleteById(1L);
    }
}
