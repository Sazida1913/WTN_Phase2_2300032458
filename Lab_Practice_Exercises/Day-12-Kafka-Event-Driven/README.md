# Day-12: Event-Driven Microservices using Apache Kafka

Implements the full workflow:
`Student Registration → Kafka Producer → student-events topic → Kafka Consumer → Marks Service`

## Quick Start
1. Start Kafka broker (KRaft mode):
   ```powershell
   docker compose up -d
   ```
2. Create the `student-events` topic:
   ```powershell
   .\scripts\create-topic.ps1
   ```
3. Run `marks-service-consumer` (`8083`) and `student-service-producer` (`8081`).
4. Trigger registration event:
   ```powershell
   curl -X POST http://localhost:8081/api/students/register -H "Content-Type: application/json" -d '{"studentID":101,"studentName":"Aarav Sharma","department":"CSE"}'
   ```
5. Verify consumed event: `GET http://localhost:8083/api/marks/events`.
