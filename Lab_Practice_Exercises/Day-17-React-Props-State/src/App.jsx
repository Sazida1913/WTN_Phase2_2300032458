import { useState } from 'react';
import StudentCard from './components/StudentCard.jsx';

const STUDENTS = [
  { studentID: 1, studentName: 'Aarav Sharma', department: 'CSE', marks: 88 },
  { studentID: 2, studentName: 'Priya Nair', department: 'ECE', marks: 92 },
  { studentID: 3, studentName: 'Rohan Verma', department: 'IT', marks: 75 },
  { studentID: 4, studentName: 'Diya Patel', department: 'CSE', marks: 95 },
  { studentID: 5, studentName: 'Karthik Reddy', department: 'EEE', marks: 68 },
];

export default function App() {
  const [count, setCount] = useState(0);
  const [scores, setScores] = useState({ java: 85, react: 90, sql: 78 });
  const [search, setSearch] = useState('');

  const total = Number(scores.java) + Number(scores.react) + Number(scores.sql);
  const average = (total / 3).toFixed(2);
  const passed = average >= 40;

  const filtered = STUDENTS.filter(
    (s) =>
      s.studentName.toLowerCase().includes(search.toLowerCase()) ||
      s.department.toLowerCase().includes(search.toLowerCase())
  );

  return (
    <>
      <header><h1 style={{ margin: 0 }}>Day-17: React Props and State</h1></header>
      <main className="container">
        <div className="card">
          <h2>Counter (useState)</h2>
          <p style={{ fontSize: 28, fontWeight: 700 }}>{count}</p>
          <div style={{ display: 'flex', gap: 8 }}>
            <button onClick={() => setCount((c) => c + 1)}>Increment</button>
            <button className="secondary" onClick={() => setCount((c) => c - 1)}>Decrement</button>
            <button className="danger" onClick={() => setCount(0)}>Reset</button>
          </div>
        </div>

        <div className="card">
          <h2>Marks Calculator</h2>
          <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap', marginBottom: 12 }}>
            {Object.keys(scores).map((sub) => (
              <label key={sub}>
                {sub.toUpperCase()}:{' '}
                <input
                  type="number" min="0" max="100"
                  value={scores[sub]}
                  onChange={(e) => setScores({ ...scores, [sub]: e.target.value })}
                  style={{ width: 80 }}
                />
              </label>
            ))}
          </div>
          <p>
            <strong>Total:</strong> {total} / 300 &nbsp;|&nbsp;
            <strong>Average:</strong> {average}% &nbsp;|&nbsp;
            <span className={`badge ${passed ? 'pass' : 'fail'}`}>{passed ? 'PASS' : 'FAIL'}</span>
          </p>
        </div>

        <div className="card">
          <h2>Student Search & Props Cards</h2>
          <input
            placeholder="Search by name or department..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            style={{ width: '100%', marginBottom: 14 }}
          />
          <div className="grid">
            {filtered.map((s) => (
              <StudentCard key={s.studentID} {...s} />
            ))}
          </div>
        </div>
      </main>
      <footer>Wipro TalentNext — Props & State Lab</footer>
    </>
  );
}
