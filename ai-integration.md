# Clearify – AI chat integration

## Scope

The existing floating chat now calls the Spring backend instead of returning canned answers. The backend adapts an OpenAI-compatible Chat Completions provider to a small SSE contract. Database retrieval, document ingestion, web search and generated institution cards are not part of this increment. New AI chats do not present the old seed procedures as retrieved recommendations.

The provider base URL, model ID and API compatibility must be confirmed from the hackathon portal. No request has been made with a real hackathon key, and no provider latency claim has been validated.

## Configuration

Copy `.env.example` to `.env` if it does not exist. Set these values only in the ignored local file:

```dotenv
CLEARIFY_AI_BASE_URL=https://YOUR-PROVIDER/v1
CLEARIFY_AI_API_KEY=YOUR-KEY
CLEARIFY_AI_MODEL=EXACT-MODEL-ID-FROM-PORTAL
CLEARIFY_AI_TIMEOUT_SECONDS=45
CLEARIFY_AI_MAX_TOKENS=700
```

Do not append `/chat/completions` to the base URL: the backend appends it. The provider must accept Bearer authentication, `messages`, `stream: true`, `max_tokens`, and SSE Chat Completions chunks. Reasoning tokens are not displayed. The adapter is not a guarantee that every provider implements this protocol.

### Docker Compose

```powershell
docker compose up --build
```

Compose injects the values into the backend only. Open http://localhost:8080/user/ask, submit a question and watch the floating chat. Recreate the backend after changing credentials. Nginx buffering is disabled for API streams.

### Local development without Docker

A root `.env` is NOT automatically loaded by Maven/Spring. Set the same variables in the backend IDE run configuration or PowerShell process environment, then start:

```powershell
mvn spring-boot:run
```

In another terminal, from `frontend`:

```powershell
npm start
```

Angular proxies `/api/**` to localhost:8080. Its dev server normally runs at localhost:4200. For a Compose backend exposed on 8081, change the dev proxy target accordingly.

## Endpoint

`POST /api/chat/stream`, JSON body:

```json
{
  "messages": [
    {"role": "user", "content": "Skončil som bakalárske štúdium. Čo ďalej?"}
  ],
  "context": "Optional name/category of the currently opened institution"
}
```

Only `user` and `assistant` roles are accepted from the client. Maximum 12 messages, 4000 characters per message, 2000 characters of context and 20000 characters overall. The frontend sends the initial question plus recent turns within its smaller context budget. Context is treated as untrusted navigation data, not an approved source.

Successful responses are `text/event-stream` with JSON data:

| Event | Data |
| --- | --- |
| `status` | `{"message":"Pripravujem odpoveď…"}` |
| `delta` | `{"text":"Next part of the answer"}` |
| `done` | `{"firstTokenMs":120,"totalMs":1400}` |
| `error` | `{"code":"timeout","message":"Safe user-facing description"}` |

Before a stream starts: 400 for invalid input, 503 for missing provider configuration, 429 when all four backend slots are occupied. After streaming starts, failures arrive as `error` events even though the HTTP status is 200. EOF alone is not completion. Truncated output is visibly marked incomplete.

## Responsiveness and boundaries

- One model call per message, no autonomous loops or retries.
- Four concurrent backend calls; five-second connection timeout and a configurable overall deadline (2–90 seconds).
- Default output budget 700 tokens; configurable between 64 and 1500.
- Cancellation aborts the browser request. Server disconnect callbacks close the upstream response; an absolute deadline also bounds remaining work. UI minimization does not cancel generation.
- First content token and total time are recorded in backend logs and the frontend store. Provider reasoning time counts toward first-token latency.
- Chat history remains in existing browser local storage; no database or authentication is added.
- No current web facts are claimed: the system prompt explicitly states that retrieval is unavailable.
- This is a local hackathon integration. Existing frontend role switching is not backend authentication; do not expose the paid endpoint publicly without server-side access control and per-user limits.

## Verification

```powershell
mvn test
cd frontend
npm test
npm run build
```

Integration tests use a local HTTP provider with a fake key. They exercise streaming, hidden reasoning, credentials isolation, input validation, upstream errors, truncated output and a stalled-body deadline. Frontend tests exercise UTF-8 chunk boundaries, terminal events, persistence, errors and duplicate-send prevention. They do not contact the hackathon service.

## Next increment

Confirm provider compatibility and measure a real request with a locally configured key. Then add retrieval tools in order: database adapter (later), institution sources/documents, web search. Attach actual source metadata before allowing sourced factual recommendations. Do not treat model memory as a replacement for retrieval.
