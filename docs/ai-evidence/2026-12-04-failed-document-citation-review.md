# Failed document citation review

Date: 2026-12-04. Scope: a study session retaining a selected document after a later reprocessing failure.

The retrieval path fetched stored chunks for every selected document without checking its current processing status. A successful earlier ingestion could leave chunks behind after reprocessing failed. This made a new answer cite a document that the UI marked `FAILED`.

I added a regression case with a `FAILED` document and a matching stale chunk. Before the change, the answer was `SUPPORTED`; after filtering to `READY` documents before reading chunks, it returned `INSUFFICIENT_CONTEXT` and no citations. The focused source-selection and study-session checks passed, followed by the full 81-test backend suite. The check uses a controlled fixture; it does not measure citation accuracy on real course materials.
