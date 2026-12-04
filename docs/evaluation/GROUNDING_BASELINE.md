# Document Q&A grounding evaluation

Run date: 2026-12-04. This is a small, reproducible engineering check of the default lexical retrieval path. It is **not** a user study, a semantic-search benchmark or proof that the PRD's 80% citation-accuracy target has been met.

## Dataset and procedure

`GroundingEvaluationTests` defines three short, synthetic course excerpts (software testing, databases and computer networking) and twelve Vietnamese questions. Eight questions are answerable from one expected document; four contain an out-of-scope topic. The test calls the same `LexicalGroundedAnswerGenerator` used by the application and checks both `SUPPORTED`/`INSUFFICIENT_CONTEXT` and the first cited document ID.

The cases include a multilingual question in the existing core journey: a Vietnamese question about an English-language Unit Testing document. The small fixture is committed so a reviewer can rerun it and add harder cases.

## Observed review cycle

1. Before the fix, the new test failed: “Kiểm thử trong y tế có quy trình nào?” was marked `SUPPORTED` merely because two broad words appeared in a software-testing document. The full pre-fix confusion matrix was not measured.
2. The first conservative threshold also rejected the existing valid bilingual core journey, which exposed a false negative. The common-term filter was adjusted without weakening the core journey test.
3. After the adjustment, all twelve evaluation cases passed: 8/8 expected supported answers cited the intended document, and 4/4 out-of-scope questions returned insufficient context with no citation. The full backend suite passed: 75 tests, 0 failures, 0 errors, 0 skipped.

## Change and limits

The default retriever now ignores selected broad query terms and requires at least two matching content terms covering at least 60% of the remaining question terms. This is a conservative heuristic to reduce false citations. It can still miss valid short or paraphrased questions, and lexical overlap cannot establish whether a cited passage truly entails an answer. The optional LLM rewriter is not tested by this fixture and could introduce unsupported wording. A larger, independently labeled set of real course documents and questions is needed before claiming the PRD accuracy target.

Reproduce the focused check with `./mvnw.cmd '-Dtest=GroundingEvaluationTests,GroundedAnswerGeneratorTests,CoreLearningJourneyIntegrationTests' test` on Windows, then run the complete `./mvnw.cmd test` suite.
