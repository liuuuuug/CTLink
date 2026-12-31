# Contributing to CTLink

Thanks for taking the time to help. CTLink is a small, hardware-bound project: the wireless CarPlay link is already
working on the Cadillac CT5 test vehicle, so most of the value is in careful, evidence-backed changes rather than large
rewrites.

Please read [AGENTS.md](AGENTS.md) first — it lists the repository layout, the architecture guard tests and the
compatibility policy. [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md) lists the locked behaviour and the current
roadmap.

## Reporting issues

Use the issue templates under `.github/ISSUE_TEMPLATE/`:

- `connection_bug.yml` for connection, projection, audio or touch failures.
- `vehicle_report.yml` for reports from other vehicles, head units or phones.

Always attach a **redacted** diagnostic export (the app's log export offers a redacted version). Never post Bluetooth
MAC addresses, Wi-Fi credentials, pairing material, unredacted device identifiers or full logs from another person
without their consent. Reports from untested vehicles or phones are welcome as data points, but they do not make those
devices "supported" until verified.

## Pull requests

1. Open an issue first for anything that changes behaviour, adds a dependency or touches the locked connection path
   (iAP2 pairing, Wi-Fi / AirPlay setup and recovery, the CarWith / CarLife channel). Say what you observed, how you
   verified it and how to roll back.
2. Keep each PR to one concern. Documentation cleanups, dependency changes and protocol fixes should not share a PR.
3. Branch from `main`, commit with short imperative subjects (for example `docs: clarify update verification` or
   `Fix CarLife shutdown when the display turns off`). Do not rewrite published history or move release tags.
4. Run the gates locally and paste the result in the PR description:

   ```bash
   ./gradlew spotlessCheck :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease
   python -m unittest discover -s tools -p 'test_*.py'
   ```

   On Windows, `tools/requirements.txt` already pulls `tzdata` through a platform marker, so the same
   `pip install -r tools/requirements.txt` command is enough.
5. For connection, diagnostics or UI changes, include redacted logs, a support-report excerpt or screenshots, plus the
   phone model, HyperOS / Android version, vehicle and head-unit firmware.

Enable the pre-commit hook once per clone: `git config core.hooksPath .githooks`.

## Code style

- Kotlin follows `.editorconfig`: UTF-8, LF line endings, final newline, four-space indentation, 140-character line
  limit, explicit imports only, `ktlint_official` style via Spotless (ktlint 1.3.1).
- Run `./gradlew spotlessApply` before committing; `./gradlew spotlessCheck` must pass.
- `UpperCamelCase` for types, `lowerCamelCase` for functions and properties. Existing KDoc and comments are often
  Chinese; either language is fine, but keep the surrounding file consistent.
- Keep protocol constants, byte ordering and port numbers explicit. Do not block video, audio or UI threads on disk I/O.
- Do not run `./gradlew :app:updateLintBaseline` to silence a warning your change introduced; fix it, or explain why the
  exemption is intentional in the PR.

## Tests

- JUnit 4 tests live under `app/src/test/java/` and mirror the production package; name files `*Test.kt`. Add focused
  tests for protocol parsing, framing, crypto, state transitions and lifecycle / shutdown races.
- The guard tests in `app/src/test/java/com/mcarplay/app/architecture/` (dependency rules, log contract, source
  contracts) may be extended, never weakened or deleted. A new top-level package must be classified in
  `ArchitectureRulesTest`.
- If you change a log phrase, stage label or diagnostic code, update `tools/logbot/rules.py` and `LogContractTest` in the
  same commit.
- Python tools use `unittest`; add `tools/test_*.py` coverage for behaviour changes and keep `tools/logbot/rules.py` in
  sync with `diagnostics/` and `docs/architecture/DIAGNOSTICS.md`.
- Recorded vehicle replay fixtures (`*.jsonl`) are git-ignored and must not be committed or required by tests.

## Licensing

- CTLink is licensed under **GPL-3.0-only**. By contributing you agree that your contribution is distributed under the
  same license.
- Do not remove or alter `LICENSE`, `NOTICE`, `THIRD_PARTY_NOTICES.md`, `DISCLAIMER.md` or `docs/licenses/`. Upstream
  copyright and permission notices for `wangxso/mcarplay` / CarDeck (MIT) and `ezn24/DroidCar` (GPL-3.0-or-later,
  relicensed under §13) must stay intact.
- New dependencies must be license-compatible with GPL-3.0-only. Add them to `THIRD_PARTY_NOTICES.md`, and add the
  license text under `docs/licenses/` when it is not already covered there.
- Do not copy code from projects whose license is unknown or incompatible, and do not bundle any CarWith, CarLife,
  CarPlay receiver, OcarPlay or similar APK, private key, certificate or firmware image.

## Security and privacy

- Never commit `local.properties`, `keystore.properties`, keystores, `.env` files, pairing material, captures
  (`*.h264`, `*.pcap`), APKs, logs or replay fixtures. The pre-commit hook blocks most of these, but not everything.
- Support reports must stay redacted and are never uploaded automatically. Extend `DiagnosticRedactor` and its tests when
  adding report fields.
- Do not add new hard-coded device identifiers (Bluetooth MAC addresses, serials, hostnames). `util/PhoneIdentity.kt`
  contains one historical default and is not a precedent.
- Do not change `applicationId` (`com.ct5carwith.bridge`), `namespace` (`com.mcarplay.app`), the release signing key or
  the historical `mcarplay.*` Gradle property names as part of a cleanup.

## What is unlikely to be merged

- Changes to the verified connection path without a reproducible failure, a test or device evidence and a rollback plan.
- Renaming packages, modules or upstream-named files merely to remove the name `mcarplay`.
- Adding Gradle modules, flavors or minification to "tidy up" the project.
- Large unreviewable rewrites, or formatting-only churn across untouched files.
