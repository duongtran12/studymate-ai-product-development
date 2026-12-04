# Authentication identity boundary: retrospective AI-assisted fix

- Date: 2026-12-04
- Owner: repository maintainer with Codex assistance
- Related requirement: PRD FR-01, cross-account access protection
- Tool: Codex
- Prompt record: the maintainer asked for a repo/syllabus grading review, then authorized fixing the identified issues while preserving every existing commit. This is a summary of the conversation, not a reconstructed verbatim prompt.
- Related commit: `459e165` (`fix(auth): require session token outside isolated tests`)

## Finding and proposal

During the grading review, the assistant found that `ApiSecurityConfiguration` permitted `/api/**` and `CurrentUserIdResolver` accepted a caller-supplied `X-User-Id` whenever no Bearer token was present. The older frontend and demo seed script used this fallback. A caller who knew another user's numeric ID could therefore present that ID as their own; the fallback was not restricted to the local `dev` profile.

The proposed correction was to require a valid session token by default, retain the legacy header only in the explicitly configured test profile, remove the frontend fallback, make protected routes send users to login, and make the demo seed script authenticate as the demo user. Existing chapter records were kept rather than rewritten.

## Review and verification actually performed

- Source review confirmed the resolver, API security configuration, frontend API client and seed script behavior before editing.
- Added `CurrentUserIdResolverTests` for default rejection and explicit test-only compatibility, and `apiClient.test.js` for frontend request headers.
- Ran `./mvnw.cmd test -q`: 74 tests, 0 failures, 0 errors, 0 skipped. The tests use H2 compatibility mode.
- Ran `pnpm --dir frontend test`, lint and build: 53 tests across 9 files passed; lint and build passed.
- Ran Python syntax compilation for the demo seed script and `git diff --check`.
- Pushed commit `459e165` to `main` without changing or deleting earlier commits.

## Remaining review

The repository maintainer and other group members have not yet recorded a separate human code-review approval for this commit. A browser/PostgreSQL demonstration of the updated login and seed flow is also pending because Docker Desktop was not running in this verification session. Do not present either as completed.
