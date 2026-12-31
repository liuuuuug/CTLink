# 构建与发布说明 / Build and Release Guide

*更新：2026-12-30（Asia/Shanghai）。上游直接基线：`liuuuuug/CT5-CarWith-Bridge` @ `0205884`（2026-12-27）。*

## 1. 环境要求

| 项 | 要求 |
| --- | --- |
| JDK | 17 或 21（`compileOptions` 为 Java 17） |
| Android SDK | platform 35、build-tools 35.0.0 |
| Gradle | Wrapper 8.10.2（无需单独安装） |
| Kotlin | 2.0.21 |
| 网络 | 首次构建需访问 Google Maven / Maven Central（Robolectric Android runtime 首次下载可能受代理影响） |

在 `local.properties` 中只写 Android SDK 路径：

```properties
sdk.dir=/path/to/android-sdk
```

> **警告**：`local.properties` 已被 `.gitignore` 排除，**不得提交、不得打进源码分发包**。
> 其中只应保留 `sdk.dir`；本项目已移除 `remote` 调试变体与远程桥，不再读取任何私有桥接配置。

## 2. 构建变体

本项目只有 `debug` / `release` 两个构建类型，包名 `com.ct5carwith.bridge`：

| 变体 | 用途 | 是否可公开 |
| --- | --- | --- |
| `debug` | 日常使用 / 测试 | 可以 |
| `release` | 正式发布（需第 4 节签名配置） | 可以（需完成第 5 节合规检查） |

## 3. 常用命令

```bash
# 排序 / 格式检查
./gradlew spotlessCheck

# 全量单元测试
./gradlew testDebugUnitTest

# 构建调试包
./gradlew assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk

# 构建发布包（需第 4 节签名配置）
./gradlew assembleRelease

# Lint
./gradlew lintDebug
```

## 4. 签名

发布签名从仓库外的 `keystore.properties` 或环境变量读取（格式见
`keystore.properties.example`）：

```properties
storeFile=/absolute/path/to/release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

或使用 `MCARPLAY_KEYSTORE_FILE`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`。
缺少签名时 release 退回 debug 签名，仅适合本地验证；传入
`-Pmcarplay.buildNumber=N` 或 `-Pmcarplay.requireReleaseSigning=true` 时
构建会强制要求正式签名并直接失败，防止误发 debug 签名包。
**任何 `.jks` / `.keystore` / `keystore.properties` 都不得入库。**

## 5. 公开分发前的合规检查（GPL-3.0-only）

1. **许可证与声明随包提供**：
   源码归档必须包含根目录 `LICENSE`（完整 GPL-3.0 文本）、`NOTICE`、
   `THIRD_PARTY_NOTICES.md`、`DISCLAIMER.md`、`BUILD.md` 与 `docs/licenses/`。
   APK 当前仅打包 `assets/changelog/CHANGELOG.md`，**尚未内嵌 LICENSE / NOTICE**；
   公开发布 APK 前须将 `LICENSE`、`NOTICE`、`DISCLAIMER.md` 加入 `assets/`
   （或在发布页显著提供并提供完整对应源代码的获取地址），以满足 GPLv3 第 4、6 条。
2. **源码与二进制对应**：公开的 APK 必须能由公开的对应 tag 源码复现；
   tag 公布时同时提供源码归档（Source distribution），不得仅提供 APK。
3. **敏感信息清理**：
   - `local.properties` 只写 `sdk.dir`，不得含任何云端桥地址、sharecode 或密钥；
   - 若历史上曾外发含预置地址的旧调试 APK，应轮换对应 sharecode 与 key；
   - 检查 `app/build/outputs/`、`*.apk`、`*.log`、`*.pcap*`、`reference/`、
     `*.jks`、`*.pem`、`*.key` 均不在发布归档内。
4. **上游声明保留**：不得删除 `NOTICE` 中的 `Copyright (c) 2026 lizhihua`
   MIT 声明、`Copyright (C) 2026 ezn24` 与 `docs/licenses/DroidCar-NOTICE.txt`。
5. **版本与日期**：在 `CHANGELOG.md` 与本文件记录上游基准 commit、修改日期与本次变更。

## 6. 来源与许可速查

- 直接基线：`liuuuuug/CT5-CarWith-Bridge` @ `0205884`（2026-12-27）
- 主要上游：`wangxso/mcarplay` ← `shaonialife/cardeck`（MIT，`Copyright (c) 2026 lizhihua`）
- 融合实现：`ezn24/DroidCar` @ `dd100c2`（2026-12-28，GPL-3.0-or-later）
- 本项目许可：**GPL-3.0-only**（完整文本见 `LICENSE`，来源明细见 `NOTICE`）
