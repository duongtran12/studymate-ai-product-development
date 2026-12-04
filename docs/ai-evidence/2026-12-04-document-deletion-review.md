# Document deletion consistency review

Date: 2026-12-04. Scope: deleting one document or an entire course with uploaded files.

The document delete path removed its local file before the database transaction finished. A database error could leave a document record pointing to a missing file. Course deletion cascaded document records in the database but did not remove their local files.

I first added a failing service test: when the repository delete threw, the old implementation had already called file deletion. The accepted change deletes the database record within a transaction and records the file path in a pending-deletion table in the same transaction. Physical deletion runs after commit. If the transaction rolls back, the record and file remain and the pending entry rolls back too. Course deletion now queues the paths of its documents before the database cascade commits.

The file cleanup is idempotent and retries pending entries at application startup and periodically. A filesystem failure leaves a pending entry rather than restoring a database record that has already committed. API integration checks cover document deletion, course deletion, a simulated file-cleanup failure followed by retry, and transaction rollback. [CI run 47330010788](https://github.com/duongtran12/studymate-ai-product-development/actions/runs/47330010788) passed all four jobs, including the migration on PostgreSQL 17 and the browser journey. The file and database cannot be made one atomic transaction; the pending table is the recovery record for a later retry. Uploaded files created during a transaction that fails at commit are a separate path to audit next.
