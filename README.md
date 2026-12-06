# AI Resume Platform

An event-driven resume analysis platform that compares a candidate's PDF resume against a job description and produces an ATS-style match score, missing skills, architectural feedback, and tailored interview questions.

## Highlights

- Upload PDF resumes and submit a target job description
- Extract resume text with Apache PDFBox
- Process evaluations asynchronously with Apache Kafka
- Generate structured AI feedback through Spring AI and Gemini-compatible OpenAI APIs
- Persist evaluation state and results in MySQL
- Poll results from a React interface
- Retry failed AI work and route exhausted requests to a dead-letter topic

## Architecture

```mermaid
flowchart LR
    UI[React + Vite UI] -->|Upload PDF and JD| Gateway[Spring Boot Gateway :8080]
    Gateway -->|PENDING record| MySQL[(MySQL 8)]
    Gateway -->|resume-eval-requests| Kafka[(Apache Kafka)]
    Kafka --> Worker[Spring AI Worker :8081]
    Worker -->|Gemini-compatible API| AI[AI Model]
    Worker -->|resume-eval-results| Kafka
    Kafka --> Gateway
    Gateway -->|COMPLETED or FAILED| MySQL
    UI -->|Poll correlation ID| Gateway
```

## Project Structure

```text
.
├── 1-candidate-gateway-service/  # REST gateway, PDF parsing, MySQL, Kafka producer/consumer
├── 2-ai-evaluator-worker/        # Spring AI worker, model prompts, Kafka retry/DLT handling
├── 3-resume-ui/                  # React and Vite interface
└── docker-compose.yml            # MySQL and Kafka infrastructure
```

## Technology Stack

| Area | Technology |
|---|---|
| Frontend | React 18, Vite 5 |
| Backend | Java 17, Spring Boot 3.4 |
| AI | Spring AI 1.0, OpenAI-compatible Gemini API |
| Messaging | Apache Kafka |
| Database | MySQL 8, Spring Data JPA |
| PDF processing | Apache PDFBox 3 |
| Infrastructure | Docker Compose |

## Prerequisites

- Java 17
- Maven 3.9+
- Node.js 18+
- Docker Desktop or Docker Engine with Compose
- A Gemini API key

## Quick Start

### 1. Start infrastructure

From the project root:

```bash
docker compose up -d
```

This starts MySQL on `3306` and Kafka on `9092`.

### 2. Configure environment variables

Set the AI credential in the terminal used to start the worker:

```bash
export GEMINI_API_KEY="your-api-key"
```

The gateway uses these MySQL defaults:

```text
MYSQL_USER=root
MYSQL_PASSWORD=rootpassword
```

Override them when starting the gateway if you use different credentials:

```bash
export MYSQL_USER="root"
export MYSQL_PASSWORD="rootpassword"
```

### 3. Start the gateway

```bash
cd 1-candidate-gateway-service
mvn spring-boot:run
```

The gateway is available at `http://localhost:8080`.

### 4. Start the AI evaluator worker

Open another terminal:

```bash
cd 2-ai-evaluator-worker
mvn spring-boot:run
```

The worker listens on `http://localhost:8081`.

### 5. Start the UI

Open another terminal:

```bash
cd 3-resume-ui
npm install
npm run dev
```

Open `http://localhost:5173`.

## API

### Upload and evaluate a resume

```http
POST /api/v1/resumes/upload
Content-Type: multipart/form-data
```

| Form field | Description |
|---|---|
| `file` | Resume PDF, with a 10 MB maximum |
| `jobDescription` | Target job description |

Example:

```bash
curl -X POST http://localhost:8080/api/v1/resumes/upload \
  -F "file=@resume.pdf" \
  -F "jobDescription=Senior Java engineer with Kafka, Spring Boot, and AWS experience"
```

Response:

```json
{
  "correlationId": "uuid",
  "status": "PENDING",
  "message": "Resume queued in Kafka for asynchronous AI evaluation"
}
```

### Get evaluation status

```http
GET /api/v1/resumes/status/{correlationId}
```

Possible statuses:

- `PENDING`: Evaluation has been queued
- `COMPLETED`: AI evaluation is available
- `FAILED`: AI processing failed after retries

## Kafka Topics

| Topic | Purpose |
|---|---|
| `resume-eval-requests` | Gateway sends resume text and job description |
| `resume-eval-results` | Worker sends completed or failed evaluation |

The worker retries processing three times with exponential backoff. Exhausted requests are sent to the dead-letter topic and produce a `FAILED` result.

## Configuration

Key application settings:

| Setting | Location | Default |
|---|---|---|
| Gateway port | `1-candidate-gateway-service/application.yml` | `8080` |
| Worker port | `2-ai-evaluator-worker/application.yml` | `8081` |
| UI port | `3-resume-ui/vite.config.js` | `5173` |
| Gemini API key | `GEMINI_API_KEY` environment variable | Required |
| MySQL password | `MYSQL_PASSWORD` environment variable | `rootpassword` |
| Kafka | Both application YAML files | `localhost:9092` |

## Build Commands

```bash
# Backend services
mvn -f 1-candidate-gateway-service/pom.xml test
mvn -f 2-ai-evaluator-worker/pom.xml test

# Frontend
cd 3-resume-ui
npm run build
```

## Stop the Infrastructure

```bash
docker compose down
```

To remove the persisted MySQL volume:

```bash
docker compose down -v
```
