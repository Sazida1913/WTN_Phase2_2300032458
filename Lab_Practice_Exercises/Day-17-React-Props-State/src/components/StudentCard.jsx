export default function StudentCard({ studentID, studentName, department, marks }) {
  return (
    <div className="card">
      <h4 style={{ margin: '0 0 6px' }}>{studentName}</h4>
      <p style={{ margin: '4px 0' }}><strong>ID:</strong> {studentID}</p>
      <p style={{ margin: '4px 0' }}><strong>Department:</strong> {department}</p>
      <p style={{ margin: '4px 0' }}><strong>Marks:</strong> {marks}</p>
    </div>
  );
}
