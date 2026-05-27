# Cally Mobile Chat Service

Cally is a voice-first meeting and reminder assistant that integrates Speech-to-Text (STT), NLP/LLM (Gemini), message queuing (RabbitMQ), and calendar integration. The backend is a Spring Boot service that processes voice commands to manage meetings, reminders, and notifications.

## 🚀 Overview

The Cally ecosystem follows this high-level architecture:
**Voice Input (Flutter App)** → **STT** → **NLP/Intent Extraction (Gemini)** → **RabbitMQ Queue** → **Spring Backend** → **Calendar/Email/SMS**

### Key Features
- **Voice-to-Command**: Converts voice input into structured meeting/reminder tasks.
- **AI-Powered Intent Extraction**: Uses Google Gemini to extract participants, dates, times, and actions from natural language.
- **Asynchronous Processing**: Decouples long-running operations (API calls, email) via RabbitMQ.
- **Multi-Calendar Integration**: Supports Google Calendar (and Apple Calendar via OAuth2/Feign).
- **Proactive Notifications**: Sends reminders via Email, SMS, and Push notifications.

---

## 🛠 Tech Stack

- **Language**: Java 21
- **Framework**: Spring Boot 3.2.1
- **Persistence**: MySQL 8.0
- **Message Broker**: RabbitMQ
- **AI/NLP**: Google Gemini (via `google-genai`)
- **Security**: JWT (Stateless), Spring Security, OAuth2
- **External APIs**: Google Calendar, Google Contacts (Feign Clients)
- **Monitoring**: Micrometer + Prometheus (Actuator)
- **Containerization**: Docker, Kubernetes (Minikube)

---

## 📋 Requirements

- **Java**: 21
- **Maven**: 3.9+
- **Docker**: For running MySQL and RabbitMQ
- **Minikube** (Optional): For K8s deployment
- **Google Cloud Account**: For Gemini API and Google OAuth2 credentials

---

## ⚙️ Configuration & Environment Variables

Create a `proprts.env` file or set the following environment variables:

| Variable | Description | Example |
| :--- | :--- | :--- |
| `DB_URL` | MySQL Connection URL | `jdbc:mysql://localhost:3308/chatservice` |
| `DB_USERNAME` | MySQL Username | `root` |
| `DB_PASSWORD` | MySQL Password | `1111` |
| `JWT_SECRET` | Secret for signing JWTs | `SuperSecureKeyThatIsLongEnough...` |
| `GEMINI_API_KEY` | Google Gemini API Key | `AIzaSy...` |
| `GOOGLE_CLIENT_ID` | Google OAuth2 Client ID | `58151256...` |
| `GOOGLE_CLIENT_SECRET`| Google OAuth2 Client Secret | `GOCSPX-...` |
| `RABBIT_HOST` | RabbitMQ Host | `localhost` |
| `SMTP_PASSWORD` | Gmail App Password | `nghf dltk ...` |

---

## 🚀 Getting Started

### 1. Start Infrastructure
Use Docker Compose to launch the database and message broker:
```bash
docker-compose up -d
```

### 2. Build the Project
Compile and package the application using Maven:
```bash
mvn clean install
```

### 3. Run Locally
Start the Spring Boot application:
```bash
mvn spring-boot:run
```

### 4. Build Docker Image
```bash
mvn spring-boot:build-image
```

---

## ☸️ Kubernetes Deployment (Minikube)

Detailed guidance is in `MinikubeBuildGuidance.txt`.

1. **Start Minikube**: `minikube start`
2. **Build JAR**: `mvn clean package -DskipTests`
3. **Build Image in Minikube**:
   ```bash
   eval $(minikube docker-env)
   docker build -t chat-service:v1 .
   ```
4. **Deploy**:
   ```bash
   kubectl apply -f k8s/db/
   kubectl apply -f k8s/msgs/
   kubectl apply -f k8s/service/
   ```

---

## 🧪 Testing

The project uses JUnit 5, Mockito, and Testcontainers.

- **Run all tests**: `mvn test`
- **Run specific test class**: `mvn test -Dtest=ChatMessageRestControllerTest`

---

## 📂 Project Structure

```
src/main/java/com/example/project/
├── clients/          # Feign clients for Google/AI APIs
├── config/           # Security, RabbitMQ, Feign configurations
├── controllers/      # REST Endpoints
├── dto/              # Data Transfer Objects
├── entity/           # JPA Entities (Chat, ChatMessage)
├── enums/            # Domain Enums (MessageStatus, Role)
├── filter/           # JWT Security Filters
├── interfaces/       # Service Interfaces
├── services/         # Business Logic Implementations
├── repository/       # Spring Data JPA Repositories
├── mappers/          # MapStruct Mappers
└── logs/             # AOP-based logging aspect
```

---

## 📝 License

This project is licensed under the [MIT License](LICENSE) (TODO: Verify license type).

---

## 🏗 TODOs

- [ ] Complete Apple Calendar integration.
- [ ] Implement full Redis caching for reminders.
- [ ] Add ELK stack for centralized logging.
- [ ] Finalize SMS provider integration.
