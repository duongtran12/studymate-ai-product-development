# Upload rollback and partial-copy review

Date: 2026-12-04. Scope: local file storage during a document upload.

The upload service already removed a newly stored file when a database call threw inside the method. It did not cover an enclosing transaction that rolled back after the method returned. An API integration test reproduced this: the document row disappeared on rollback, but its DOCX file remained. The accepted change registers rollback cleanup as soon as storage succeeds. It deletes the file only for a confirmed rollback; an unknown transaction outcome retains the file to avoid breaking a possibly committed document. If filesystem cleanup fails, a new transaction records the path in the existing retry table.

A separate test interrupted the incoming stream after its first byte. The storage layer returned an error but left a partially copied PDF. It now removes the destination after a copy error and retains the original error, with any cleanup error attached. The regression test passed after the change.

The full local backend suite passed 91 tests, and [CI run 47331633880](https://github.com/duongtran12/studymate-ai-product-development/actions/runs/47331633880) passed all four jobs after both code changes. These tests cover controlled rollback and stream-failure cases. A simultaneous database outage and filesystem deletion failure can still prevent recording a retry; that condition needs operational recovery from the storage directory and logs.
