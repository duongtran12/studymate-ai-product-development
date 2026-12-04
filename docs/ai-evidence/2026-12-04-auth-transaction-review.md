# Account transaction and input review

Date: 2026-12-04. Scope: registration, password change and email validation.

An injected session-storage failure exposed two partial updates. Registration left a user row without its initial session; password change saved the new password before failing to revoke old sessions. Both new integration checks failed before the fix. Registration and password change now run in database transactions, so those failures roll back the whole operation. The checks passed afterward.

The email check previously accepted strings such as `student@` and `a@@example.com`; an overlong address could also exceed the database column. A focused test failed before validation was tightened. The accepted check requires a simple local-part/domain shape and enforces the 255-character storage limit before any repository call. It is input validation, not email ownership verification.

The full local backend suite passed 94 tests. These controlled failure cases do not establish protection against brute-force login attempts or prove that a real email address belongs to the registrant.
