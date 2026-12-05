# SQLite Studio — Learn, Write, Run SQL

A native Android SQLite IDE for students and developers. Write real SQL, run it against
real SQLite databases, inspect schema and data, follow bilingual HSC ICT lessons, and
solve practice exercises that are graded against a live database.

- **No WebView, no HTML, no simulated results.** Everything is Kotlin + Jetpack Compose
  on top of Android's built-in SQLite engine.
- **Offline by design.** The app requests no internet permission.
- **Bilingual UI** (English / বাংলা) with light, dark and dynamic (Material You) themes.

---

## Features

| Area | What it does |
| --- | --- |
| SQL editor | Syntax highlighting, line numbers, autocomplete, formatter, undo/redo, multiple statements, per-statement results |
| Execution | Real SQLite execution, transactions, affected-row counts, timings, error line highlighting, rollback on failure |
| Safety | Confirmation before `DROP`, `DELETE`/`UPDATE` without `WHERE`, schema changes and database deletion |
| Results | Scrollable grid, NULL-aware copy, CSV export through the Storage Access Framework |
| Learning | 18 HSC ICT lessons across 6 chapters, Bangla + English, runnable examples, common mistakes, tasks with solutions |
| Practice | 13 exercises in 3 levels, schema/result/check-query validation, hints, solutions, progress |
| Databases | Isolated project databases, create/rename/duplicate/soft-delete, import/export `.db`, schema explorer, indexes, foreign keys, data search |
| Data | Saved queries, recent history, per-project isolation, learning and practice sandboxes |

## Screens

1. **Home** — statistics, quick actions, recent queries, saved projects.
2. **Editor** — the main SQL workspace.
3. **Learn** — HSC ICT chapters and lessons.
4. **Practice** — graded exercises.
5. **Databases** — project and schema explorer.
6. **Settings** — theme, language, editor font size, data reset, SQLite notes, about.

On tablets and wide screens the bottom navigation becomes a navigation rail.

## Requirements

- Android 7.0 (API 24) or newer.
- To build: JDK 17, Android SDK Platform 34, Build-Tools 34.0.0.

## Build from Termux

```bash
pkg update
pkg install openjdk-17 gradle git

# Android SDK command-line tools (adjust the URL/version as needed)
mkdir -p ~/android-sdk/cmdline-tools
cd ~/android-sdk/cmdline-tools
# download commandlinetools-linux-*.zip from developer.android.com, then:
unzip commandlinetools-linux-*.zip
mv cmdline-tools latest

export ANDROID_HOME=$HOME/android-sdk
export PATH=$ANDROID_HOME/cmdline-tools/latest/bin:$PATH
yes | sdkmanager --licenses
sdkmanager "platforms;android-34" "build-tools;34.0.0" "platform-tools"

cd sqlite-studio-android
echo "sdk.dir=$ANDROID_HOME" > local.properties
export JAVA_HOME=$(dirname $(dirname $(readlink -f $(which java))))
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

> If Gradle's daemon crashes on a minimal Termux/Alpine runtime, build with the
> system Gradle (`gradle assembleDebug`) or run with `--no-daemon`.

## Build on a desktop / CI

```bash
git clone <your-fork-url> sqlite-studio-android
cd sqlite-studio-android
echo "sdk.dir=$ANDROID_HOME" > local.properties
./gradlew assembleDebug test
```

## Download the APK from GitHub Actions (no local build)

1. Push this project to a GitHub repository (branch `main`).
2. Open the **Actions** tab → **Android CI** → the latest run.
3. Download **`sqlite-studio-release`** (recommended) or **`sqlite-studio-debug`** from
   *Artifacts*.
4. Unzip and install `app-release.apk` on the phone (allow "install unknown apps").

The workflow runs on every push, on pull requests and from **Run workflow**. No tag is
needed. A tag such as `v1.0.0` additionally publishes both APKs on the GitHub Releases
page.

> If no keystore secret is configured, CI signs the release APK with a fresh
> **ephemeral key** so it installs immediately. Keep that APK only for testing: future
> updates must be signed with the same key. For a stable app, add the four secrets
> below — then every build uses your own key.

## Release signing (optional but recommended)

The release build is signed with your key when these environment variables are present:

| Variable | Meaning |
| --- | --- |
| `SQLITE_STUDIO_KEYSTORE` | Absolute path to a `.jks` keystore |
| `SQLITE_STUDIO_KEYSTORE_PASSWORD` | Keystore password |
| `SQLITE_STUDIO_KEY_ALIAS` | Key alias |
| `SQLITE_STUDIO_KEY_PASSWORD` | Key password |

No keystore or password is committed to this repository.

Create a keystore once:

```bash
keytool -genkeypair -v -keystore release.jks -alias sqlite-studio \
  -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 release.jks > release.jks.base64
```

Add these GitHub repository secrets (Settings → Secrets and variables → Actions):

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | contents of `release.jks.base64` |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | `sqlite-studio` |
| `KEY_PASSWORD` | key password |

Keep `release.jks` and its passwords backed up. Losing them means you cannot update an
already-installed release build.

## Project layout

```
app/src/main/java/com/nexus/sqlitestudio/
├── MainActivity.kt
├── data/
│   ├── Csv.kt
│   ├── db/            # splitter, lexer, analyzer, formatter, engine
│   ├── model/         # data classes
│   └── repository/    # workspace + settings
├── learning/          # HSC ICT lesson content
├── practice/          # exercises + validator
└── ui/
    ├── AppRoot.kt     # navigation scaffold
    ├── AppViewModel.kt
    ├── components/    # editor, result grid, shared widgets
    ├── screens/       # six screens
    └── theme/
```

## How data is stored

- Each project has its own directory under `filesDir/workspaces/<projectId>/`.
- User SQL only ever runs against the project database file, never against app metadata.
- Metadata (project list, saved queries, progress) is JSON in `SharedPreferences`.
- Deleted projects move to `workspaces/.trash` and can be purged from Settings.
- Imported files are validated with the SQLite header and `PRAGMA quick_check`.

## Tests

```bash
./gradlew test
```

Unit tests cover statement splitting (quotes, comments, triggers), analysis and
destructive-statement detection, formatting, CSV escaping, and content integrity.

## License

MIT — see [LICENSE](LICENSE). Educational content is original and not copied from any
textbook.
