# SQLite Studio 1.0.0 — Release Notes

**SQLite Studio — Learn, Write, Run SQL** is a native Android SQLite IDE for HSC ICT
students and anyone learning SQL. Everything runs on the device, offline, against real
SQLite databases.

## Highlights

- **Real SQL execution** — no simulations. Every query runs on Android's SQLite engine.
- **Bilingual learning** — 18 HSC ICT lessons across 6 chapters in Bangla and English,
  each with a runnable example, common mistakes, a task and a solution.
- **Graded practice lab** — 13 exercises in three levels. Answers are checked against a
  real schema and real result rows, never by matching text.
- **Database explorer** — isolated per-project databases, columns, indexes, foreign keys,
  data search, import/export and safe soft-delete.
- **Safety first** — confirmation before `DROP`, `DELETE`/`UPDATE` without `WHERE`, schema
  changes and database deletion.
- **Editor built for SQL** — highlighting, line numbers, autocomplete, formatter,
  undo/redo, multi-statement scripts, per-statement results and CSV export.
- **Material 3** — light, dark and dynamic color, English and Bangla UI, responsive
  navigation for phones and tablets.

## Install

1. Download `app-release.apk` from the GitHub Actions artifact or Releases page.
2. Allow installation from unknown sources for your browser/file manager.
3. Install and open. A sample project with `Students`, `Subjects` and `Marks` is created
   automatically.

Android 7.0 (API 24) or newer is required.

## Notes

- The APK has no internet permission and works fully offline.
- If CI built this APK with an ephemeral key, it is intended for testing. Add the
  repository signing secrets and rebuild for a stable, updatable release.
- SQLite does not support `CREATE DATABASE`, `TRUNCATE`, stored procedures or changing a
  column type with `ALTER TABLE`; the app explains compatible alternatives.
- Export important databases before destructive changes.

## Verification

- Unit tests cover statement splitting, destructive-statement detection, formatting,
  CSV escaping and learning/practice content integrity.
- Build with `./gradlew assembleDebug test`.

## License

MIT. Educational content is original and not copied from any textbook.
