# Repository Guidelines

CTLink is an Android app that turns a Xiaomi / HyperOS phone into the CarPlay phone side of a wireless CarPlay link: it
consumes the car head unit's video, audio and touch through CarWith's local CarLife channels and establishes the CarPlay
link over Bluetooth iAP2 + Wi-Fi / AirPlay. The verified target is a 2024 Cadillac CT5 head unit (GM A2LL) with a
HyperOS phone; nothing else is claimed as supported.

License: GPL-3.0-only. CTLink is derived from `liuuuuug/CT5-CarWith-Bridge` (direct baseline), with code inherited from
`wangxso/mcarplay` / CarDeck (MIT) and ported from `ezn24/DroidCar` (GPL-3.0-or-later). Keep `LICENSE`, `NOTICE`,
`THIRD_PARTY_NOTICES.md` and `docs/licenses/` intact, and do not rename or delete upstream-named files merely because
they still say `mcarplay`.

## Project Structure & Module Organization

`app/` is the only Gradle module (do not add Gradle modules for layout tidiness). `namespace` is `com.mcarplay.app` while
`applicationId` is `com.ct5carwith.bridge`; that split is intentional and must not be "fixed". Main Kotlin code lives under
`app/src/main/java/com/mcarplay/app/`:

- Root package: `SessionController.kt` (connection orchestration), `MainActivity.kt` (connection screen),
  `SettingsContentActivity.kt` (car-display settings panel), `SenderApp.kt`, plus handoff / reconnect / teardown helpers
  (`SessionHandoffOwnership.kt`, `RoundRetirement.kt`, `TeardownCoordination.kt`, `WifiBinding.kt`, …).
- `airplay/`: AirPlay pairing, SRP6a and crypto, binary plist, RTSP framing, stream cipher, timing server, screen ownership.
- `iap2/`, `bt/`, `net/`, `transport/`: iAP2 link engine and sessions, Bluetooth RFCOMM / SDP, receiver discovery,
  Wi-Fi join and low-latency helpers, duplex stream transport.
- `carlife/`: CarWith / CarLife bridge — seven-channel connector, authentication, seed exchange, protocol, state machine,
  video and audio parsers, touch, session registry, plus EasyConn / External-HU discovery and Wi-Fi Direct (P2P) helpers.
- `video/`, `audio/`, `input/`: media senders (H.264 / transcode path, AAC-LC with PCM resampling, ducking and navigation
  mixing), HID touch, keys and Siri edge handling.
- `session/`: `ConnectionSession`, `Attempt`, `AttemptRunner`, `AttemptScope`, `StreamPipeline`, `EventCommandRouter` —
  the staged replacement for the monolithic controller.
- `compat/`, `ct5/`: receiver capabilities, compatibility presets, CT5 profile and timing, receiver detection, and the
  CT5 / HyperOS setup guides.
- `diagnostics/`: connection timeline, error codes, redaction and the support report. `util/` holds `DebugFileLog`,
  `LogExporter` and device / phone identity helpers.
- `ui/`, `ui/kit/`, `settings/`, `i18n/`, `media/`, `legal/`, `update/`, `service/`, `usb/`: phone UI and tokens, the
  settings panel, in-app language, notification media listener, disclaimer, in-app updater (GitHub Releases),
  foreground services, and USB NCM discovery helpers.

There is no AIDL interface and no `capture/`, `render/`, `shizuku/`, `launcher/` or `ui/car/` package in the current
tree; `buildFeatures.aidl` is still switched on in `app/build.gradle.kts` but nothing uses it.

Resources are in `app/src/main/res/`. There is no checked-in `app/src/main/assets/`; assets are generated at build
time by `bundleRootAssets` in `app/build.gradle.kts` (`changelog/CHANGELOG.md`, `legal/LICENSE`, `legal/NOTICE`,
`legal/DISCLAIMER.md`, `legal/THIRD_PARTY_NOTICES.md`). Other source sets:

- `app/src/debug/`: debug-only components: `BtAnchorService` (bench emulation only; not evidence for vehicle support)
  and the RGP08 process-probe services `ReconnectPrefsWarmService` / `ReconnectPrefsColdService` (non-exported,
  bound only by instrumentation tests, each in its own `:rgp08*` process).
- `app/src/test/java/`: JVM unit tests, including protocol replay under `replay/`; fixture notes in
  `app/src/test/resources/carplay/fixtures/`.
- `app/src/androidTest/java/`: emulator instrumented tests for the two-process reconnect-preference contract
  (`Phase1WriterTest`, `Phase2ReaderTest` and the cross-process prefs test `Rgp08CrossProcessPrefsTest`).

Python tools in `tools/`: `carlife_probe.py` (CarLife loopback probe, writes raw H.264), `analyze_diagnostics.py` (offline
summary of a redacted support report), `compare_diagnostics.py` (diffs two reports of the same scenario: timeline order
plus normalised log lines per tag; the regression oracle for behaviour-preserving refactors), `release_notes.py` (extracts
a changelog entry for a tag), `prepare_upload.py` (source-only upload bundle under `dist/`), each with `test_*.py`.
`logbot/` is a QQ official-bot webhook service that diagnoses uploaded reports with rules (mirroring `DiagnosticCode`)
plus an optional OpenAI-compatible AI pass; keep `tools/logbot/rules.py` in sync with `diagnostics/` and
`docs/architecture/DIAGNOSTICS.md`.

Documentation (index: `docs/README.md`):

- `README.md` (English) and `README.zh-CN.md` (Simplified Chinese) must stay equivalent in content; update both.
- `BUILD.md`: toolchain, build, signing, update and release mechanics.
- `IMPLEMENTATION_PLAN.md` (Chinese): CTLink baseline, locked scope, current roadmap and gates; update it when status changes.
- `CONTRIBUTING.md`: PR, formatting, test and license requirements.
- `docs/architecture/`: `ARCHITECTURE-REFACTOR.md` (staged thinning of `SessionController`, dependency rules and the
  per-PR regression template; update its status line as phases land), `DIAGNOSTICS.md`, `RECEIVER-COMPATIBILITY.md`,
  `RECEIVER-AUTODETECT.md`, `AUTO-CONNECT.md`, `VEHICLE-COVERAGE.md`, `HYPEROS-PHONE-COMPATIBILITY.md`, `UI-REDESIGN.md`,
  `AUDIO-DUCKING.md`.
- `docs/protocol/`: carrier and protocol references and dated regression notes, including `WIRED-CARPLAY.md`.
- `docs/development/`: `GITHUB_SETUP.md` (keystore, secrets and tag publishing) and `UPDATES.md` (in-app update flow).
- `docs/history/`: dated investigations and reviews kept for provenance; do not rewrite their conclusions, add a banner
  instead when something is no longer current.
- `docs/licenses/`, `docs/assets/`: third-party license texts and branding / diagrams / screenshots.

## Build, Test, and Development Commands

Use JDK 21 (bytecode targets Java 17), Android SDK Platform 35 and Build Tools 35.0.0; set `ANDROID_HOME` or `sdk.dir` in
the ignored `local.properties`. `minSdk` 31, `targetSdk` 34, Kotlin 2.0.21, AGP 8.7.3, Gradle 8.10.2. Run from the
repository root:

- Full gate, as in CI: `./gradlew spotlessCheck :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`.
- Release build: `./gradlew :app:assembleRelease` (add `-Pmcarplay.requireReleaseSigning=true` to refuse the debug fallback).
- `./gradlew spotlessApply` formats Kotlin and `*.gradle.kts`.
- `./gradlew :app:updateLintBaseline` rebuilds `app/lint-baseline.xml`; do it only for intentional exemptions. Lint aborts on errors.
- Python tests: `python3 -m venv .venv && .venv/bin/python -m pip install -r tools/requirements.txt`, then
  `.venv/bin/python -m unittest discover -s tools -p 'test_*.py'` (`tzdata` is declared for Windows only via a
  platform marker in `tools/requirements.txt`).
- `adb install -r app/build/outputs/apk/debug/app-debug.apk` installs a debug build.
- Local signed build: copy `keystore.properties.example` to `keystore.properties`, then
  `./gradlew -Pmcarplay.requireReleaseSigning=true :app:assembleRelease`.
- On-device debug log: `adb shell run-as com.ct5carwith.bridge cat files/main_debug.log`.

Enable the repository hook once per clone with `git config core.hooksPath .githooks`. `.githooks/pre-commit` blocks
signing files, local configuration, captures, APKs and replay fixtures, then runs Spotless, lint and unit tests for
app/Gradle changes and the Python tests for `tools/` changes; documentation-only commits skip the checks (same as CI).
`MCARPLAY_HOOK_SKIP_TESTS=1` skips only unit tests, `MCARPLAY_SKIP_HOOKS=1` skips the hook; use
`git commit --no-verify` sparingly, since CI still runs the full gate. The `mcarplay.*` Gradle properties, `MCARPLAY_*`
environment variables and `MCARPLAY_KEYSTORE_FILE` keep their historical names on purpose; do not rename them.

Do not add an `applicationIdSuffix` to `debug`: the debug package is the daily-use package and every user-visible path
(`run-as`, exported components) is bound to `com.ct5carwith.bridge`. R8 / minification is intentionally off.

CI: `android-ci.yml` runs Python tests, the Gradle gate and a debug APK artifact on every push / PR that touches non-doc
paths; `android-release.yml` runs on `v*` tags and publishes the signed APK, `SHA256SUMS.txt` and
`signing-certificate.txt` to the GitHub Release; `android-instrumentation.yml` runs the reconnect-preference
instrumented tests (RGP07 / RGP08) on an emulator for pushes / PRs that touch code or build paths (docs-only commits
are skipped) and is the expensive job.

## Coding Style & Naming Conventions

Follow `.editorconfig`: UTF-8, LF endings, a final newline and `ktlint_official` style (ktlint 1.3.1 via Spotless) with
four-space indentation and a 140-character line limit. Explicit imports only; consecutive comments are allowed. Use
`UpperCamelCase` for types, `lowerCamelCase` for functions and properties, and packages under `com.mcarplay.app`. Keep
protocol constants, byte ordering and port numbers explicit. Existing KDoc and comments are often Chinese; either language
is fine, but keep the surrounding file consistent. Do not block video, audio or UI threads on disk I/O; diagnostics write
on a background thread.

## Testing Guidelines

Name JUnit 4 files `*Test.kt` and mirror the production package under `app/src/test/java/`. Add focused tests for protocol
parsing, framing, crypto, state transitions, lifecycle/shutdown races and regressions. Android calls return defaults in
unit tests (`isReturnDefaultValues`), and `org.json` is replaced by the reference implementation. Recorded vehicle replay
fixtures (`*.jsonl`) are git-ignored because they hold device and hotspot identifiers; tests must not depend on them being
present. There is no coverage threshold.

`app/src/test/java/com/mcarplay/app/architecture/` holds guard tests that read the source tree:

- `ArchitectureRulesTest` classifies every top-level package into engine packages (`airplay`, `audio`, `bt`, `carlife`,
  `compat`, `diagnostics`, `i18n`, `iap2`, `input`, `media`, `net`, `transport`, `usb`, `util`, `video`) and
  orchestration / UI packages (`session`, `service`, `ui`, `settings`, `update`, `legal`, `ct5`, root). Engine packages may
  not reference orchestration / UI types; the allowlist of existing exceptions (`bt/CarBluetoothReceiver.kt ->
  com.mcarplay.app.service`) may only shrink, and a stale entry fails as loudly as a new violation. Orchestration flow
  code (`session/`, `net/CarWifiJoiner.kt`, `net/EndpointResolver.kt`, `audio/AudioChannelStarter.kt`,
  `airplay/ScreenOwnership.kt`) must not contain vehicle / receiver family identifiers — route differences through
  `ReceiverCompatibility.Policy`.
- `LogContractTest` fails when a log phrase, stage label or diagnostic code that `tools/logbot/rules.py` matches is
  renamed, so change the app text, `rules.py` and that test together.
- The remaining `*SourceContractTest` / `*WiringTest` files lock the staged refactor contracts; do not weaken them.

Builds and bench results do not establish vehicle compatibility. For device changes, record the phone model, HyperOS,
CarWith and Xiaomi CarLife versions, the receiver and firmware, connection steps, and observed video, audio and touch,
then add dated evidence to `docs/architecture/HYPEROS-PHONE-COMPATIBILITY.md` or the relevant protocol document. Never
claim a vehicle or phone is supported without that evidence.

### Compatibility Fix Scope

Apply the root-cause-first, capability-driven, behavior-driven, receiver-exception-last policy in
[`docs/architecture/RECEIVER-COMPATIBILITY.md`](docs/architecture/RECEIVER-COMPATIBILITY.md) to every compatibility issue.
Classify each fix as G0 (public implementation defect), G1 (capability-driven), G2 (runtime-behavior-driven), or G3
(receiver-specific exception). Before implementing a compatibility fix, search historical issues, the existing
compatibility policy and protocol regression tests for related cases; record what was checked and why similar symptoms do
or do not share a root cause. G0/G1/G2 fixes need receiver-identity coverage for an unknown receiver, another brand and a
negative case that preserves normal behavior. G3 fixes must document why a safe protocol-capability or runtime-behavior
rule is insufficient, constrain the match to verified evidence, and test that the exception does not leak to neighboring
or unknown receivers. Keep applicability separate from release scope; when evidence is incomplete, validate general
algorithms behind a default-off experiment. Record a reproducible protocol behavior test and failure mode for each fix.
An independent reviewer must assess both unnecessary receiver restrictions and over-generalization risk. Revisit existing
exceptions when evidence and regression coverage support generalizing, merging or removing them.

### Locked Behaviour

The verified CT5 connection path — iAP2 pairing, Wi-Fi / AirPlay setup and recovery, and the CarWith / CarLife channel —
is locked. Do not change it as a side effect of cleanup, refactoring or compatibility work; such changes need a separate
proposal with evidence, a rollback plan and a real-device or bench validation record.

## Versioning, Changelog & Releases

`appVersionName` in `app/build.gradle.kts` is the single version source; `versionCode` is derived from it
(`major*10000 + minor*100 + patch`, shifted left by four digits when a build number is present). `-Pmcarplay.buildNumber`
(1..9999) appends a build number and requires release signing; `-Pmcarplay.requireReleaseSigning=true` also refuses the
debug fallback. Plain `./gradlew :app:assembleRelease` without a keystore falls back to the debug certificate for local
verification only — never publish such a build.

Tags are `vX.Y.Z` or `vX.Y.Z-test.N` and must match `appVersionName`; test tags publish as GitHub prereleases. Before
tagging, add an exact `## [vX.Y.Z] - YYYY-MM-DD` entry at the top of `CHANGELOG.md`, with English then Simplified Chinese,
a validation line (test counts and checks run) and a compare link when a previous release tag exists (the first release,
`v1.0.0`, has none). The signed workflow runs `tools/release_notes.py` and stops if the entry is missing, empty or
duplicated.

Release signing uses the `ctlink` key alias stored in GitHub Actions secrets; the corresponding keystore and passwords
are kept outside the repository. Keep the same key for upgrades — a changed certificate forces every user to uninstall.
The in-app updater reads releases from `liuuuuug/CTLink` on GitHub.

## Commit & Pull Request Guidelines

Use short, imperative subjects, e.g. `docs: rewrite AGENTS.md against current source` or
`Fix CarLife shutdown and document device findings`. Keep each commit to one concern and run the gate before pushing.
Pull requests should describe the change, link a relevant issue, list build and test results, and include redacted logs, a
support-report excerpt or screenshots for connection, diagnostics or UI changes. See `CONTRIBUTING.md` for the full
checklist.

## Security & Configuration

Keep `local.properties`, `keystore.properties`, keystores, `.env`, pairing material, captures (`*.h264`, `*.pcap`), logs,
replay fixtures, `dist/`, `reference/` and third-party APKs out of commits. Do not bundle CarWith, CarLife, OcarPlay or
receiver APKs. Support reports must stay redacted and are never uploaded automatically; extend `DiagnosticRedactor` and
its tests when adding new report fields. Do not add new hard-coded device identifiers: `util/PhoneIdentity.kt` already
carries one historical default Bluetooth MAC and is the only place such a default is tolerated.
