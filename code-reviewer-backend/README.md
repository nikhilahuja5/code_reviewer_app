# Code Reviewer App — Backend

An AI-powered code review backend built with Spring Boot and Google Gemini. Accepts code in any programming language, retrieves the most relevant coding standards using RAG (Retrieval Augmented Generation), and returns a structured review powered by Gemini 2.5 Flash.

---

## How It Works

### Standard Review Flow
```
POST /api/review  { code, language }
        │
        ▼
  Embed the code           ← Gemini Embedding API (gemini-embedding-2)
        │
        ▼
  Find top 3 matching      ← Cosine similarity against embedded
  coding standards            coding-standards.txt chunks
        │
        ▼
  Build prompt with        ← Injects only the relevant standards
  retrieved standards
        │
        ▼
  Call Gemini 2.5 Flash    ← Generates structured review
        │
        ▼
  Return review to client
```

### RAG — Why It Exists
Without RAG, Gemini reviews code using only its general training knowledge. With RAG, Gemini is given the specific coding standards that are most relevant to the submitted code — identified by semantic similarity — and reviews against those. This produces targeted, project-aware feedback rather than generic advice.

### Startup Indexing
On every application startup, `StandardsLoader` reads `coding-standards.txt`, splits it into individual standards, embeds each one via the Gemini Embedding API, and stores the vectors in an in-memory store. This indexing runs once and takes a few seconds depending on the number of standards.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Framework | Spring Boot 4.0.3 + WebFlux (reactive) |
| Language | Java 17 |
| HTTP Client | Spring WebClient (non-blocking) |
| AI Model | Google Gemini 2.5 Flash (`generateContent`) |
| Embedding Model | Google Gemini Embedding 2 (`embedContent`) |
| Boilerplate | Lombok |
| Validation | Spring Boot Starter Validation (`@Valid`, `@NotBlank`) |
| Build | Maven |

---

## Features

- **Language-agnostic code review** — works with Java, Python, JavaScript, Go, and any other language
- **RAG-powered standards** — retrieves only the most relevant standards for each review using cosine similarity on vector embeddings
- **Language mismatch detection** — Gemini verifies the submitted code matches the declared language before reviewing
- **Structured error responses** — all errors return JSON with appropriate HTTP status codes (400, 500, 502)
- **Input validation** — rejects blank or missing code before hitting any external API
- **Logging** — INFO/WARN/ERROR logs at every key step for full observability

---

## Project Structure

```
src/main/java/com/code_reviewer/demo/
│
├── controller/
│   └── CodeReviewController.java       # POST /api/review endpoint
│
├── service/
│   ├── CodeReviewService.java          # Orchestrates RAG + Gemini review flow
│   ├── EmbeddingService.java           # Text → vector via Gemini Embedding API
│   ├── InMemoryVectorStore.java        # Stores standard embeddings, cosine similarity search
│   └── StandardsLoader.java           # Embeds coding-standards.txt at startup (@PostConstruct)
│
├── dto/
│   ├── ReviewRequest.java              # { code, language }
│   ├── ReviewResponse.java             # { review }
│   └── EmbeddingResponse.java         # Gemini embedding response shape
│
├── model/
│   └── StandardDocument.java          # { text, List<Double> embeddings }
│
├── configuration/
│   ├── WebClientConfig.java           # WebClient bean (base URL, headers)
│   └── CorsConfig.java               # CORS for Angular frontend (localhost:4200)
│
├── exception/
│   └── GlobalException.java          # @RestControllerAdvice — maps exceptions to HTTP responses
│
└── DemoApplication.java              # Entry point

src/main/resources/
├── coding-standards.txt              # Language-agnostic standards used for RAG
├── application.properties            # App config (references env variables for API key)
└── application-local.properties.example  # Template for local development
```

---

## API

### `POST /api/review`

**Request Body**
```json
{
  "code": "def process(data):\n    x = data * 5000\n    print(x)\n    return x",
  "language": "Python"
}
```

| Field | Required | Description |
|---|---|---|
| `code` | Yes | The source code to review. Must not be blank. |
| `language` | No | Programming language of the code. Defaults to auto-detect. |

**Response — 200 OK**
```json
{
  "review": "### 1) What is wrong in the code\n- Magic number `5000`..."
}
```

**Response — 400 Bad Request** (blank code)
```json
{
  "errors": {
    "code": "code must not be empty"
  }
}
```

**Response — 502 Bad Gateway** (Gemini API failure)
```json
{
  "error": "AI model is temporarily unavailable."
}
```

---

## Setup

### Prerequisites
- Java 17+
- Maven 3.8+
- A [Google AI Studio](https://aistudio.google.com) API key with access to:
  - `gemini-2.5-flash` (generateContent)
  - `gemini-embedding-2` (embedContent)

### Configuration

Copy the example properties file and add your API key:

```bash
cp src/main/resources/application-local.properties.example \
   src/main/resources/application-local.properties
```

Edit `application-local.properties`:
```properties
code-review-service.api.key=your-api-key-here
```

The `application-local.properties` file is excluded from version control via `.gitignore`.

Alternatively, set an environment variable:
```bash
export GEMINI_API_KEY=your-api-key-here
```

### Run

```bash
mvn spring-boot:run
```

The server starts on `http://localhost:8080`.

Watch for the startup log lines confirming standards are indexed:
```
INFO  StandardsLoader - Loading coding standards into vector store...
INFO  StandardsLoader - Embedded standard: Every function or method should have a single...
INFO  StandardsLoader - Finished loading standards into vector store
```

### Test with curl

```bash
curl -X POST http://localhost:8080/api/review \
  -H "Content-Type: application/json" \
  -d '{
    "code": "def process(data):\n    x = data * 5000\n    print(x)\n    return x",
    "language": "Python"
  }'
```

---

## Adding or Editing Coding Standards

Open `src/main/resources/coding-standards.txt`. Each standard is a plain-English paragraph separated by a blank line. No section headers or special formatting is needed — each paragraph becomes one embedded chunk in the vector store.

```
Every function or method should have a single, clearly defined responsibility...

Use descriptive, meaningful names for all variables, functions, and classes...

Never hardcode secrets, API keys, or credentials anywhere in source code...
```

Restart the application after editing the file — the standards are re-indexed on every startup.

---

## Frontend

This backend is designed to work with an Angular frontend running on `http://localhost:4200`. CORS is configured for that origin in `CorsConfig.java`.