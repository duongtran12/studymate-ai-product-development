# Current StudyMate Acceptance Checklist

Updated: 2026-12-04. This checklist describes the current application. Chapter 7 and Chapter 8 checklists remain in the repository as historical records of those stages.

## Automated verification recorded on 2026-12-04

- Commit under test: `459e165` (authentication boundary and current UI flow).
- Backend: `./mvnw.cmd test -q` passed; 74 tests, 0 failures, 0 errors, 0 skipped. Tests use H2 in PostgreSQL compatibility mode.
- Frontend: `pnpm --dir frontend test` passed; 53 tests across 9 files.
- `pnpm --dir frontend run lint` and `pnpm --dir frontend run build` passed.
- `python -m py_compile scripts/seed_demo_library.py` and `git diff --check` passed.
- GitHub Actions run [47265807608](https://github.com/duongtran12/studymate-ai-product-development/actions/runs/47265807608) passed all three jobs after commit `a4e0900`: Backend tests, Frontend quality and a Spring Boot/Flyway smoke test on PostgreSQL 17.
- A later local backend run passed 75 tests after the default retrieval guard and twelve-case source-selection check. The fixture and its limits are in `docs/evaluation/GROUNDING_BASELINE.md`.
- After the Quiz update, the full local suite passed 80 backend tests and 56 frontend tests; frontend lint and production build passed. The new AI draft tests use a simulated provider response, not a live API key.
- GitHub Actions [run 47290069146](https://github.com/duongtran12/studymate-ai-product-development/actions/runs/47290069146) passed the PostgreSQL 17 migration and API learning journey (registration, DOCX upload, sourced and out-of-scope Q&A, short-answer Quiz and persisted attempt). [Run 47290464572](https://github.com/duongtran12/studymate-ai-product-development/actions/runs/47290464572) passed the same journey with a 20-request API latency sample printed to the job log. The sample repeats one question and does not measure browser or external AI latency.
- The later 13-case source-selection fixture passed after a browser run exposed a second false citation. The local Chrome browser journey passed two checks: a desktop learning flow and mobile profile/logout access. The full local backend suite passed 80 tests and frontend checks passed 56 tests, lint and build.
- GitHub Actions [run 47315133958](https://github.com/duongtran12/studymate-ai-product-development/actions/runs/47315133958) passed all four jobs at commit `fb194ed`, including the desktop/mobile browser journey on PostgreSQL 17.
- The later full local backend suite passed 91 tests after upload rollback and interrupted-stream cleanup changes. [CI run 47372308831](https://github.com/duongtran12/studymate-ai-product-development/actions/runs/47372308831) passed all four jobs, including a PostgreSQL 17 file-lifecycle check for cleanup retry and rolled-back upload.

The automated browser journey also runs against PostgreSQL 17 in CI. It covers a representative desktop learning path and mobile account navigation, not every manual row below. Docker Desktop was unavailable during this local verification, so the manual rows remain unmarked. Use `docs/evaluation/MVP_MEASUREMENT_PROTOCOL.md` for the PRD numeric targets.

## Manual run record

| Field | Fill in after execution |
| --- | --- |
| Tester and date | |
| Git commit | |
| Browser and version | |
| Backend profile and PostgreSQL version | |
| Demo account | |
| Test PDF/DOCX file | |
| Evidence location | |

Use a disposable account and course. Mark each row Pass or Fail only after performing it against a running frontend, Spring Boot API and PostgreSQL database. Record a screenshot, API response or issue/commit reference for failures.

| Step | Action and expected result | Result and evidence |
| --- | --- | --- |
| 1. Authentication | Open a protected URL without a session; the browser goes to login. Register or log in, refresh, then log out. Protected APIs reject a request without a valid Bearer token. | ☐ Pass ☐ Fail — |
| 2. Ownership | Create a course as account A. Sign in as account B and try to read or change A's course and document IDs. Access is rejected without revealing A's data. A request carrying only `X-User-Id: A` is rejected outside the test profile. | ☐ Pass ☐ Fail — |
| 3. Course | Create, edit, open and delete a course. Check validation for an empty name and verify changes survive refresh. | ☐ Pass ☐ Fail — |
| 4. Document | Upload a text-based PDF and DOCX to the correct course. Check extraction preview, ready/error status, search/filter, reprocessing and deletion. Reject an unsupported or oversized file without persisted metadata. | ☐ Pass ☐ Fail — |
| 5. Study session | Create a session scoped to a ready document. Ask a supported question; inspect the citation and reload the history. Ask an out-of-scope question; check that the application states insufficient evidence. | ☐ Pass ☐ Fail — |
| 6. Manual Quiz | Create a document-linked multiple-choice Quiz and a short-answer Quiz. Submit wrong and correct answers, inspect explanations and sources, retry, then inspect attempt history and dashboard progress. Check that a semantically similar but differently worded short answer is marked wrong under the current exact-match rule. | ☐ Pass ☐ Fail — |
| 7. Profile | Update the display name and change the password. Confirm the old session is invalidated and the new password works. | ☐ Pass ☐ Fail — |
| 8. Optional AI | If a provider key and model are configured, generate a Quiz draft, inspect the exact source quote and answer for every question, edit if needed, then save. Also test provider failure and an invalid quote response. Mark N/A when no provider is configured; do not claim this was demonstrated by the existing video. | ☐ Pass ☐ Fail ☐ N/A — |
| 9. Responsive use | Repeat the essential course, document, session and Quiz actions at a narrow viewport. Check labels, focus, overflow and error messages. | ☐ Pass ☐ Fail — |

## Honest scope notes

- Default document Q&A uses conservative lexical chunk overlap and returns source excerpts; optional AI can rewrite an answer from those excerpts. The thirteen-case check is not a semantic vector-search benchmark or proof of the PRD accuracy target.
- AI-generated Quiz questions are validated for shape and an exact quote containing the answer from the selected source document. This cannot prove the quote entails the full question or explanation; factual support still requires human inspection. The existing video demonstrates the manual Quiz path, not live AI generation.
- Manual Quiz supports multiple-choice and short-answer questions. Short answers are scored by trimmed, case-insensitive exact text, so equivalent phrasing can be marked wrong.
- The PRD's 80% citation accuracy, response-time and 90% unaided-flow targets are goals until a measured evaluation record is added.
- The Figma clickable prototype and OpenDesign export are not represented as complete artifacts in this repository.
