# Creates the required 'student-events' Kafka topic inside the Docker container
docker exec wipro-student-kafka /opt/kafka/bin/kafka-topics.sh `
  --create --if-not-exists `
  --topic student-events `
  --bootstrap-server localhost:9092 `
  --partitions 3 --replication-factor 1

docker exec wipro-student-kafka /opt/kafka/bin/kafka-topics.sh `
  --list --bootstrap-server localhost:9092
