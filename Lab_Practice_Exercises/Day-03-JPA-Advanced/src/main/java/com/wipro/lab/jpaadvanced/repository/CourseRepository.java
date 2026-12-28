package com.wipro.lab.jpaadvanced.repository;

import com.wipro.lab.jpaadvanced.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRepository extends JpaRepository<Course, Long> {}
