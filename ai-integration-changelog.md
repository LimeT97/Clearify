# AI integration changelog

## 2026-11-29 – Streaming chat adapter (Uncommitted)

### Change and reason

Replaced fixed responses in `MvpStore.send` with the backend's `POST /api/chat/stream`.
The current floating chat and results view consume model output incrementally, retain
browser history and branch navigation context, show errors, and support cancellation.
New AI conversations do not reuse keyword-selected seed procedures as search results.

Added the server-only provider adapter, bounded history/output, four concurrent slots,
overall timeout, sanitized errors and time-to-first-content metrics. Disabled Nginx
stream buffering and wired Compose environment variables. The provider is configurable
because the hackathon's exact model ID and protocol are not yet confirmed.

Removed concatenated scaffold variants from frontend entry points and JSON configuration.
Kept the existing Angular 21 application and dependency lockfile. Without this repair,
duplicate JSON documents and component declarations prevented a valid build.

### Boundaries

No database, live web retrieval, business authentication or external changes were added.
No real API key was read or saved. No live provider request or real latency benchmark
was performed. Full retrieval and institution recommendations remain a later increment.

### Verification

Backend integration tests exercise a local provider, content streaming, private reasoning
filtering, safe provider errors, request validation, truncation and a stalled-body timeout.
Frontend tests cover chunked UTF-8/SSE, termination, persistence, errors, duplicate sends,
cancellation and the existing reviews/catalog functionality. Exact final check results
are appended after execution.

### Recovery

Changes are uncommitted. Restore only this increment's files or reverse its diff, preserving
unrelated work. Do not revert the entire checkout. Remove `CLEARIFY_AI_*` from the backend
environment to disable AI access; recreate the backend container after changes. This does
not delete browser chats. No database migration or external rollback is needed.

### Related files

- [Integration/setup guide](ai-integration.md)
- [Backend adapter](src/main/java/tuke/sk/clearify/chat/AiChatService.java)
- [Frontend transport](frontend/src/app/services/chat.client.ts)
- [Frontend store](frontend/src/app/services/mvp.store.ts)

### Final check results

- Maven: 10 tests passed (8 chat integration cases and 2 application smoke cases).
- Frontend: 21 tests passed.
- Angular production build passed without warnings.
- Git diff whitespace check passed.
- Live hackathon API and browser visual inspection were not performed.

