import { useState } from 'react';
import Header from './components/Header.jsx';
import Footer from './components/Footer.jsx';
import StudentList from './components/StudentList.jsx';
import StudentDetails from './components/StudentDetails.jsx';

const STUDENTS = [
  { studentID: 1, studentName: 'Aarav Sharma', department: 'CSE', email: 'aarav@wipro.edu', marks: 88.5 },
  { studentID: 2, studentName: 'Priya Nair', department: 'ECE', email: 'priya@wipro.edu', marks: 91.0 },
  { studentID: 3, studentName: 'Rohan Verma', department: 'IT', email: 'rohan@wipro.edu', marks: 76.5 },
  { studentID: 4, studentName: 'Diya Patel', department: 'CSE', email: 'diya@wipro.edu', marks: 94.0 },
  { studentID: 5, studentName: 'Karthik Reddy', department: 'EEE', email: 'karthik@wipro.edu', marks: 82.0 },
];

export default function App() {
  const [selected, setSelected] = useState(STUDENTS[0]);
  return (
    <>
      <Header />
      <main className="container">
        <StudentList students={STUDENTS} onSelect={setSelected} />
        <StudentDetails student={selected} />
      </main>
      <Footer />
    </>
  );
}
