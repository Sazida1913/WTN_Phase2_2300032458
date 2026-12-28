import Welcome from './components/Welcome.jsx';

export default function App() {
  const student = {
    id: 'WTN-101',
    name: 'Aarav Sharma',
    department: 'CSE',
    email: 'aarav.sharma@wipro.edu',
    marks: 88.5,
  };

  return (
    <>
      <header>
        <h1 style={{ margin: 0 }}>Student Management Portal — Day 15</h1>
      </header>
      <main className="container">
        <Welcome student={student} />
        <div className="card">
          <h3>Vite React Project Structure</h3>
          <ul>
            <li><code>package.json</code> — Project metadata, scripts, and dependencies</li>
            <li><code>src/</code> — Application source code and components</li>
            <li><code>public/</code> — Static assets served directly</li>
            <li><code>src/App.jsx</code> — Root application component</li>
            <li><code>src/main.jsx</code> — Entry point mounting React into DOM</li>
          </ul>
        </div>
      </main>
      <footer>Wipro TalentNext React Lab — Day 15</footer>
    </>
  );
}
