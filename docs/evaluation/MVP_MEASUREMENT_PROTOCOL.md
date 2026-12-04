# MVP measurement plan

Updated: 2026-12-04. This is a procedure for evaluating the three numeric goals in `docs/PRD.md`, not a claim that the goals have been achieved. Use the exact commit being assessed and retain the raw observations. The current thirteen-case synthetic grounding test is an engineering regression fixture, not an independent product evaluation.

## Prepare a run

Record the Git commit, backend/frontend version, PostgreSQL version, AI provider and model if enabled, browser, tester, date, and whether data is synthetic or actual course material. Keep API keys and personal documents out of the repository. Freeze the question set before checking results; do not quietly remove failed cases. Have a second group member label the expected source passages without looking at the application's output.

## Correctly sourced answers: target at least 80%

Prepare at least 30 distinct, answerable questions across at least three course documents and topics. Include straightforward, paraphrased, short and Vietnamese/English questions. Separately prepare at least 10 out-of-scope questions. For each answerable question, record: question, selected documents, expected passage, returned answer, returned citation, and reviewer judgment. Count a case as correct only when the answer addresses the question and the cited passage directly supports it. Report `correctly answered and cited / all answerable questions` as a percentage, plus `unsupported claims / out-of-scope questions` separately. Resolve disagreements between two reviewers with a written decision. The thirteen-case fixture must not be reused as the only evaluation set.

## Response time: target under 10 seconds for an ordinary question

On the same configured setup used for the final demo, send at least 30 distinct ordinary questions after document processing is complete. Include warm and first-request timings. Measure from submitting the question in the browser until the answer and citation are visible; record every elapsed time, failures and timeouts. Report median, 95th percentile, maximum and the proportion below 10 seconds. If the AI provider is enabled, run a separate series for that mode. The PostgreSQL CI test prints a 20-sample API-only baseline using one repeated question; it excludes the browser, network and external AI latency, so it cannot establish this PRD target.

The optional synthetic browser benchmark (`SYNTHETIC_BROWSER_BENCHMARK.md`) adds 30 distinct questions and browser-visible timings on three generated documents. Its raw CI artifact is useful for regression checks, but it is still not the final-demo setup with real course material or a live AI provider.

## Unaided MVP use: target at least 90%

Recruit users who did not build the app. Give each tester the same five task goals without step-by-step instructions: register/login, create a course, upload and inspect a document, ask a sourced and an out-of-scope question, and create and complete a Quiz. Observe without prompting. Record each task attempt as completed unaided, completed with help, or failed, together with the blocker and time. Report `unaided completed tasks / all attempted tasks`; report the number of testers and tasks as well. A teammate performing the demo does not count as an independent user.

## Security acceptance

Use two test accounts to check cross-account course, document, session and Quiz access. Confirm that a forged `X-User-Id` header without a valid Bearer token is rejected outside the isolated test profile, and that logout and password change invalidate the relevant session. Record any failure as an issue with a fix and rerun; do not turn this into an invented numeric score.

## Result record

Create a dated result file in this directory with the setup, raw case list or an access-controlled location, numerator/denominator for each metric, timing distribution, observed failures, reviewer decisions and follow-up commits. Mark an unrun target **not measured**. CI and unit-test success are supporting checks, not replacements for this record.
