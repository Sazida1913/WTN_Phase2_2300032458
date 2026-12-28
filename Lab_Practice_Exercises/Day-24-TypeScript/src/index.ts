// Ex 2: Variables, data types, arrays, functions, loops, conditions
const batchName: string = 'Wipro TalentNext 2026';
const passThreshold: number = 40;
const isActive: boolean = true;
const departments: string[] = ['CSE', 'ECE', 'IT', 'EEE'];

function evaluateResult(marks: number): string {
  if (marks >= 85) return 'Distinction';
  if (marks >= 60) return 'First Class';
  if (marks >= passThreshold) return 'Pass';
  return 'Fail';
}

console.log(`=== ${batchName} (Active: ${isActive}) ===`);
console.log('Departments:');
for (const dept of departments) {
  console.log(`  - ${dept}`);
}

// Ex 5: Interfaces
interface IStudent {
  studentID: number;
  studentName: string;
  department: string;
  email: string;
  marks: number;
}

interface Gradable {
  getGrade(): string;
}

// Ex 3: Student class with properties, constructor, and methods
class Student implements IStudent, Gradable {
  studentID: number;
  studentName: string;
  department: string;
  email: string;
  marks: number;

  constructor(studentID: number, studentName: string, department: string, email: string, marks: number) {
    this.studentID = studentID;
    this.studentName = studentName;
    this.department = department;
    this.email = email;
    this.marks = marks;
  }

  getGrade(): string {
    return evaluateResult(this.marks);
  }

  display(): void {
    console.log(
      `[#${this.studentID}] ${this.studentName} | Dept: ${this.department} | Email: ${this.email} | Marks: ${this.marks} | Grade: ${this.getGrade()}`
    );
  }
}

// Ex 4: Inheritance
class ScholarshipStudent extends Student {
  scholarshipAmount: number;

  constructor(
    studentID: number,
    studentName: string,
    department: string,
    email: string,
    marks: number,
    scholarshipAmount: number
  ) {
    super(studentID, studentName, department, email, marks);
    this.scholarshipAmount = scholarshipAmount;
  }

  override display(): void {
    super.display();
    console.log(`    -> Scholarship Awarded: INR ${this.scholarshipAmount}`);
  }
}

// Ex 6: Array of Student objects and display details
const students: Student[] = [
  new Student(1, 'Aarav Sharma', 'CSE', 'aarav@wipro.edu', 88.5),
  new Student(2, 'Priya Nair', 'ECE', 'priya@wipro.edu', 74.0),
  new Student(3, 'Rohan Verma', 'IT', 'rohan@wipro.edu', 52.0),
  new ScholarshipStudent(4, 'Diya Patel', 'CSE', 'diya@wipro.edu', 95.5, 50000),
];

console.log('\n=== Student Records ===');
for (let i = 0; i < students.length; i++) {
  students[i].display();
}

const totalMarks = students.reduce((sum, s) => sum + s.marks, 0);
console.log(`\nAverage Marks: ${(totalMarks / students.length).toFixed(2)}`);
