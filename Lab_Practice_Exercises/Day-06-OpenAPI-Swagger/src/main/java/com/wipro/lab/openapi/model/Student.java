package com.wipro.lab.openapi.model;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Student entity schema")
public class Student {
    @Schema(description = "Unique student identifier", example = "1")
    private Long studentID;

    @Schema(description = "Full name of the student", example = "Aarav Sharma")
    private String studentName;

    @Schema(description = "Academic department", example = "CSE")
    private String department;

    @Schema(description = "Student email address", example = "aarav.sharma@wipro.edu")
    private String email;

    @Schema(description = "Marks out of 100", example = "88.5")
    private Double marks;

    public Student() {}
    public Student(Long studentID, String studentName, String department, String email, Double marks) {
        this.studentID = studentID;
        this.studentName = studentName;
        this.department = department;
        this.email = email;
        this.marks = marks;
    }

    public Long getStudentID() { return studentID; }
    public void setStudentID(Long studentID) { this.studentID = studentID; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Double getMarks() { return marks; }
    public void setMarks(Double marks) { this.marks = marks; }
}
