CREATE DATABASE IF NOT EXISTS student_service_db;
CREATE DATABASE IF NOT EXISTS course_service_db;
CREATE DATABASE IF NOT EXISTS marks_service_db;

USE student_service_db;
CREATE TABLE IF NOT EXISTS students (
    studentid BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_name VARCHAR(255) NOT NULL,
    department VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    marks DOUBLE DEFAULT 0
);
INSERT INTO students (student_name, department, email, marks) VALUES
('Aarav Sharma', 'CSE', 'aarav.sharma@wipro.edu', 88.5),
('Priya Nair', 'ECE', 'priya.nair@wipro.edu', 92.0),
('Rohan Verma', 'IT', 'rohan.verma@wipro.edu', 78.0)
ON DUPLICATE KEY UPDATE marks = VALUES(marks);

USE course_service_db;
CREATE TABLE IF NOT EXISTS courses (
    courseid BIGINT AUTO_INCREMENT PRIMARY KEY,
    course_code VARCHAR(50) NOT NULL UNIQUE,
    course_name VARCHAR(200) NOT NULL,
    credits INT NOT NULL
);
INSERT INTO courses (course_code, course_name, credits) VALUES
('CS101', 'Spring Boot & REST APIs', 4),
('CS102', 'Microservices & Spring Cloud', 4),
('CS103', 'React JS & Angular', 3)
ON DUPLICATE KEY UPDATE credits = VALUES(credits);

USE marks_service_db;
CREATE TABLE IF NOT EXISTS marks (
    marksid BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    score DOUBLE NOT NULL,
    grade VARCHAR(5) NOT NULL
);
INSERT INTO marks (student_id, course_id, score, grade) VALUES
(1, 1, 88.5, 'A'),
(2, 2, 92.0, 'A+'),
(3, 3, 78.0, 'B+');
