package com.wipro.lab.studentjpa;

import com.wipro.lab.studentjpa.entity.Student;
import com.wipro.lab.studentjpa.repository.StudentRepository;
import com.wipro.lab.studentjpa.service.StudentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository repository;

    @InjectMocks
    private StudentService service;

    @Test
    void testCrudAndCustomQueries() {
        Student s1 = new Student(1L, "Aarav Sharma", "CSE", "aarav@wipro.edu", 88.5);
        when(repository.save(s1)).thenReturn(s1);
        when(repository.findAll()).thenReturn(List.of(s1));
        when(repository.findById(1L)).thenReturn(Optional.of(s1));
        when(repository.findByDepartment("CSE")).thenReturn(List.of(s1));
        when(repository.findByStudentName("Aarav Sharma")).thenReturn(List.of(s1));
        when(repository.findByMarksGreaterThan(80.0)).thenReturn(List.of(s1));

        assertEquals("Aarav Sharma", service.save(s1).getStudentName());
        assertEquals(1, service.findAll().size());
        assertTrue(service.findById(1L).isPresent());
        assertEquals(1, service.findByDepartment("CSE").size());
        assertEquals(1, service.findByStudentName("Aarav Sharma").size());
        assertEquals(1, service.findByMarksGreaterThan(80.0).size());

        service.deleteById(1L);
        verify(repository, times(1)).deleteById(1L);
    }
}
