# Synthetic browser benchmark

The optional `latency.bench.js` check creates a disposable account and course, generates three small DOCX files, uploads them to a PostgreSQL-backed StudyMate instance, then asks 30 distinct answerable questions and 10 out-of-scope questions through the browser. Each answerable case records the question, expected document, elapsed time from clicking **Gửi câu hỏi** until the answer state is visible, returned text, and citations. Out-of-scope cases record the returned state and citations. It writes `frontend/test-results/synthetic-browser-benchmark.json`. CI publishes the file in `browser-journey-evidence` and prints median, p95, maximum, the count below ten seconds and the abstention count in the job summary.

The generated material and scripted browser actions are **synthetic engineering checks**. A citation to the expected file is only a source-selection signal; no independent reviewer has judged whether its excerpt truly supports the answer. The run does not measure how an unaided person uses the product. It also uses the default lexical path, not a configured external AI service. Consequently, neither a fast run nor a high citation count proves the PRD's 80% accuracy, sub-ten-second final-demo response time, or 90% unaided-use target.

The first recorded run and its raw observations are in [results/2026-12-05-synthetic-browser.md](results/2026-12-05-synthetic-browser.md).

To rerun locally, start PostgreSQL and the Spring Boot backend using the README instructions, install frontend dependencies and Chromium, then run from the repository root:

```powershell
$env:STUDYMATE_BENCHMARK = "1"
pnpm --dir frontend e2e
Remove-Item Env:STUDYMATE_BENCHMARK
```

Use a disposable database because the check creates an account, course, documents and conversation. The regular `pnpm --dir frontend e2e` command runs the functional browser journey without this longer benchmark. For formal acceptance, follow `MVP_MEASUREMENT_PROTOCOL.md` with actual course documents and independent reviewers/testers, retaining every raw observation.
