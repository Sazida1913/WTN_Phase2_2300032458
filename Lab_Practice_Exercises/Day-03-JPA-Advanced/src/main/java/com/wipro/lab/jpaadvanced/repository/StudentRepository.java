package com.wipro.lab.jpaadvanced.repository;

import com.wipro.lab.jpaadvanced.entity.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    // Pagination & sorting with department filter
    Page<Student> findByDepartmentDepartmentName(String departmentName, Pageable pageable);

    // Custom JPQL Queries
    @Query("SELECT s FROM Student s WHERE s.department.departmentName = :dept ORDER BY s.marks DESC")
    List<Student> findStudentsByDepartmentSortedByMarks(@Param("dept") String departmentName);

    @Query("SELECT s FROM Student s WHERE s.marks >= :minMarks")
    List<Student> findTopScorers(@Param("minMarks") Double minMarks);

    @Query("SELECT s FROM Student s WHERE LOWER(s.studentName) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Student> searchByNameKeyword(@Param("keyword") String keyword);

    @Query("SELECT s.department.departmentName, AVG(s.marks) FROM Student s GROUP BY s.department.departmentName")
    List<Object[]> getAverageMarksByDepartment();
}
