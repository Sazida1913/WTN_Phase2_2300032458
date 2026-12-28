export default function StudentDetails({ student }) {
  if (!student) return <div className="card"><p>Select a student card to view details.</p></div>;
  return (
    <div className="card">
      <h3>Selected Student Details</h3>
      <p><strong>ID:</strong> {student.studentID}</p>
      <p><strong>Name:</strong> {student.studentName}</p>
      <p><strong>Department:</strong> {student.department}</p>
      <p><strong>Email:</strong> {student.email}</p>
      <p><strong>Marks:</strong> {student.marks}%</p>
    </div>
  );
}
