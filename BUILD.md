# 构建与发布说明 / Build and Release Guide

*更新：2026-12-31（Asia/Shanghai）。当前发布：`v1.0.1`。上游直接基线：`liuuuuug/CT5-CarWith-Bridge` @ `0205884`（2026-12-27）。*

## 1. 环境要求

| 项 | 要求 |
| --- | --- |
| JDK | 21（`compileOptions` / `jvmTarget` 为 Java 17，Android Gradle Plugin 8.7.3 需要 JDK 17+，CI 与本地验证使用 JDK 21） |
| Android SDK | platform 35、build-tools 35.0.0 |
| Gradle | Wrapper 8.10.2（无需单独安装） |
| Kotlin | 2.0.21 |
| 设备 | `minSdk` 31，`targetSdk` 34 |
| 网络 | 首次构建需访问 Google Maven / Maven Central（Robolectric Android runtime 首次下载可能受代理影响） |

在 `local.properties` 中只写 Android SDK 路径：

```properties
sdk.dir=/path/to/android-sdk
```

> **警告**：`local.properties` 已被 `.gitignore` 排除，**不得提交、不得打进源码分发包**。
> 其中只应保留 `sdk.dir`。也可以改用环境变量 `ANDROID_HOME` / `JAVA_HOME`。

## 2. 包名与构建变体

本项目只有 `debug` / `release` 两个构建类型，没有 product flavor（早期 mcarplay 的 `standard` flavor 已删除）：

| 名称 | 值 | 说明 |
| --- | --- | --- |
| `namespace` | `com.mcarplay.app` | Kotlin 包名、`R` 与 `BuildConfig` 的包名 |
| `applicationId` | `com.ct5carwith.bridge` | 安装到手机上的包名，`adb`、`run-as`、导出组件都用它 |
| `versionName` | `1.0.1`（`appVersionName`） | 单一版本来源 |

`namespace` 与 `applicationId` 不一致是有意保留的历史结果，**不要为了统一而改名**：改 `applicationId` 会让所有已安装用户无法覆盖升级。
`app/src/standardDebug/` 与 `app/src/androidTestStandardDebug/` 是已删除 flavor 的遗留目录，现已清空并删除：其中
RGP08 探针服务（`ReconnectPrefsWarmService` / `ReconnectPrefsColdService`，非导出、仅 instrumentation 测试绑定）已迁到
`app/src/debug/`，`Rgp08CrossProcessPrefsTest` 已迁到 `app/src/androidTest/`，两者只进入 debug 与 androidTest 变体。

| 变体 | 用途 | 是否可公开 |
| --- | --- | --- |
| `debug` | 日常使用 / 测试（`versionName` 带 `-debug` 后缀） | 可以 |
| `release` | 正式发布（需第 4 节签名配置） | 可以（需完成第 5 节合规检查） |

## 3. 常用命令

```bash
# 门禁（与 CI 的 Check and assemble 步骤一致）
./gradlew spotlessCheck :app:testDebugUnitTest :app:lintDebug :app:assembleDebug

# 排序 / 格式检查与自动修复
./gradlew spotlessCheck
./gradlew spotlessApply

# 构建调试包
./gradlew :app:assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk

# 构建发布包（需第 4 节签名配置）
./gradlew -Pmcarplay.requireReleaseSigning=true :app:assembleRelease

# Lint（`abortOnError = true`，存量问题在 app/lint-baseline.xml 豁免）
./gradlew :app:lintDebug
./gradlew :app:updateLintBaseline   # 仅在有意豁免/清理基线时执行

# 诊断工具单测
python -m unittest discover -s tools -p 'test_*.py'

# 安装与调试日志（注意 applicationId 是 com.ct5carwith.bridge）
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell run-as com.ct5carwith.bridge cat files/main_debug.log
```

`-Pmcarplay.*`、`MCARPLAY_*` 等属性名是沿用下来的历史前缀，仍被构建脚本、钩子与 CI 读取，**不要重命名**。
`-Pmcarplay.buildNumber=N`（1..9999）会追加 `.N` 到 `versionName` 并占用 `versionCode` 低 4 位，且强制要求正式签名。

## 4. 签名

发布签名从仓库外的 `keystore.properties`（格式见 `keystore.properties.example`）或环境变量读取：

```properties
storeFile=/absolute/path/to/ctlink-release.jks
storePassword=...
keyAlias=ctlink
keyPassword=...
```

| 来源 | 变量 |
| --- | --- |
| `keystore.properties` | `storeFile` / `storePassword` / `keyAlias` / `keyPassword` |
| 环境变量 | `MCARPLAY_KEYSTORE_FILE` / `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD` |

已发布 `v1.0.0` 使用的密钥别名是 **`ctlink`**（RSA 4096，JKS，validity 10000）；改名会让后续版本无法被旧版本覆盖安装。
仓库内没有、也不应该有 `*.jks`、`*.keystore`、`keystore.properties`；正式密钥与密码保存在仓库外的备份位置和
GitHub Actions Secrets（`KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`，详见
`docs/development/GITHUB_SETUP.md`）。

签名缺省行为（`app/build.gradle.kts` 中的 check）：

- 四个字段齐全 → `release` 使用正式密钥。
- 四个字段不全且**没有**传 `-Pmcarplay.buildNumber` 或 `-Pmcarplay.requireReleaseSigning=true` → `release` 回退到 debug 证书，仅适合本地验证/fork 自测，**不得发布**。
- 传了构建号或 `requireReleaseSigning=true` 但缺密钥 → 构建直接失败，避免流出 debug 签名的「正式版」。

用 `apksigner` 确认证书不是 `Android Debug`：

```bash
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --print-certs app/build/outputs/apk/release/app-release.apk
```

## 5. 应用内更新与 GitHub 发布流程

应用内「检查更新」固定读取 `liuuuuug/CTLink` 的公开 GitHub Releases（`UpdateSource.REPOSITORY`，见
`app/src/main/java/com/mcarplay/app/update/GitHubRelease.kt`）；fork 分发前必须改成自己的仓库。更新下载、校验与安装约束见
`docs/development/UPDATES.md`。

GitHub Actions 工作流（`.github/workflows/`）：

| 文件 | 触发 | 作用 |
| --- | --- | --- |
| `android-ci.yml` | push / PR（忽略 `*.md`、`docs/**` 等纯文档路径） | Python 单测 → `spotlessCheck :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` → 上传 debug APK 与 `SHA256SUMS.txt` |
| `android-release.yml` | 推送 `v*` 标签（`Signed APK`） | 校验标签与 `appVersionName` 一致 → Python 单测 → Gradle 门禁 → 用 Secrets 还原签名并构建 `assembleRelease(requireReleaseSigning)` → 校验签名 → 发布 GitHub Release |
| `android-instrumentation.yml` | push / PR 且改动 `app/**`、`gradle/**`、构建脚本或工作流自身（纯文档提交跳过） | 在模拟器上跑 RGP07 / RGP08 蓝牙重连偏好进程测试（macOS Intel runner，约 45 分钟；目标包名 `com.ct5carwith.bridge`，测试 APK `com.ct5carwith.bridge.test`） |

发布步骤：

1. 修改 `app/build.gradle.kts` 的 `appVersionName`。
2. 在 `CHANGELOG.md` 顶部加入同名条目（英文在前、简体中文在后、含验证行）；`tools/release_notes.py` 会提取它作为 Release 正文，缺失、为空或重复都会使工作流失败。
3. 提交并推送匹配标签（`v1.0.1` 正式版，`v1.0.1-test.1` 为预发布）。本地未推送的标签不会触发构建。
4. 标签构建产出三个资产：`CTLink-<versionName>.apk`、`SHA256SUMS.txt`、`signing-certificate.txt`；下载后先核对哈希与证书指纹。
5. 手动在分支上运行 `Signed APK` 只上传构建产物，不创建 Release；已存在的 Release 资产不会被覆盖，发新版请递增版本。

发布密钥由 GitHub Actions Secrets 提供，工作流在 runner 临时目录还原并在收尾步骤删除；PR 构建不会接触签名材料。

## 6. 公开分发前的合规检查（GPL-3.0-only）

1. **许可证与声明随包提供**：
   源码归档必须包含根目录 `LICENSE`（完整 GPL-3.0 文本）、`NOTICE`、
   `THIRD_PARTY_NOTICES.md`、`DISCLAIMER.md`、`BUILD.md` 与 `docs/licenses/`。
   自 `bundleRootAssets` 构建任务起，APK 在构建时把根目录 `LICENSE`、`NOTICE`、`DISCLAIMER.md`、
   `THIRD_PARTY_NOTICES.md` 原样打进 `assets/legal/`（与 `assets/changelog/CHANGELOG.md` 同一任务生成）；
   已发布的 `v1.0.0` 及更早 APK 未内嵌这些文件，其发布页以对应 tag 源码链接满足 GPLv3 第 4、6 条。
2. **源码与二进制对应**：公开的 APK 必须能由公开的对应 tag 源码复现；tag 公布时同时提供源码归档，不得仅提供 APK。
3. **敏感信息清理**：
   - `local.properties` 只写 `sdk.dir`，不得含任何地址、sharecode 或密钥；
   - 若历史上曾外发含预置地址的旧调试 APK，应轮换对应 sharecode 与 key；
   - 检查 `app/build/outputs/`、`*.apk`、`*.log`、`*.pcap*`、`reference/`、
     `*.jks`、`*.pem`、`*.key` 均不在发布归档内。
4. **上游声明保留**：不得删除 `NOTICE` 中的 `Copyright (c) 2026 lizhihua`
   MIT 声明、`Copyright (C) 2026 ezn24` 与 `docs/licenses/DroidCar-NOTICE.txt`。
5. **版本与日期**：在 `CHANGELOG.md` 与本文件记录上游基准 commit、修改日期与本次变更。

## 7. 来源与许可速查

- 直接基线：`liuuuuug/CT5-CarWith-Bridge` @ `0205884`（2026-12-27），CTLink 在其上更名并整理
- 主要上游：`wangxso/mcarplay` ← `shaonialife/cardeck`（MIT，`Copyright (c) 2026 lizhihua`）
- 融合实现：`ezn24/DroidCar` @ `dd100c2`（2026-12-28，GPL-3.0-or-later，依 §13 并入 GPL-3.0-only）
- 本项目许可：**GPL-3.0-only**（完整文本见 `LICENSE`，来源明细见 `NOTICE` 与 `THIRD_PARTY_NOTICES.md`）
