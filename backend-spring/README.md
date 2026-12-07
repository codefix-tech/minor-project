# Smart Grievance Backend (Spring Boot + MongoDB Atlas)

Spring Boot 3 REST API backend for Smart Grievance, preserving the `/api/v1/` response envelope and JWT contract used by the Flutter mobile client.

## Prerequisites
- Java 17 or Java 21 (`brew install openjdk@21`)
- Maven 3.9+
- MongoDB Atlas connection string (`MONGODB_URI`)

## Configuration
Copy `.env.example` to `.env` (or export environment variables in your shell):
- `MONGODB_URI`: MongoDB Atlas SRV URI
- `JWT_SECRET`: 32+ character HMAC secret for access tokens
- `JWT_REFRESH_SECRET`: 32+ character HMAC secret for refresh tokens
- `PORT`: Server port (default `3000`)

## Run & Test
```bash
mvn test
mvn spring-boot:run
```

## Milestone 1 Endpoints
- `GET /api/v1/health`
- `GET /api/health`
