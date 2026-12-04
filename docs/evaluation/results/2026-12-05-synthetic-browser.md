# Synthetic browser check — 5 December 2026

Run: [GitHub Actions 47383386851](https://github.com/duongtran12/studymate-ai-product-development/actions/runs/47383386851) on commit `f3af6f6`. All four CI jobs passed. The raw [JSON observations](2026-12-05-synthetic-browser.json) are committed so the measurements remain available after the CI artifact expires. The earlier pre-fix [run 47380528111](https://github.com/duongtran12/studymate-ai-product-development/actions/runs/47380528111) used the same 30 answerable questions and cited the expected document for 19 of them. The extra 10 out-of-scope cases were added for this run.

## Setup and observed result

- Backend: Spring Boot on PostgreSQL 17 CI service. Frontend: Vite in Playwright Chromium. Answer path: local lexical retrieval, no external AI provider. The three DOCX files were generated from fixed synthetic text by `scripts/create_evaluation_fixtures.py`.
- 30/30 answerable browser questions completed. First response 145 ms; median 301 ms; p95 333 ms; maximum 342 ms. All 30 responses appeared within 10 seconds in this CI environment.
- 29/30 answers cited the expected document. The returned text for those 29 is the relevant source sentence, visible in the raw record. One valid question, “What is network latency?”, returned insufficient context because its sentence says “Latency is the delay…” and the query also includes “network”. The conservative sentence-level match therefore missed it.
- 10/10 out-of-scope questions returned insufficient context without a citation.

This check demonstrates an improvement from 19 to 29 expected-document citations **on a synthetic, fixed dataset**. It is not an independently labeled correctness evaluation: the expected document was defined by the test author, and a human reviewer has not assessed every returned claim against real course material. The timings also exclude an external AI provider and differ from the final demo setup. Scripted browser actions cannot stand in for independent, unaided users. The three numeric PRD targets remain **not independently measured**; follow `../MVP_MEASUREMENT_PROTOCOL.md` for formal acceptance.
