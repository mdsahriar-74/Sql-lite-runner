# Contributing to SQLite Studio

Thanks for helping improve SQLite Studio. This project is a native Android app, so
please keep contributions native (Kotlin + Jetpack Compose). WebViews, HTML screens
and simulated query results are out of scope.

## Getting started

1. Fork the repository and clone your fork.
2. Install JDK 17 and Android SDK Platform 34 / Build-Tools 34.0.0.
3. Create `local.properties` with `sdk.dir=/path/to/android-sdk`.
4. Build and test:

   ```bash
   ./gradlew assembleDebug test
   ```

## Code style

- Kotlin official style; 4-space indentation.
- UI strings are bilingual. Use the `tr("English", "বাংলা")` helper from
  `ui/Localization.kt` for any user-facing text.
- Keep user SQL execution isolated to the active project database. Never run
  user-provided SQL against app metadata.
- Close every `Cursor` and database handle (`use { }`).
- Prefer small, composable functions over large screens.

## Adding lessons or exercises

- Lessons live in `learning/LearningContent.kt`. Each lesson needs English and
  Bangla text, a syntax block, a runnable example, common mistakes, a task and a
  solution. Examples must run against the learning sandbox.
- Exercises live in `practice/PracticeContent.kt`. Validation must use real schema
  (`Validation.Schema`), real result rows (`Validation.ResultMatch`) or a hidden
  verification query (`Validation.CheckQuery`). Never validate by matching strings
  in the submitted SQL.
- Add or update the content-integrity tests when adding items.

## Pull requests

- Describe the change and the user-facing effect.
- Include tests for logic changes.
- Confirm `./gradlew test` passes.
- Do not commit keystores, passwords or `local.properties`.

## Reporting bugs

Include the app version, Android version, device model, the SQL you ran and the
exact error message. If possible, attach a minimal database that reproduces it.
