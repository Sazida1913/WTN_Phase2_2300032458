import { Injectable } from '@angular/core';

export interface Student {
  studentID: number;
  studentName: string;
  department: string;
  email: string;
  marks: number;
}

@Injectable({ providedIn: 'root' })
export class StudentService {
  private students: Student[] = [
    { studentID: 1, studentName: 'Aarav Sharma', department: 'CSE', email: 'aarav@wipro.edu', marks: 88.5 },
    { studentID: 2, studentName: 'Priya Nair', department: 'ECE', email: 'priya@wipro.edu', marks: 91.0 },
    { studentID: 3, studentName: 'Rohan Verma', department: 'IT', email: 'rohan@wipro.edu', marks: 76.5 },
  ];
  private nextId = 4;

  getStudents(): Student[] { return [...this.students]; }
  getStudentById(id: number): Student | undefined { return this.students.find((s) => s.studentID === id); }
  addStudent(student: Omit<Student, 'studentID'>): Student {
    const created: Student = { studentID: this.nextId++, ...student };
    this.students.push(created);
    return created;
  }
  updateStudent(id: number, updated: Partial<Student>): Student | undefined {
    const idx = this.students.findIndex((s) => s.studentID === id);
    if (idx === -1) return undefined;
    this.students[idx] = { ...this.students[idx], ...updated };
    return this.students[idx];
  }
  deleteStudent(id: number): void {
    this.students = this.students.filter((s) => s.studentID !== id);
  }
}
