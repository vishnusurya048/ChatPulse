# AI-Powered Real-Time Chat Application

A production-ready, full-stack real-time chat application with JWT authentication, WebSocket messaging, persistent history, and Google Gemini AI integration.

---

## Project Structure

```
ai-chat-app/
├── pom.xml
├── sql/
│   └── schema.sql
├── src/main/
│   ├── java/com/aichat/
│   │   ├── AiChatApplication.java
│   │   ├── config/
│   │   │   ├── AppConfig.java          # RestTemplate bean
│   │   │   ├── SecurityConfig.java     # Spring Security + CORS
│   │   │   └── WebSocketConfig.java    # STOMP + JWT interceptor
│   │   ├── controller/
│   │   │   ├── AuthController.java     # POST /api/auth/*
│   │   │   ├── ChatWebSocketController.java  # @MessageMapping
│   │   │   └── ChatRestController.java # GET /api/chat/*
│   │   ├── dto/
│   │   │   ├── AuthDTOs.java
│   │   │   └── ChatDTOs.java
│   │   ├── entity/
│   │   │   ├── User.java
│   │   │   └── Message.java
│   │   ├── exception/
│   │   │   ├── BadRequestException.java
│   │   │   ├── ResourceNotFoundException.java
│   │   │   └── GlobalExceptionHandler.java
│   │   ├── repository/
│   │   │   ├── UserRepository.java
│   │   │   └── MessageRepository.java
│   │   ├── security/
│   │   │   ├── JwtUtil.java
│   │   │   └── JwtAuthFilter.java
│   │   └── service/
│   │       ├── AuthService.java
│   │       ├── ChatService.java
│   │       ├── GeminiService.java
│   │       └── UserDetailsServiceImpl.java
│   └── resources/
│       ├── application.properties
│       └── static/
│           ├── index.html              # Redirect to login
│           ├── login.html
│           ├── register.html
│           ├── chat.html
│           ├── css/style.css
│           └── js/main.js
```

---

## Prerequisites

| Tool          | Version    |
|---------------|------------|
| Java          | 17+        |
| Maven         | 3.8+       |
| MySQL         | 8.0+       |
| Google Gemini | API Key    |

---

## Local Setup & Run Instructions

### Step 1 — Create MySQL Database

```sql
CREATE DATABASE aichatdb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Then run the schema:

```bash
mysql -u root -p aichatdb < sql/schema.sql
```

### Step 2 — Set Environment Variables

**Linux / macOS:**
```bash
export DB_HOST=localhost
export DB_PORT=3306
export DB_NAME=aichatdb
export DB_USERNAME=root
export DB_PASSWORD=your_db_password
export JWT_SECRET=404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970
export JWT_EXPIRATION=86400000
export GEMINI_API_KEY=your_gemini_api_key_here
export ALLOWED_ORIGINS=http://localhost:8080
```

**Windows (PowerShell):**
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_db_password"
$env:GEMINI_API_KEY="your_gemini_api_key_here"
# ... etc.
```

### Step 3 — Build & Run

```bash
cd ai-chat-app
mvn clean package -DskipTests
java -jar target/ai-chat-app-1.0.0.jar
```

Or with Maven directly:

```bash
mvn spring-boot:run
```

### Step 4 — Access the Application

Open your browser: [http://localhost:8080](http://localhost:8080)

- Register a new account
- Log in
- Select a user (or AI_BOT) to start chatting

---

## Getting a Gemini API Key

1. Visit [https://makersuite.google.com/app/apikey](https://makersuite.google.com/app/apikey)
2. Create a new API key
3. Set it as `GEMINI_API_KEY` environment variable

---

## API Reference

### Authentication

| Method | Endpoint              | Description         | Auth Required |
|--------|-----------------------|---------------------|---------------|
| POST   | /api/auth/register    | Register new user   | No            |
| POST   | /api/auth/login       | Login + get JWT     | No            |
| POST   | /api/auth/logout      | Logout              | Yes           |
| GET    | /api/auth/me          | Current user info   | Yes           |

### Chat REST

| Method | Endpoint                              | Description                     |
|--------|---------------------------------------|---------------------------------|
| GET    | /api/chat/users                       | List all users (exc. current)   |
| GET    | /api/chat/history?with={username}     | Full conversation history       |
| GET    | /api/chat/history/paged?with=&page=&size= | Paginated history           |

### WebSocket (STOMP)

| Destination              | Direction    | Description           |
|--------------------------|--------------|-----------------------|
| /app/sendMessage         | Client → Server | Send a message     |
| /app/user.connect        | Client → Server | Notify online      |
| /app/user.disconnect     | Client → Server | Notify offline     |
| /user/{name}/queue/messages | Server → Client | Receive messages |
| /topic/status            | Server → All | User status updates   |

**Connect with headers:**
```javascript
stompClient.connect({ Authorization: `Bearer ${token}` }, onConnected, onError);
```

---

## Architecture

```
┌─────────────────────────────────────────────────────────┐
│                     CLIENT (Browser)                    │
│  HTML/CSS/JS  →  SockJS/STOMP  +  REST (fetch)         │
└────────────────────┬────────────────────────────────────┘
                     │ HTTP / WebSocket
┌────────────────────▼────────────────────────────────────┐
│                  SPRING BOOT SERVER                     │
│                                                         │
│  ┌─────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │ AuthController│ │ChatRestCtrl  │ │ChatWSCtrl     │  │
│  └──────┬──────┘  └──────┬───────┘  └──────┬───────┘  │
│         │                │                  │           │
│  ┌──────▼────────────────▼──────────────────▼───────┐  │
│  │                  Service Layer                    │  │
│  │  AuthService  │  ChatService  │  GeminiService   │  │
│  └──────┬────────────────┬──────────────────┬───────┘  │
│         │                │                  │           │
│  ┌──────▼────────────────▼───────┐  ┌───────▼───────┐  │
│  │   JPA Repository Layer        │  │  Gemini API   │  │
│  │  UserRepo  │  MessageRepo     │  │  (external)   │  │
│  └──────┬────────────────────────┘  └───────────────┘  │
│         │                                               │
│  ┌──────▼──────┐                                        │
│  │    MySQL    │                                        │
│  └─────────────┘                                        │
└─────────────────────────────────────────────────────────┘
```

---

## Security Implementation

| Concern             | Solution                                          |
|---------------------|---------------------------------------------------|
| Authentication      | JWT (HS256), 24h expiry, BCrypt(12) passwords     |
| Authorization       | Spring Security filter chain, role-based access   |
| WebSocket security  | JWT validated in STOMP CONNECT interceptor        |
| SQL Injection       | Spring Data JPA parameterized queries only        |
| XSS                 | Frontend `escapeHtml()`, no raw innerHTML from API |
| CSRF                | Stateless JWT (no sessions), disabled CSRF filter |
| Input Validation    | Jakarta Validation on all DTOs                    |
| Error handling      | Global handler — no stack traces to client        |

---

## Deployment (Docker / Cloud)

### Dockerfile

```dockerfile
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY target/ai-chat-app-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### docker-compose.yml

```yaml
version: '3.8'
services:
  db:
    image: mysql:8.0
    environment:
      MYSQL_ROOT_PASSWORD: ${DB_PASSWORD}
      MYSQL_DATABASE: aichatdb
    ports: ["3306:3306"]
    volumes: [db_data:/var/lib/mysql]

  app:
    build: .
    ports: ["8080:8080"]
    depends_on: [db]
    environment:
      DB_HOST: db
      DB_PORT: 3306
      DB_NAME: aichatdb
      DB_USERNAME: root
      DB_PASSWORD: ${DB_PASSWORD}
      JWT_SECRET: ${JWT_SECRET}
      GEMINI_API_KEY: ${GEMINI_API_KEY}
      ALLOWED_ORIGINS: https://yourdomain.com

volumes:
  db_data:
```

```bash
docker-compose up -d
```

### Cloud Deployment (AWS / GCP / Azure)

1. Build: `mvn clean package`
2. Push image to ECR / Artifact Registry / ACR
3. Deploy with ECS / Cloud Run / App Service
4. Use RDS / Cloud SQL for MySQL
5. Set environment variables in the cloud platform's secrets manager

---

## Scalability Recommendations

- **Horizontal Scaling**: Replace in-memory STOMP broker with RabbitMQ or ActiveMQ (Spring's `enableStompBrokerRelay`)
- **Session Sharing**: Use Spring Session + Redis for distributed JWT invalidation
- **Rate Limiting**: Add Bucket4j or API Gateway rate limiting
- **Message Queue**: Use Kafka for async AI processing under high load
- **Caching**: Cache user lists with Redis (@Cacheable)
- **CDN**: Serve static assets via CloudFront / Cloudflare
- **Database**: Add read replicas for history queries; partition `messages` table by date range
- **Monitoring**: Integrate Spring Actuator + Micrometer + Prometheus + Grafana
