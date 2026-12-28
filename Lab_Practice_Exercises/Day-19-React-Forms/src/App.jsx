import { useRef, useState } from 'react';

const initialForm = { studentName: '', rollNumber: '', email: '', department: 'CSE', gender: 'Male' };

export default function App() {
  const [form, setForm] = useState(initialForm);
  const [errors, setErrors] = useState({});
  const [submitted, setSubmitted] = useState(null);

  // Uncontrolled form refs
  const unctrlNameRef = useRef(null);
  const unctrlRollRef = useRef(null);
  const [unctrlResult, setUnctrlResult] = useState(null);

  const validate = () => {
    const errs = {};
    if (!form.studentName.trim()) errs.studentName = 'Student Name is required';
    if (!/^[A-Z]{2,4}-\d{3,4}$/i.test(form.rollNumber)) errs.rollNumber = 'Roll Number format must be e.g. CS-101 or WTN-1001';
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)) errs.email = 'Please enter a valid email address';
    if (!form.department) errs.department = 'Department is required';
    if (!form.gender) errs.gender = 'Gender is required';
    setErrors(errs);
    return Object.keys(errs).length === 0;
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    if (validate()) {
      setSubmitted(form);
    }
  };

  const handleUncontrolled = (e) => {
    e.preventDefault();
    setUnctrlResult({ name: unctrlNameRef.current.value, roll: unctrlRollRef.current.value });
  };

  return (
    <>
      <header><h1 style={{ margin: 0 }}>Day-19: Student Registration Form (Controlled & Uncontrolled)</h1></header>
      <main className="container">
        <div className="card">
          <h2>Controlled Student Registration Form</h2>
          <form onSubmit={handleSubmit} style={{ display: 'grid', gap: 10, maxWidth: 480 }}>
            <div>
              <label>Student Name</label><br />
              <input value={form.studentName} onChange={(e) => setForm({ ...form, studentName: e.target.value })} style={{ width: '100%' }} />
              {errors.studentName && <div className="error">{errors.studentName}</div>}
            </div>
            <div>
              <label>Roll Number (e.g., CS-101)</label><br />
              <input value={form.rollNumber} onChange={(e) => setForm({ ...form, rollNumber: e.target.value })} style={{ width: '100%' }} />
              {errors.rollNumber && <div className="error">{errors.rollNumber}</div>}
            </div>
            <div>
              <label>Email</label><br />
              <input value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} style={{ width: '100%' }} />
              {errors.email && <div className="error">{errors.email}</div>}
            </div>
            <div>
              <label>Department</label><br />
              <select value={form.department} onChange={(e) => setForm({ ...form, department: e.target.value })} style={{ width: '100%' }}>
                <option>CSE</option><option>ECE</option><option>IT</option><option>EEE</option>
              </select>
            </div>
            <div>
              <label>Gender: </label>
              {['Male', 'Female', 'Other'].map((g) => (
                <label key={g} style={{ marginRight: 12 }}>
                  <input type="radio" name="gender" value={g} checked={form.gender === g} onChange={(e) => setForm({ ...form, gender: e.target.value })} /> {g}
                </label>
              ))}
            </div>
            <button type="submit">Register Student</button>
          </form>
        </div>

        {submitted && (
          <div className="card">
            <h3>Submitted Student Details</h3>
            <p><strong>Name:</strong> {submitted.studentName} | <strong>Roll:</strong> {submitted.rollNumber}</p>
            <p><strong>Email:</strong> {submitted.email} | <strong>Dept:</strong> {submitted.department} | <strong>Gender:</strong> {submitted.gender}</p>
          </div>
        )}

        <div className="card">
          <h2>Uncontrolled Component Example (useRef)</h2>
          <form onSubmit={handleUncontrolled} style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <input ref={unctrlNameRef} placeholder="Student Name" defaultValue="Diya Patel" />
            <input ref={unctrlRollRef} placeholder="Roll Number" defaultValue="IT-202" />
            <button type="submit" className="secondary">Read Refs</button>
          </form>
          {unctrlResult && <p>Read from DOM refs: <strong>{unctrlResult.name}</strong> ({unctrlResult.roll})</p>}
        </div>
      </main>
    </>
  );
}
