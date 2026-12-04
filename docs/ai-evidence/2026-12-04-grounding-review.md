# Grounded-answer false citation review

- Date: 2026-12-04
- Owner: repository maintainer with Codex assistance
- Tool: Codex
- Related requirement: PRD FR-03 and Chapter 8 test design
- Commits: `830061e` and `d89ba58`

## Prompt and proposal

The maintainer asked to continue resolving the grading findings and requested a revised score after each work round. The assistant proposed a repeatable check for source selection and insufficient-context behavior before changing the retrieval rule. This is a summary of the conversation, not an invented verbatim prompt.

## AI output checked against evidence

- An initial twelve-case evaluation found a false citation for a question about a medical testing process, even though the selected document only covered software unit testing.
- The assistant proposed requiring stronger lexical overlap. A first version made the existing Vietnamese-question/English-document core journey fail, so it was revised rather than accepting the first green-looking rule.
- The accepted implementation filters broad terms, requires two matching content terms and checks question coverage before returning `SUPPORTED`.
- The implementation name changed from `MockGroundedAnswerGenerator` to `LexicalGroundedAnswerGenerator` to describe what the current code actually does; historical chapter documents were left as snapshots.

## Verification and remaining human review

`GroundingEvaluationTests` passed all twelve curated cases, and the full backend suite passed 75 tests locally. The test fixture and limits are recorded in `docs/evaluation/GROUNDING_BASELINE.md`. This is a developer verification record; a separate group-member code review, live LLM review and evaluation on real course material have not been recorded. Do not present them as completed.
