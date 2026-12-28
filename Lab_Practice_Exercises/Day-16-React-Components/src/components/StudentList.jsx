import StudentCard from './StudentCard.jsx';

export default function StudentList({ students, onSelect }) {
  return (
    <section>
      <h2>Student Records ({students.length})</h2>
      <div className="grid">
        {students.map((s) => (
          <StudentCard key={s.studentID} student={s} onSelect={onSelect} />
        ))}
      </div>
    </section>
  );
}
