# Browser journey exposed a false citation

Date: 2026-12-04. Related to PRD FR-03 and Chapters 7–8. This record describes a local browser run using the committed demo DOCX, an isolated H2 test profile and Playwright. It is not a user study or a live AI-provider evaluation.

## Observation and correction

The first browser journey registered a user, created a course, uploaded the demo DOCX and asked two questions. “Unit Test kiểm tra phần nào của phần mềm?” received a relevant cited passage. “Kiểm thử trong y tế dùng thuốc nào?” incorrectly received `SUPPORTED` with the software-testing document as its source. The longer document used “dùng” in a different context, so the lexical rule counted a broad verb toward its overlap threshold.

I added the failing question to `GroundingEvaluationTests` and expanded the synthetic source sentence to include “dùng”. The focused test failed before the fix. A first attempt to ignore both “dùng” and “thử” made a valid software-testing question fail. The accepted change ignores only “dùng”, leaving the distinctive “thử” term available for short, valid questions. The focused source-selection tests and full backend suite passed; the browser journey then showed an insufficient-context response for the medical question.

This is a specific correction to a known false citation. It does not prove general semantic understanding or the PRD's 80% citation target. New out-of-scope wording and paraphrases can still expose lexical errors; the independent evaluation protocol remains in `docs/evaluation/MVP_MEASUREMENT_PROTOCOL.md`.

## Browser coverage

The automated journey now checks registration, course creation, DOCX upload and preview, supported and unsupported study questions, short-answer Quiz creation and scoring, saved attempt history, logout and protected-route redirect. A second narrow-viewport check covers profile access and logout. The local browser run passed with Chrome; the CI job is intended to repeat it with Chromium and PostgreSQL and retain a screenshot, report and trace if it fails.
