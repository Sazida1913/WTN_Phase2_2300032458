import { BrowserRouter, Link, Outlet, Route, Routes, useParams } from 'react-router-dom';

const STUDENTS = [
  { id: '1', name: 'Aarav Sharma', dept: 'CSE', email: 'aarav@wipro.edu', marks: { java: 88, react: 92, sql: 85 } },
  { id: '2', name: 'Priya Nair', dept: 'ECE', email: 'priya@wipro.edu', marks: { java: 91, react: 89, sql: 94 } },
  { id: '3', name: 'Rohan Verma', dept: 'IT', email: 'rohan@wipro.edu', marks: { java: 76, react: 81, sql: 79 } },
];

function StudentsLayout() {
  return (
    <div>
      <h2>Students (Nested Routing)</h2>
      <div className="card">
        <div style={{ display: 'flex', gap: 12, marginBottom: 12 }}>
          {STUDENTS.map((s) => (
            <Link key={s.id} to={`/students/${s.id}`}><button className="secondary">{s.name}</button></Link>
          ))}
        </div>
        <Outlet />
      </div>
    </div>
  );
}

function StudentDetail() {
  const { id } = useParams();
  const s = STUDENTS.find((st) => st.id === id) || STUDENTS[0];
  return (
    <div>
      <h3>{s.name} (ID: {s.id})</h3>
      <p><strong>Department:</strong> {s.dept} | <strong>Email:</strong> {s.email}</p>
      <Link to={`/students/${s.id}/marks`}><button>View Nested Marks</button></Link>
      <Outlet />
    </div>
  );
}

function StudentMarks() {
  const { id } = useParams();
  const s = STUDENTS.find((st) => st.id === id) || STUDENTS[0];
  return (
    <div className="card" style={{ marginTop: 12, background: '#f1f5f9' }}>
      <h4>Marks for {s.name}</h4>
      <p>Java: {s.marks.java} | React: {s.marks.react} | SQL: {s.marks.sql}</p>
    </div>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <header>
        <nav>
          <Link to="/">Home</Link>
          <Link to="/students">Students</Link>
        </nav>
      </header>
      <main className="container">
        <Routes>
          <Route path="/" element={<div className="card"><h2>Day-22: Nested & Dynamic Routing + Node.js</h2><p>Go to <Link to="/students">Students</Link> to test nested & dynamic routes (<code>/students/:id/marks</code>).</p></div>} />
          <Route path="/students" element={<StudentsLayout />}>
            <Route index element={<p>Select a student above to load dynamic route <code>/students/:id</code>.</p>} />
            <Route path=":id" element={<StudentDetail />}>
              <Route path="marks" element={<StudentMarks />} />
            </Route>
          </Route>
        </Routes>
      </main>
    </BrowserRouter>
  );
}
