# Changelog

All notable changes to SQLite Studio are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/)
and the project uses [Semantic Versioning](https://semver.org/).

## [1.0.0] — 2026-12-05

### Added

- Native Android SQLite IDE built with Kotlin and Jetpack Compose (no WebView).
- SQL editor with syntax highlighting, line numbers, autocomplete, formatter,
  undo/redo and multi-statement scripts.
- Real execution against Android's SQLite engine with per-statement results,
  timings, affected-row counts, error-line highlighting and rollback on failure.
- Safety confirmation for destructive statements (`DROP`, `DELETE`/`UPDATE`
  without `WHERE`, schema changes) and for deleting databases.
- Results grid with NULL-aware copy and CSV export through the Storage Access
  Framework.
- 18 bilingual HSC ICT lessons across 6 chapters, with runnable examples,
  common mistakes, tasks and solutions.
- 13 graded practice exercises in three levels, validated against real schema
  and real query results.
- Isolated per-project databases, database explorer with columns, indexes and
  foreign keys, table data search, create/rename/drop table.
- Database import/export with SQLite header validation and `PRAGMA quick_check`.
- Saved queries, recent history, learning and practice sandboxes.
- English and Bangla interface, light/dark/dynamic themes, adjustable editor
  font size, responsive bottom navigation / navigation rail.
- Unit tests for statement splitting, SQL analysis, formatting, CSV and content
  integrity.
- GitHub Actions workflow that builds debug APKs and optional signed releases.
- MIT license and contributor documentation.

### Known limitations

- SQLite does not support `CREATE DATABASE`, `TRUNCATE`, stored procedures or
  changing a column's type with `ALTER TABLE`; the app explains alternatives.
- Imported databases are opened read-write after validation; always keep a copy
  of irreplaceable files.
