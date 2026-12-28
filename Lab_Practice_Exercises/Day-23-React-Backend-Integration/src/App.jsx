import { useEffect, useState } from 'react';

const API_URL = 'http://localhost:8080/students';
const EMPTY_FORM = { studentName: '', department: 'CSE', email: '', marks: '' };

export default function App() {
  const [students, setStudents] = useState([]);
  const [form, setForm] = useState(EMPTY_FORM);
  const [editingId, setEditingId] = useState(null);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const fetchStudents = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await fetch(API_URL);
      if (!res.ok) throw new Error(`HTTP ${res.status}: Failed to load students`);
      const data = await res.json();
      setStudents(data);
    } catch (err) {
      setError(`${err.message}. Ensure Spring Boot Day-01/Day-02 API is running on http://localhost:8080.`);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { fetchStudents(); }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    const payload = { ...form, marks: Number(form.marks) };
    const method = editingId ? 'PUT' : 'POST';
    const url = editingId ? `${API_URL}/${editingId}` : API_URL;
    try {
      const res = await fetch(url, {
        method,
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload),
      });
      if (!res.ok) throw new Error(`HTTP ${res.status}: Save failed`);
      setForm(EMPTY_FORM);
      setEditingId(null);
      await fetchStudents();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleDelete = async (id) => {
    setError('');
    try {
      const res = await fetch(`${API_URL}/${id}`, { method: 'DELETE' });
      if (!res.ok) throw new Error(`HTTP ${res.status}: Delete failed`);
      await fetchStudents();
    } catch (err) {
      setError(err.message);
    }
  };

  const startEdit = (s) => {
    setEditingId(s.studentID);
    setForm({ studentName: s.studentName, department: s.department, email: s.email, marks: s.marks });
  };

  const filtered = students.filter(
    (s) =>
      (s.studentName || '').toLowerCase().includes(search.toLowerCase()) ||
      (s.department || '').toLowerCase().includes(search.toLowerCase())
  );

  return (
    <>
      <header><h1 style={{ margin: 0 }}>Day-23: React Student Management Mini Project</h1></header>
      <main className="container">
        <div className="card">
          <h2>{editingId ? `Update Student #${editingId}` : 'Register New Student'}</h2>
          <form onSubmit={handleSubmit} style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit,minmax(180px,1fr))', gap: 10 }}>
            <input required placeholder="Student Name" value={form.studentName} onChange={(e) => setForm({ ...form, studentName: e.target.value })} />
            <input required placeholder="Department" value={form.department} onChange={(e) => setForm({ ...form, department: e.target.value })} />
            <input required type="email" placeholder="Email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
            <input required type="number" min="0" max="100" step="0.5" placeholder="Marks" value={form.marks} onChange={(e) => setForm({ ...form, marks: e.target.value })} />
            <button type="submit">{editingId ? 'Update' : 'Register'}</button>
            {editingId && <button type="button" className="secondary" onClick={() => { setEditingId(null); setForm(EMPTY_FORM); }}>Cancel</button>}
          </form>
        </div>

        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12, gap: 10 }}>
            <h2 style={{ margin: 0 }}>Student List ({filtered.length})</h2>
            <input placeholder="Search name or department..." value={search} onChange={(e) => setSearch(e.target.value)} style={{ minWidth: 240 }} />
            <button className="secondary" onClick={fetchStudents}>Refresh</button>
          </div>

          {loading && <p>Loading students from Spring Boot API...</p>}
          {error && <div className="error" style={{ padding: 10, background: '#fee2e2', borderRadius: 6, marginBottom: 10 }}>{error}</div>}

          <table>
            <thead><tr><th>ID</th><th>Name</th><th>Department</th><th>Email</th><th>Marks</th><th>Actions</th></tr></thead>
            <tbody>
              {filtered.map((s) => (
                <tr key={s.studentID}>
                  <td>{s.studentID}</td>
                  <td>{s.studentName}</td>
                  <td><span className="badge">{s.department}</span></td>
                  <td>{s.email}</td>
                  <td>{s.marks}</td>
                  <td style={{ display: 'flex', gap: 6 }}>
                    <button className="secondary" onClick={() => startEdit(s)}>Edit</button>
                    <button className="danger" onClick={() => handleDelete(s.studentID)}>Delete</button>
                  </td>
                </tr>
              ))}
              {!loading && filtered.length === 0 && (
                <tr><td colSpan="6" style={{ textAlign: 'center', color: '#64748b' }}>No students found.</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </main>
    </>
  );
}
