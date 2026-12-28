export default function Welcome({ student }) {
  return (
    <div className="card">
      <h2>Welcome, {student.name}!</h2>
      <p><strong>Student ID:</strong> {student.id}</p>
      <p><strong>Department:</strong> {student.department}</p>
      <p><strong>Email:</strong> {student.email}</p>
      <p><strong>Marks:</strong> {student.marks}%</p>
    </div>
  );
}
