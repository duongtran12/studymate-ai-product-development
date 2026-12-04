# StudyMate Demo Kit

Use this folder for the final local demonstration.

- `studymate-demo-unit-testing.docx`: upload this document to demonstrate extraction, grounded chat and Quiz source selection.
- `MANUAL_QUIZ_FALLBACK.md`: copy this Quiz into the manual creator if an external AI provider is unavailable.
- `DEMO_SCRIPT.md`: a concise 3 to 5 minute presentation route.

The DOCX is committed and ready to upload. To regenerate it after changing its source script, install `python-docx` and run:

```powershell
python .\scripts\create_demo_document.py
```

## Populate a ten-course local demo library

With PostgreSQL and the backend running in the default `dev` profile, install `python-docx` in your Python environment and run this from the repository root:

```powershell
python .\scripts\seed_demo_library.py
```

The script signs in to the local Demo Student account and uses its Bearer token. Its default credentials are `demo@studymate.local` and `studymate-demo`; set `STUDYMATE_DEMO_EMAIL` and `STUDYMATE_DEMO_PASSWORD` in the terminal if you changed them. It creates missing courses, generates a short DOCX per course, uploads it through the application, and adds a source-linked Quiz and a study session with one answered question. Existing entries with the same course code, document filename, Quiz title or session title are skipped. Generated source files are kept under `data/demo-library/` and application uploads under `data/uploads/`; neither directory is committed. This is demo content, not a set of official course materials.
