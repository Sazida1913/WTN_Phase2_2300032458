export default function StudentCard({ student, onSelect }) {
  return (
    <div className="card" style={{ cursor: 'pointer' }} onClick={() => onSelect?.(student)}>
      <h3 style={{ marginTop: 0 }}>{student.studentName}</h3>
      <span className="badge">{student.department}</span>
      <p>ID: {student.studentID}</p>
      <p>Marks: <strong>{student.marks}</strong></p>
    </div>
  );
}
