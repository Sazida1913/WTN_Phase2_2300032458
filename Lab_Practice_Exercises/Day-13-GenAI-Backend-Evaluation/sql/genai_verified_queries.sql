-- Day-13 Ex 3: Verified SQL Queries for Student Management System
USE studentdb;

-- 1. List top 5 scoring students
SELECT studentid, student_name, department, marks
FROM students
ORDER BY marks DESC
LIMIT 5;

-- 2. Count students and calculate average marks per department
SELECT department, COUNT(*) AS total_students, ROUND(AVG(marks), 2) AS avg_marks
FROM students
GROUP BY department
ORDER BY avg_marks DESC;

-- 3. Find students scoring above overall average
SELECT student_name, department, marks
FROM students
WHERE marks > (SELECT AVG(marks) FROM students);

-- 4. Find duplicate email records (data integrity audit)
SELECT email, COUNT(*) AS occurrences
FROM students
GROUP BY email
HAVING COUNT(*) > 1;
