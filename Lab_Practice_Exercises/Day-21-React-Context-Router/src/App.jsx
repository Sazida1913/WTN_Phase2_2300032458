import { BrowserRouter, Link, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext.jsx';

function ProtectedRoute({ children }) {
  const { user } = useAuth();
  return user ? children : <Navigate to="/" replace />;
}

function Navbar() {
  const { user, login, logout } = useAuth();
  return (
    <header style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
      <nav>
        <Link to="/">Home</Link>
        <Link to="/student">Student Dashboard (Protected)</Link>
        <Link to="/courses">Courses</Link>
        <Link to="/about">About</Link>
      </nav>
      <div>
        {user ? (
          <><span style={{ marginRight: 10 }}>Hi, {user.name}</span><button className="danger" onClick={logout}>Logout</button></>
        ) : (
          <button onClick={() => login('Aarav Sharma')}>Login</button>
        )}
      </div>
    </header>
  );
}

const Home = () => <div className="card"><h2>Home</h2><p>Click Login in the header to access the protected Student Dashboard.</p></div>;
const StudentDashboard = () => <div className="card"><h2>Protected Student Dashboard</h2><p>Authenticated view showing enrolled courses, attendance, and grades.</p></div>;
const Courses = () => <div className="card"><h2>Courses</h2><ul><li>CS101 — Spring Boot</li><li>CS102 — React JS</li><li>CS103 — Angular</li></ul></div>;
const About = () => <div className="card"><h2>About</h2><p>Wipro TalentNext Day-21 Context API & React Router Lab.</p></div>;

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Navbar />
        <main className="container">
          <Routes>
            <Route path="/" element={<Home />} />
            <Route path="/student" element={<ProtectedRoute><StudentDashboard /></ProtectedRoute>} />
            <Route path="/courses" element={<Courses />} />
            <Route path="/about" element={<About />} />
          </Routes>
        </main>
      </BrowserRouter>
    </AuthProvider>
  );
}
