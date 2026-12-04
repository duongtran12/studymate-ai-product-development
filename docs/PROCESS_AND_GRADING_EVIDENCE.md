# StudyMate: process and grading evidence

Updated: 2026-12-04. This page is a navigation aid for a reviewer reading the repository history. It links existing commits to the course syllabus; it does not claim that each chapter requires a particular number of commits or that a commit alone proves human review.

## How to read the evidence

The course rubric evaluates (1) AI tool and prompt use, 30%; (2) requirements, design, verification and improvement of AI output, 35%; and (3) a working product, report, individual responsibility and teamwork, 35%. The syllabus chapters describe learning topics, not a mandatory commit quota. The strongest evidence is a chain from requirement to prompt, AI proposal, human decision, diff, test and demo.

The original brief is `CNTT2025 - Special Topics in AI Product Development.docx`, supplied separately by the course. The current product scope is in `docs/REQUIREMENTS_TRACEABILITY.md`; the current browser acceptance procedure is `docs/quality/CURRENT_ACCEPTANCE_CHECKLIST.md`. Older chapter files are historical snapshots and should be read with their dates.

## Chapter trail in Git history

| Chapter | Existing evidence and representative commits | What still needs an honest explanation |
| --- | --- | --- |
| 1. AI in software development | AI usage policy `5961818`, risk register `86a0c27`, evidence-log template `ab7ff46`. | These describe safe practice; they are not proof that every later AI suggestion was checked. |
| 2. Prompt engineering | Grounded-answer prompt library `a9845fe`, later code-generation patterns `49b8017`, prompt examples in `docs/ai-evidence/`. | Version-by-version prompt experiments and comparisons are sparse. Do not claim a measured prompt optimization campaign. |
| 3. Product discovery and requirements | PRD `727c9f4`, personas `4b9ce06`, user stories and acceptance criteria `654a552`, traceability `d5dd1bb`. | PRD success targets are goals until measured; the current implementation differs from some early technical aspirations. |
| 4. AI product design | User flows `5ea8006`, wireframes `a9b5ef1`, prototype walkthrough `d0b56e2`, design review `27dd126`; UI implementation appears in PR #4 and #5. | Figma is a draft file without a linked clickable prototype; no OpenDesign export is claimed. The syllabus itself does not require those named tools. |
| 5. Software architecture | Architecture `70097b8`, database design `7c73c7d`, Flyway setup `5dc6ada`, Course API `7ff5263`, grounded-chat API contract `8e0434c`. | The architecture document is a Chapter 5 snapshot, not a current deployment diagram. |
| 6. AI programming | Pair-programming workflow `2d31ea9`, resolver and error handling `6d874f9` and `511d477`, frontend work in PR #12, generator extraction and debugging review in PR #13. | `docs/ai-evidence/` contains selected examples, not a prompt/output/review log for every material commit. |
| 7. AI-assisted refactoring and review | Quality baseline `3a82975`, ownership refactor `0e44bd6`, upload validation `68cd45f`, frontend quality in PR #15–16, review evidence in PR #17. | Historical review notes refer to the then-current prototype and should not be read as current feature claims. |
| 8. AI-assisted testing | Test plan `f667a72`, backend unit tests `504d508` and following commits, frontend tests in PR #19, integration evidence in PR #20, core journey `627ad75`, CI `a70c4be`, PostgreSQL smoke test `a4e0900`, PostgreSQL API journey `414d6ee`, latency sample `5ca85ae`, grounding regression `752e8af`, browser journey `359082f` and mobile navigation regression `fb194ed`. | The broad integration suite uses H2 compatibility mode. A representative browser journey runs on PostgreSQL in CI; the full manual acceptance checklist remains open. |
| 9. Technical documentation and handoff | Project overview `790250a`, demo kit `0ebe1de`, README rewrite `7e1d467`, short demo clips `d4b43b4`, current acceptance checklist `559f49a`. | A final presentation/report artifact has not been located in this repository; it may be maintained separately. |

## Contributions and reviews

The main history includes commits from three contributor emails and merged Pull Requests from the member branches. Commit counts, changed lines and PR numbers are imperfect proxies for effort. For individual assessment, each member should identify their own requirements, prompts, decisions, review comments, tests and demonstrations. See the PR history rather than treating the author of a merge commit as the author of all code inside it.

## Evidence that can be shown now

- Selected AI-assisted reviews include `docs/ai-evidence/2026-10-01-course-edit-delete.md`, `docs/ai-evidence/2026-10-03-grounded-answer-debug-review.md` and the authentication audit follow-up dated 2026-12-04.
- A 2026-12-04 grounding review records a discovered false citation, a first fix that broke the bilingual journey, the accepted correction and a twelve-case evaluation in `docs/evaluation/GROUNDING_BASELINE.md`. The later browser review in `docs/ai-evidence/2026-12-04-browser-grounding-review.md` records a second false citation from the full DOCX, the failing regression case and a narrower correction. The fixture now has thirteen cases.
- Quiz scope was corrected in `7d34db0`: manual short-answer creation and exact-match grading now work alongside multiple choice. Commit `64fa05c` requires AI Quiz drafts to carry an exact source quote containing the answer; the review screen exposes and retains it. The simulated-provider review and its limits are in `docs/ai-evidence/2026-12-04-quiz-output-review.md`; a live AI review remains pending.
- PostgreSQL CI runs `47290069146` and `47290464572` passed a core API learning journey, including DOCX ingestion, source-scoped Q&A, an insufficient-context response, a short-answer Quiz and persistence. The latter logs an API-only latency sample. The measurement protocol in `docs/evaluation/MVP_MEASUREMENT_PROTOCOL.md` defines what remains before claiming PRD targets.
- [CI run 47315133958](https://github.com/duongtran12/studymate-ai-product-development/actions/runs/47315133958) passed backend tests, PostgreSQL migration/API checks, frontend checks and the two browser journeys against PostgreSQL 17. The automated browser checks cover the representative desktop learning path and mobile profile/logout, not every manual acceptance action.
- The current authentication fix is `459e165`: it rejects a forged identity header by default, requires a Bearer session outside isolated tests, and includes backend and frontend regression tests.
- On 2026-12-04, the latest local full suites passed 80 backend and 56 frontend tests, with frontend lint and build passing. Two local browser checks passed. The CI browser job exercises a representative learning journey on PostgreSQL; that does not replace the full manual acceptance run.
- The README links four short demonstration clips and a complete local demo video. The video covers the manual Quiz path; it does not demonstrate live AI Quiz generation.

## Open claims to verify before defense

1. Run the remaining current acceptance checklist rows with PostgreSQL and attach genuine Pass/Fail evidence. Do not fill results from memory, the video or the narrower browser automation.
2. If demonstrating optional AI, configure a provider, test the generated output against source material, and record both a successful and a rejected/failed case without exposing the API key.
3. Measure the PRD's citation-accuracy, response-time and unaided-use targets before citing percentages as achieved results. Explain that short-answer grading uses exact text matching and semantic retrieval remains outside the implemented scope.
4. Link a real Figma clickable prototype or OpenDesign export if the group decides to claim those tools were used; otherwise present the repository wireframes and React prototype accurately.
5. Add the final report and presentation reference, including each member's contribution and what was changed after AI review.
