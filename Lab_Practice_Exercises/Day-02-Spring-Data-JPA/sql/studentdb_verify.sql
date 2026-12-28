CREATE DATABASE IF NOT EXISTS studentdb;
USE studentdb;

CREATE TABLE IF NOT EXISTS students (
    studentid BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_name VARCHAR(255) NOT NULL,
    department VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    marks DOUBLE
);

INSERT INTO students (student_name, department, email, marks) VALUES
('Aarav Sharma', 'CSE', 'aarav.sharma@wipro.edu', 88.5),
('Priya Nair', 'ECE', 'priya.nair@wipro.edu', 91.0),
('Rohan Verma', 'IT', 'rohan.verma@wipro.edu', 76.5)
ON DUPLICATE KEY UPDATE marks = VALUES(marks);

-- Verify records in MySQL
SELECT * FROM students;
SELECT * FROM students WHERE department = 'CSE';
SELECT * FROM students WHERE student_name = 'Priya Nair';
SELECT * FROM students WHERE marks > 80;
