# AI Quiz output review and correction

Date: 2026-12-04. Related to PRD FR-04 and the Chapter 6–8 workflow of generating, reviewing and testing AI output. This record describes a developer check with a simulated provider response; it is not evidence of a live provider call or group-member review.

## Request and proposed output

The product can ask a configured AI provider for one to five multiple-choice questions from selected document chunks. Before this change, the prompt asked the model to use only the context, but the server accepted any response with four distinct options and an answer matching one option. The output could therefore look valid while citing no evidence for its factual claim.

The revised prompt requests `sourceDocumentId` and `sourceQuote` for each generated question. It asks for a verbatim quote from the identified document that includes the answer. This prompt is a constraint, not a guarantee; provider output is checked by the server before reaching the preview.

## Human decision and implementation

- Reject the generated batch if a quote is missing, too short/long, absent from the selected document, or does not contain the answer text. Keep the four-option and duplicate-question checks.
- Show the quote beside each editable question in the draft review. On save, retain the quote and source document ID in the explanation so a learner can inspect the basis after taking the Quiz.
- If the reviewer edits the answer, block saving while it no longer appears in both the quoted source and the option list. A frontend regression test covers this correction path.
- Preserve manual review: a literal quote can be real yet unrelated to the question or can support a different interpretation. The app does not claim semantic verification.

## Verification

`AiQuizGenerationServiceTests` uses a simulated provider response over one known source chunk. It accepts a matching quote and rejects an invented quote or answer absent from the quote. `QuizPage.test.jsx` checks that the quote is visible before saving, remains in the saved explanation and blocks an edited answer without source support. The final full local run passed 80 backend and 56 frontend tests, with frontend lint and build passing. A Quiz API regression test also checks that duplicate submissions of the same question are rejected even if the first answer is empty.

A live provider call and review by another group member remain unrecorded. When a key is available, record the provider/model, document, raw draft, reviewed correction and outcome without committing the key or private source material.
