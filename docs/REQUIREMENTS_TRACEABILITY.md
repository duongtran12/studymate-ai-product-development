# StudyMate Requirements Traceability

Last reviewed: 2026-12-04

## Completion rule

A requirement is complete only when implementation, automated verification and a demo path all exist. “Complete with a demo dependency” means the product works locally but needs a configured external service before that optional path can be shown.

## MVP traceability

### FR-01 — Account and access control

- User stories: US-01, US-02.
- Implementation: registration, login, logout, Bearer session resolution, protected API boundaries, profile editing and secure password change with session invalidation.
- Verification: auth/profile service tests; core learning journey registers a user and uses the returned Bearer token.
- Status: **Complete for Bearer-token access**. The legacy `X-User-Id` fallback is disabled by default and enabled only by the isolated test profile; deployed environments must keep it disabled.

### FR-02 — Course document management

- User stories: US-03, US-04.
- Implementation: Course CRUD; PDF/DOCX upload, validation, extraction, status, preview, reprocessing, filtering and deletion; document chunks are persisted for retrieval.
- Verification: document API and service tests cover supported files, validation, extraction, ownership and deletion. The core journey uploads and ingests a DOCX.
- Status: **Complete**.

### FR-03 — Document-grounded question answering

- User stories: US-05.
- Implementation: source-scoped study sessions, persisted history, chunk retrieval, citations, insufficient-context response and optional OpenAI-compatible answer rewriting.
- Verification: study-session API/service tests and the core journey verify a supported answer from an uploaded document; no-source behavior is separately tested. A twelve-case curated source-selection evaluation exercises out-of-scope questions and expected document citations (`docs/evaluation/GROUNDING_BASELINE.md`).
- Status: **Complete for local lexical grounded retrieval**. A live LLM answer path is optional and requires configured provider credentials. The curated evaluation does not establish the PRD's 80% target on real material.

### FR-04 — Quiz-based revision

- User stories: US-06.
- Implementation: manual multiple-choice and short-answer Quiz creation, source document references, attempt persistence, scoring, detailed answer feedback, history, deletion, search and dashboard performance. Short answers use case-insensitive exact text comparison after trimming; semantic equivalents are not automatically accepted. AI Quiz generation supports multiple-choice size and difficulty controls when a provider is configured. Each generated answer requires a verbatim source quote in the chosen document and the draft exposes that quote for review.
- Verification: Quiz API tests cover creation, source ownership, both question types, scoring, feedback and history. The core journey creates a document-scoped Quiz and submits an attempt. AI draft unit tests reject invented source quotes and unsupported answers; a frontend test verifies that the quote is shown and retained when saving.
- Status: **Complete for manual multiple-choice and exact-match short-answer flows**. AI generation has a demo dependency because it requires an API key/provider. Quote validation checks literal presence, not semantic entailment; human review of generated questions remains required.

### FR-05 — Study-session continuity

- User stories: US-07.
- Implementation: create/list/open/delete study sessions, document scope and persisted conversation history.
- Verification: study-session API tests cover continuation, history, ownership and deletion.
- Status: **Complete**.

## Cross-cutting evidence

- UX: responsive React pages, design guardrails, document/Quiz filtering, dashboard recommendations and learning goals.
- Quality: 80 backend tests and 56 frontend tests, ESLint and production build passed locally on 2026-12-04 after the Quiz changes. Backend integration tests still use H2 compatibility mode.
- Automation: GitHub Actions runs backend tests, a PostgreSQL 17/Flyway migration and core API learning journey, and frontend test/lint/build on every push and Pull Request. All three jobs passed in runs `47290069146` and `47290464572`; the latter prints a 20-request API latency baseline.
- System journey: `CoreLearningJourneyIntegrationTests` exercises registration, upload, grounded study, Quiz creation and a scored attempt.

## Remaining items before final demonstration

1. Execute the browser manual checklists against a running local PostgreSQL environment and record Pass/Fail evidence; the successful PostgreSQL API journey in CI does not replace this step. Follow `docs/evaluation/MVP_MEASUREMENT_PROTOCOL.md` for the original numeric goals.
2. Complete the Figma import and clickable prototype when the external Starter-plan rate limit is available; the repository-side design source is ready, but the Figma artifact remains pending.
3. Configure `STUDYMATE_AI_ENABLED`, a compatible API key and model if AI quiz generation or answer rewriting must be demonstrated live. The manual document/Quiz path works without it.
4. Run the complete browser journey against local PostgreSQL for the final demo. The CI PostgreSQL job now verifies a core API journey; the broader automated integration suite still uses H2 compatibility mode.
5. Use `docs/quality/CURRENT_ACCEPTANCE_CHECKLIST.md` for current acceptance testing. Historical chapter documents are marked as snapshots of their respective development stages.

## Out of MVP scope

Third-party drive sync, public sharing, voice interaction, native mobile applications and advanced predictive analytics remain out of scope.
