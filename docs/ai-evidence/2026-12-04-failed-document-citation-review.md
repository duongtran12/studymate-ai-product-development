# Failed document citation review

Date: 2026-12-04. Scope: a study session retaining a selected document after a later reprocessing failure.

The retrieval path fetched stored chunks for every selected document without checking its current processing status. A successful earlier ingestion could leave chunks behind after reprocessing failed. This made a new answer cite a document that the UI marked `FAILED`.

I added a regression case with a `FAILED` document and a matching stale chunk. Before the change, the answer was `SUPPORTED`; after filtering to `READY` documents before reading chunks, it returned `INSUFFICIENT_CONTEXT` and no citations. The focused source-selection and study-session checks passed, followed by the full 81-test backend suite. The check uses a controlled fixture; it does not measure citation accuracy on real course materials.

## Follow-up: document preview

The preview API had the same stale-data risk. In an API integration check, I uploaded a readable DOCX, removed its stored file and retried processing. Reprocessing marked the document `FAILED`, but the preview still returned the previously extracted paragraph. The test failed with `chunkCount: 1` before the fix.

The reprocessing failure path now removes old chunks, and preview returns no excerpts unless the document is `READY`. A second API check simulates a legacy failed record that still has chunks and confirms preview hides them. Both focused checks passed, and [CI run 47328308856](https://github.com/duongtran12/studymate-ai-product-development/actions/runs/47328308856) passed all four jobs after the code change. This protects new failures and pre-existing failed records without claiming that failed source files can be recovered automatically.
