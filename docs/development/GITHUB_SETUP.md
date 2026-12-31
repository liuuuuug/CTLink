# GitHub Upload and APK Builds

[中文 README](../../README.zh-CN.md) | [English README](../../README.md)

This document describes how CTLink is built and released from GitHub. The reference repository is
[`liuuuuug/CTLink`](https://github.com/liuuuuug/CTLink); fork maintainers repeat the same steps under their own account
(after changing `UpdateSource.REPOSITORY`, see [UPDATES.md](UPDATES.md)).

## Upload the source

1. Run `python3 tools/prepare_upload.py` from the repository root. It writes `dist/github-upload/` and
   `dist/mcarplay-source.zip` from an explicit allowlist, preserves file permissions, refuses symbolic links and skips
   caches, keystores, local SDK settings, reference APKs, logs and media captures. Keep personal fixtures and credentials
   outside source directories.
2. Create an empty GitHub repository and upload the contents of `dist/github-upload/` (or extract the ZIP first).
   Uploading the ZIP alone does not install the source or workflows.
3. `.github/workflows/`, `.gitignore`, `.gitattributes`, `.editorconfig`, the Gradle Wrapper JAR and both `gradlew`
   scripts must be included. Do not upload the enclosing folder as an extra directory: `README.md` must be at the
   repository root.
4. Commit the files. **Android CI** runs on branch pushes and pull requests; if Actions is disabled, enable it in the
   repository settings, or use **Actions → Android CI → Run workflow**.
5. After a successful run, download `CTLink-debug-<run number>` from **Artifacts** and extract the APK and
   `SHA256SUMS.txt`. No secrets are required for this.

> **Known issue:** `tools/prepare_upload.py` filters by extension and does not include `.sh`, so
> `.github/scripts/run-rgp07-rgp08.sh` is dropped from the bundle (this caused the first `v1.0.0` workflow failure).
> Before using the bundle, check that `dist/github-upload/.github/scripts/` exists; the fix is tracked separately.

## Configure stable signing

Choose your own release signing key and back it up. A debug-signed APK and a release-signed APK cannot update each other
directly; switching certificates requires uninstalling the old app, which can remove its local settings. The published
`v1.0.0` artifacts were signed with the `ctlink` key alias; keep using the same key and alias for every later release.

Generate a key outside the repository, using interactive password prompts:

```bash
mkdir -p "$HOME/ctlink-keys"
keytool -genkeypair -v -storetype JKS \
  -keystore "$HOME/ctlink-keys/ctlink-release.jks" \
  -alias ctlink -keyalg RSA -keysize 4096 -validity 10000
```

Encode the file for the `KEYSTORE_BASE64` secret:

```bash
# macOS: copy the encoded value to the clipboard, without printing it.
base64 -i "$HOME/ctlink-keys/ctlink-release.jks" | tr -d '\n' | pbcopy

# Linux: paste this output directly into the repository secret.
base64 -w 0 "$HOME/ctlink-keys/ctlink-release.jks"
```

Under **Settings → Secrets and variables → Actions → New repository secret**, add:

| Secret | Value used for `v1.0.0` |
| --- | --- |
| `KEYSTORE_BASE64` | Entire Base64-encoded keystore, not its path |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | `ctlink` (or your own alias for a fork) |
| `KEY_PASSWORD` | Password for that private key |

Secrets belong in **Secrets**, not repository variables or source files. The workflow restores the key into the runner's
temporary directory, verifies it with `keytool -list` and `-certreq`, and removes it in its final cleanup step. Pull
request builds never restore release-signing material.

For a local signed build, copy `keystore.properties.example` to `keystore.properties` (git-ignored) or set
`MCARPLAY_KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` in the environment, then run:

```bash
./gradlew -Pmcarplay.requireReleaseSigning=true :app:assembleRelease
```

Without a keystore, plain `./gradlew :app:assembleRelease` falls back to the debug certificate for local verification
only. Never publish such a build.

## Publish a release

Release gate: add the exact version entry to `CHANGELOG.md` and record the applicable device evidence in
`docs/history/CARWITH-ENTRY-FINDINGS.md` before pushing the tag. A tag push publishes immediately, and the in-app
updater offers prereleases by default.

1. Update `appVersionName` in `app/build.gradle.kts` for each new version.
2. Add the tag's exact `## [vX.Y.Z] - YYYY-MM-DD` heading (or `vX.Y.Z-test.N` for a prerelease) and non-empty release
   notes — English then Simplified Chinese — at the top of `CHANGELOG.md`. The **Signed APK** workflow runs
   `tools/release_notes.py` to extract that entry for the release body and rejects missing, empty or duplicate entries.
3. Commit and push the matching tag. The base version in the tag must equal `appVersionName`; a local unpushed tag does
   not trigger GitHub Actions.
4. **Signed APK** checks the tag, runs the Python tests and the Gradle gate (`spotlessCheck`, `testDebugUnitTest`,
   `lintDebug`, `assembleRelease` with `requireReleaseSigning`), verifies the signature, and publishes three assets to
   GitHub Releases:
   - `CTLink-<versionName>.apk`
   - `SHA256SUMS.txt`
   - `signing-certificate.txt` (`apksigner verify --print-certs`)
   Tags ending in `-test.N` are marked as prereleases; the APK keeps the base `appVersionName`.
5. Download the APK and check its SHA-256 and certificate fingerprint against your local keystore before distributing it.

Manual **Signed APK** runs upload artifacts only; they do not create a release when run on a branch. Reusing an existing
release tag does not overwrite its assets; publish a new version for an update. Signed artifacts are kept for 30 days;
release assets remain until removed from the release.

The optional `-Pmcarplay.buildNumber=N` suffix is for local signed development builds (`N` is 1–9999). Tag workflows use
the base version. Do not mix numbered development builds and stable builds of the same base version when testing Android
upgrade ordering.

Tag builds also record the release tag in `BuildConfig.RELEASE_TAG` for the [in-app updater](UPDATES.md). Keep the
`CTLink-<base>.apk` / `SHA256SUMS.txt` names and the same signing key. Forks must change `UpdateSource.REPOSITORY` before
distributing APKs that check for updates.

## 中文快速操作

发布前提：先在 `CHANGELOG.md` 添加精确版本条目，并在 `docs/history/CARWITH-ENTRY-FINDINGS.md` 记录对应设备证据，
之后才能推送标签。推送标签即自动发布，应用内更新默认包含预发布版本。

1. 首次建仓：执行 `python3 tools/prepare_upload.py`，上传 `dist/github-upload/` **里面的内容**（若使用 ZIP 先解压；
   不要遗漏隐藏目录 `.github/`）；注意先确认 `.github/scripts/run-rgp07-rgp08.sh` 已进入包内（见上方已知问题）。
2. 上传后进入 **Actions → Android CI → 成功运行 → Artifacts**，下载并解压测试 APK；此流程无需签名配置。
3. 固定签名：在仓库 **Actions Secrets** 中配置四项（`KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、
   `KEY_PASSWORD`），别名沿用 `ctlink`，并妥善备份私钥。
4. 修改 `appVersionName` 后推送匹配标签：`vX.Y.Z` 发布正式 Release，`vX.Y.Z-test.N` 发布测试预览版。
   提交前须在 `CHANGELOG.md` 添加对应标签的非空版本说明；发布正文自动取自这一节，产物为
   `CTLink-<versionName>.apk`、`SHA256SUMS.txt`、`signing-certificate.txt`。
5. 旧 debug 包与正式签名不同，首次切换需要卸载旧包；后续版本签名一致即可覆盖安装。

GitHub-hosted execution can only be confirmed after uploading this repository and running its workflows. Local
verification does not claim that a hosted run occurred.
