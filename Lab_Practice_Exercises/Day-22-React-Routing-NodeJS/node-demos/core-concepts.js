import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const filePath = path.join(__dirname, 'sample-students.txt');

// 1. Buffer demo
const buf = Buffer.from('Wipro TalentNext Node.js Buffer Demo');
console.log('Buffer raw:', buf);
console.log('Buffer string:', buf.toString('utf8'));
console.log('Buffer byte length:', buf.length);

// 2. File System (fs) write & read demo
fs.writeFileSync(filePath, '1,Aarav Sharma,CSE,88.5\n2,Priya Nair,ECE,91.0\n', 'utf8');
console.log('\nFile written via fs.writeFileSync:', filePath);
console.log('File content via fs.readFileSync:\n' + fs.readFileSync(filePath, 'utf8'));

// 3. Stream demo
console.log('Reading via Readable Stream:');
const stream = fs.createReadStream(filePath, { encoding: 'utf8', highWaterMark: 24 });
stream.on('data', (chunk) => console.log('[STREAM CHUNK]', JSON.stringify(chunk)));
stream.on('end', () => console.log('[STREAM END] Completed reading file stream.'));
