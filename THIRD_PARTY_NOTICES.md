# Third-Party Notices

*Audit date: 2026-12-30 (Asia/Shanghai); notices aligned 2026-12-31. Baseline: `liuuuuug/CT5-CarWith-Bridge` @ `0205884`.*

This inventory lists **components actually declared in this repository**, plus
the source-code licenses preserved for upstream code. This project's
`GPL-3.0-only` license does **not** replace dependency or upstream licenses.
When redistributing source or binaries, retain `LICENSE`, `NOTICE`,
`THIRD_PARTY_NOTICES.md`, `DISCLAIMER.md` and `docs/licenses/`.

## 1. Upstream source code licenses (actually present)

| Upstream | Repository / author | License | Preserved text |
| --- | --- | --- | --- |
| CarDeck / wangxso/mcarplay | https://github.com/shaonialife/cardeck ; https://github.com/wangxso/mcarplay ; Copyright (c) 2026 lizhihua | MIT | `docs/licenses/CarDeck-MIT.txt` and full text in `NOTICE` |
| DroidCar | https://github.com/ezn24/DroidCar ; Copyright (C) 2026 ezn24 @ `dd100c2` (2026-12-28) | GPL-3.0-or-later (combined derivative released as GPL-3.0-only) | root `LICENSE` (verbatim GPL-3.0) and `docs/licenses/DroidCar-NOTICE.txt` |

DroidCar internal third-party ports **not included** in this distribution (do
not attribute them as sources of this repository): FT (Apache-2.0,
OneAboveAll1964, `carlife/` + `iccoa/`), AARE (GPL-3.0, prototux/AARE,
`aap/` + `aa/` + `carapp/`), aasdk proto (GPL-3.0-or-later, f1x.studio /
OpenCarDev), Morphe Manager (GPL-3.0) and Material Symbols / Material Icons
(Apache-2.0, Google LLC). See `NOTICE` section 1.3 for the line-level audit.

## 2. Android runtime dependencies (`app/build.gradle.kts`)

| Dependency | Version | License | Local text |
| --- | --- | --- | --- |
| androidx.core:core-ktx | 1.13.1 | Apache-2.0 | `docs/licenses/Apache-2.0.txt` |
| androidx.appcompat:appcompat | 1.7.0 | Apache-2.0 | `docs/licenses/Apache-2.0.txt` |
| androidx.viewpager2:viewpager2 | 1.1.0 | Apache-2.0 | `docs/licenses/Apache-2.0.txt` — declared in Gradle, **no reference in current source** (left in place pending a dependency audit) |
| androidx.recyclerview:recyclerview | 1.3.2 | Apache-2.0 | `docs/licenses/Apache-2.0.txt` — declared in Gradle, **no reference in current source** (left in place pending a dependency audit) |
| org.bouncycastle:bcprov-jdk18on | 1.78.1 | Bouncy Castle License (MIT-style) | `docs/licenses/Bouncy-Castle.txt` |
| org.jmdns:jmdns | 3.5.12 | Apache-2.0 (as declared in published Maven POM) | `docs/licenses/Apache-2.0.txt` |
| org.slf4j:slf4j-api | 2.0.7 | MIT | `docs/licenses/SLF4J-MIT.txt` — present for jmdns; this project has no direct SLF4J import |
| org.slf4j:slf4j-nop | 2.0.7 | MIT | `docs/licenses/SLF4J-MIT.txt` — runtime-only silent binding so jmdns does not warn about a missing binding |

Removed / historical dependency notice: earlier upstream releases used the
Shizuku API (MIT, Copyright (c) 2021 RikkaW), whose notice remains at
`docs/licenses/Shizuku-API-MIT.txt`; **Shizuku is no longer a Gradle
dependency of this build** and no Shizuku API code is included.

## 3. Test and instrumentation dependencies

| Dependency | Version | License | Local text |
| --- | --- | --- | --- |
| junit:junit | 4.13.2 | EPL-1.0 | `docs/licenses/JUnit-EPL-1.0.txt` |
| org.robolectric:robolectric | 4.14.1 | Apache-2.0 | `docs/licenses/Apache-2.0.txt` |
| org.robolectric:android-all-instrumented (`5.0.2_r3-robolectric-r0-i7`, `15-robolectric-12650502-i7`) | as declared in `app/build.gradle.kts` | Apache-2.0 (Android platform code) | `docs/licenses/Apache-2.0.txt` |
| org.json:json | 20240303 | Public domain / JSON-java notice | `docs/licenses/JSON-java-Public-Domain.txt` |
| androidx.test:core | 1.6.1 | Apache-2.0 | `docs/licenses/Apache-2.0.txt` |
| androidx.test.ext:junit | 1.2.1 | Apache-2.0 | `docs/licenses/Apache-2.0.txt` |
| androidx.test:monitor | 1.7.1 | Apache-2.0 | `docs/licenses/Apache-2.0.txt` |
| androidx.test:runner | 1.6.2 | Apache-2.0 | `docs/licenses/Apache-2.0.txt` |

## Trademarks and application icon artwork

`CarPlay` / `AirPlay` (Apple Inc.), `Cadillac` / `凯迪拉克` / `CT5` and the
Cadillac crest (General Motors LLC), `Xiaomi` / `小米` / `MI` / `CarWith`
(Xiaomi Corporation) and `Baidu CarLife` (Baidu, Inc.) are trademarks of
their respective owners. They appear here only as descriptive references to
the targeted hardware and software; no authorization or endorsement is
implied. The launcher icon is original vector artwork authored in this
repository and released under this project's GPL-3.0-only license; it is not
an official logo of any of the above rights holders. Full details in
`DISCLAIMER.md` and `NOTICE` section 4.

## 4. Build plugins, tooling and diagnostic scripts

| Component | Version | License |
| --- | --- | --- |
| Android Gradle Plugin | 8.7.3 | Apache-2.0 |
| Kotlin Gradle Plugin / Kotlin stdlib | 2.0.21 | Apache-2.0 |
| Gradle Wrapper / Gradle | 8.10.2 | Apache-2.0 |
| Spotless | 7.2.1 | Apache-2.0 |
| ktlint (via Spotless) | 1.3.1 | MIT | no bundled text; see https://github.com/pinterest/ktlint/blob/master/LICENSE |
| Python `cryptography` (`tools/requirements.txt`, diagnostic probe only, not an Android runtime dependency) | 50.0.2 | Apache-2.0 OR BSD-3-Clause | no bundled text; see https://github.com/pyca/cryptography/blob/main/LICENSE |
| Python `tzdata` (declared in `tools/requirements.txt` with a Windows-only platform marker; needed by `tools/compare_diagnostics.py` `zoneinfo`) | 2026.6 | Apache-2.0 | no bundled text; see https://github.com/python/tzdata/blob/main/LICENSE_APACHE |

Transitive dependencies are resolved by Gradle. To inspect the complete
resolved graph before a release, run:

```bash
./gradlew :app:dependencies --configuration releaseRuntimeClasspath
./gradlew :app:dependencies --configuration releaseUnitTestRuntimeClasspath
```

## 5. Protocol research acknowledgements (not code sources)

- [DiPlay](https://github.com/shihabal3amri/DiPlay): bench-test receiver used
  during upstream compatibility research; not bundled.
- [xcertplay](https://github.com/shilapi/xcertplay): receiver protocol
  research acknowledged by upstream; not bundled.
- catplay, OcarPlay, hypercar, CarPToCarL, orangecar: receiver / protocol
  reference projects discussed in `docs/`; **no code copied, no APK bundled**.
  Some of these projects are GPL-3.0; only behavioural observations were
  referenced under clean-room conditions, as recorded in
  `docs/history/RELATED-PROJECTS-2026-11-05.md` and `docs/history/HYPERCAR-REVIEW-2026-11-28.md`.

These acknowledgements do not claim ownership of third-party work or relicense
it. No CarWith, CarLife, OcarPlay, DiPlay or xcertplay APK, extracted private
key, certificate or firmware image belongs in the source distribution.
