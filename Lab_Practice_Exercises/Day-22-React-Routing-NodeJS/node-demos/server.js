import http from 'node:http';

const PORT = 3001;
const server = http.createServer((req, res) => {
  res.writeHead(200, { 'Content-Type': 'text/plain' });
  res.end('Hello from Basic Node.js HTTP Server (Wipro TalentNext Day-22)!\n');
});

server.listen(PORT, () => {
  console.log(`Basic HTTP server running at http://localhost:${PORT}`);
});
