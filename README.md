# Document Processor API

A backend REST API that asynchronously processes text documents using AI. Clients submit a document and job type, receive a job ID immediately, and poll for results as the system processes them in the background.

Built with Spring Boot, PostgreSQL, and the Anthropic Claude API.

---

## Architecture

```
Client
  │
  ▼
JobController          (REST layer — handles HTTP requests/responses)
  │
  ▼
JobService             (business logic — creates and retrieves jobs)
  │
  ▼
JobRepository          (data layer — reads and writes to PostgreSQL)
  │
  ▼
PostgreSQL             (persists all jobs and their results)

JobWorker              (background scheduler — polls every 5s for PENDING jobs)
  │
  ▼
JobProcessor           (async executor — processes each job on its own thread)
  │
  ▼
ClaudeService          (calls Anthropic API with job-type-specific prompts)
```

When a job is submitted it is saved immediately as `PENDING` and the client receives a job ID. A background worker polls the database every 5 seconds, picks up pending jobs, and dispatches each one to a thread pool via `@Async`. Each job calls the Claude API and writes the result back to the database as `COMPLETED` or `FAILED`.

---

## Tech Stack

- **Java 21** + **Spring Boot 3.4**
- **Spring Data JPA** + **Hibernate** — ORM for PostgreSQL
- **PostgreSQL 15** — job persistence
- **Docker** + **Docker Compose** — containerized deployment
- **Anthropic Claude API** — AI document processing
- **Lombok** — reduces boilerplate
- **Spring Scheduler + @Async** — background job processing on a thread pool

---

## Getting Started

### Prerequisites
- Docker Desktop
- Java 21
- Maven

### Setup

1. Clone the repository
```bash
git clone https://github.com/yourusername/document-processor.git
cd document-processor
```

2. Copy the example properties file and add your Anthropic API key
```bash
cp src/main/resources/application.properties.example src/main/resources/application.properties
```

3. Build the jar
```bash
./mvnw clean package -DskipTests
```

4. Set your Anthropic API key and start everything
```bash
export ANTHROPIC_API_KEY=your-api-key-here
docker compose up --build
```

The API will be available at `http://localhost:8080`.

---

## API Reference

### Submit a job
```bash
POST /jobs
Content-Type: application/json

{
  "type": "SUMMARIZE",
  "inputText": "Your document text here..."
}
```

**Job types:**
| Type | Description |
|---|---|
| `SUMMARIZE` | Returns a 2-3 sentence summary |
| `SENTIMENT` | Returns POSITIVE, NEGATIVE, or NEUTRAL with explanation |
| `KEYWORD_EXTRACT` | Returns top 5 keywords as a comma-separated list |

**Response:**
```json
{
  "id": "2d9251b7-574e-4325-b4d0-2da25d0eab2a",
  "type": "SUMMARIZE",
  "inputText": "Your document text here...",
  "status": "PENDING",
  "result": null,
  "createdAt": "2026-03-24T20:18:52.986501",
  "updatedAt": "2026-03-24T20:18:52.986501"
}
```

---

### Get a job by ID
```bash
GET /jobs/{id}
```

**Response:**
```json
{
  "id": "2d9251b7-574e-4325-b4d0-2da25d0eab2a",
  "type": "SUMMARIZE",
  "inputText": "Your document text here...",
  "status": "COMPLETED",
  "result": "This document discusses...",
  "createdAt": "2026-03-24T20:18:52.986501",
  "updatedAt": "2026-03-24T20:18:57.354593"
}
```

---

### List jobs
```bash
GET /jobs
GET /jobs?status=PENDING
GET /jobs?status=COMPLETED
GET /jobs?status=FAILED
```

---

## Job Lifecycle

```
PENDING → RUNNING → COMPLETED
                  → FAILED
```

Jobs transition from `PENDING` to `RUNNING` when the worker picks them up, then to `COMPLETED` or `FAILED` depending on whether the Claude API call succeeds.

---

## Design Decisions

**Why async job processing instead of synchronous?**

Calling an external AI API can take 1-5 seconds. If we processed synchronously the HTTP request would block until Claude responded, which doesn't scale and gives users a poor experience. Instead we return a job ID immediately and let clients poll for results. This is the standard pattern used by systems like Stripe (payment processing) and AWS (long-running operations).

**Why separate `JobWorker` and `JobProcessor`?**

Spring implements `@Async` using a proxy — it only works when a method is called from outside the class. If `JobWorker` called its own async method internally, Spring's proxy would be bypassed and jobs would process sequentially on the scheduler thread. Separating the concerns into two classes ensures each job gets dispatched to a thread pool thread, enabling true concurrent processing.

**Why PostgreSQL instead of an in-memory queue?**

Using the database as a queue means jobs survive application restarts. If the app crashes mid-processing, jobs remain in `PENDING` or `RUNNING` state and can be retried on the next startup. An in-memory queue like Redis would be faster but loses all state on restart.

**Known limitation: race condition at scale**

The current worker queries all `PENDING` jobs and processes them. If multiple instances of this app ran simultaneously, two workers could claim the same job and process it twice. The fix would be to use `SELECT FOR UPDATE SKIP LOCKED` — a PostgreSQL feature that atomically claims a row so no other worker can grab it. This is a deliberate tradeoff kept out of scope for this implementation.

---

## Project Structure

```
src/main/java/com/documentprocessor/document_processor/
├── DocumentProcessorApplication.java   # entry point
├── controller/
│   └── JobController.java              # REST endpoints
├── model/
│   └── Job.java                        # JPA entity + JobStatus enum
├── repository/
│   └── JobRepository.java              # database access
└── service/
    ├── JobService.java                 # job creation and retrieval
    ├── JobWorker.java                  # scheduled polling
    ├── JobProcessor.java               # async job execution
    └── ClaudeService.java              # Anthropic API integration
```