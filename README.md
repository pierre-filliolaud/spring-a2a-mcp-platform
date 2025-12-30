

docker run --rm -p 4222:4222 -p 8222:8222 nats:2.10

curl -X POST http://localhost:8080/ask \
-H "Content-Type: application/json" \
-d '{"question":"Add a P1 feature: export dashboards to PDF with acceptance criteria."}'


./gradlew clean build
docker compose up --build
