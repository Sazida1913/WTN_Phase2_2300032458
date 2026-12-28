import http from 'node:http';

const PORT = 3002;
const students = [
  { studentID: 1, studentName: 'Aarav Sharma', department: 'CSE', email: 'aarav@wipro.edu', marks: 88.5 },
  { studentID: 2, studentName: 'Priya Nair', department: 'ECE', email: 'priya@wipro.edu', marks: 91.0 },
  { studentID: 3, studentName: 'Rohan Verma', department: 'IT', email: 'rohan@wipro.edu', marks: 76.5 },
];

const server = http.createServer((req, res) => {
  res.writeHead(200, {
    'Content-Type': 'application/json',
    'Access-Control-Allow-Origin': '*',
  });
  res.end(JSON.stringify({ count: students.length, students }, null, 2));
});

server.listen(PORT, () => {
  console.log(`Student JSON server running at http://localhost:${PORT}`);
});
