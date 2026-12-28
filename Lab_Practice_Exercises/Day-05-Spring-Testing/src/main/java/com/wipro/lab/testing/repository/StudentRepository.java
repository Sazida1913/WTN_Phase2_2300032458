package com.wipro.lab.testing.repository;

import com.wipro.lab.testing.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<Student, Long> {}
