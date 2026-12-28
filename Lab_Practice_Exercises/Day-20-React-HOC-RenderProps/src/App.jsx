import { useState } from 'react';
import withLogger from './components/withLogger.jsx';

function StudentList({ students }) {
  return (
    <div>
      <h3>Student List</h3>
      <ul>{students.map((s) => <li key={s.id}>{s.name} ({s.dept})</li>)}</ul>
    </div>
  );
}

function CourseList({ courses }) {
  return (
    <div>
      <h3>Course List</h3>
      <ul>{courses.map((c) => <li key={c.code}>{c.code} — {c.title}</li>)}</ul>
    </div>
  );
}

const LoggedStudentList = withLogger(StudentList, 'StudentList');
const LoggedCourseList = withLogger(CourseList, 'CourseList');

function DataProvider({ items, render }) {
  const [filter, setFilter] = useState('');
  const visible = items.filter((item) => JSON.stringify(item).toLowerCase().includes(filter.toLowerCase()));
  return (
    <div className="card" style={{ borderLeft: '4px solid #16a34a' }}>
      <small style={{ color: '#16a34a', fontWeight: 600 }}>Render Props Provider</small>
      <div style={{ margin: '8px 0' }}>
        <input placeholder="Filter items..." value={filter} onChange={(e) => setFilter(e.target.value)} />
      </div>
      {render(visible)}
    </div>
  );
}

export default function App() {
  const students = [
    { id: 1, name: 'Aarav Sharma', dept: 'CSE' },
    { id: 2, name: 'Priya Nair', dept: 'ECE' },
  ];
  const courses = [
    { code: 'CS101', title: 'Spring Boot & REST' },
    { code: 'CS102', title: 'React JS & Hooks' },
  ];

  return (
    <>
      <header><h1 style={{ margin: 0 }}>Day-20: HOC and Render Props</h1></header>
      <main className="container">
        <div className="grid">
          <LoggedStudentList students={students} />
          <LoggedCourseList courses={courses} />
        </div>
        <DataProvider
          items={students}
          render={(list) => (
            <ul>
              {list.map((s) => <li key={s.id}><strong>{s.name}</strong> — {s.dept}</li>)}
            </ul>
          )}
        />
        <div className="card">
          <h3>Pattern Comparison</h3>
          <table>
            <thead><tr><th>Pattern</th><th>Reuse Mechanism</th><th>Pros</th><th>Trade-offs</th></tr></thead>
            <tbody>
              <tr><td>Normal Component</td><td>JSX composition & props</td><td>Simplest, easy to read</td><td>Repeated logic if cross-cutting</td></tr>
              <tr><td>Higher Order Component</td><td>Function wrapping component</td><td>Injects logging/auth cleanly</td><td>Wrapper nesting, prop collision risk</td></tr>
              <tr><td>Render Props</td><td>Function prop returning JSX</td><td>Dynamic runtime flexibility</td><td>Callback nesting in JSX</td></tr>
            </tbody>
          </table>
        </div>
      </main>
    </>
  );
}
