# CTLink 开发路线

更新：2026-12-31。CTLink 是面向 Android 手机（HyperOS / CarWith 通道）的无线 CarPlay 发送端：手机侧通过 CarWith 取得车机画面、声音与触控，再以 CarPlay 发送端身份连接支持无线 CarPlay 的车机。

旧的多车型实施计划已归档到 [`docs/history/mcarplay-implementation-plan.md`](docs/history/mcarplay-implementation-plan.md)，其中的 PR 编号、分支和台架流程属于上游 `wangxso/mcarplay`，不再作为本仓库的路线依据。

## 1. 当前基线（v1.0.5）

| 项 | 状态 |
| --- | --- |
| 发布 | 当前发布 `v1.0.5`（2026-12-31，SETUP 500 自动重试 macAddress 候选，移除主页手填 Wi-Fi 地址入口）；此前 `v1.0.4`（AirPlay SETUP 本机 Wi-Fi 地址手动填写 + CT5 REAL_WIFI_MAC 单变量实验）、 `v1.0.3`（支持范围与身份加固）、 `v1.0.2`（移除硬编码蓝牙 MAC）、`v1.0.1`（工程整理版，含 `assets/legal/` 许可文件）、`v1.0.0`（初始正式版）；签名 APK 由 GitHub Actions 构建并发布到 `liuuuuug/CTLink` Release |
| 许可 | GPL-3.0-only；来源与第三方声明见 `NOTICE`、`THIRD_PARTY_NOTICES.md`、`docs/licenses/` |
| 直接基线 | `liuuuuug/CT5-CarWith-Bridge` @ `0205884`，另有 `wangxso/mcarplay`（MIT）与 `ezn24/DroidCar`（GPL-3.0-or-later）来源 |
| 实车验证 | 2024 款 Cadillac CT5 原厂车机（GM A2LL，1896×554）；HyperOS 4.0.5 / Android 17 手机连续投屏 5 分钟以上 |
| 兼容性结论边界 | 仅在上述单台车机与单台手机上实测通过；不声明其他车型、其他车机固件或其他手机可用 |

连接链路已经可用且已验证，**本仓库的后续工作默认不触碰已验证的连接行为**。

## 2. 锁定范围（改动需明确理由并单独评审）

- iAP2 配对与鉴权流程、Wi-Fi / AWDL 建链、AirPlay 流建立与恢复。
- CarWith / CarLife 本地通道的取得方式与投屏生命周期。
- `applicationId`（`com.ct5carwith.bridge`）、`namespace`（`com.mcarplay.app`）、正式签名与密钥。
- 已发布版本的数据结构与会话状态机语义。
- `app/src/test/.../architecture/` 下的架构护栏：可以补充，不得删减或放宽。

若确需改动以上内容，必须先在 issue 中说明现象、验证方式与回滚路径。

## 3. 已完成的工程整理

2026-12-31 的工程规范化轮次（只动文档、上传清单与仓库布局，不动 `app/` 源码）：

- 旧 `mcarplay` 实施计划归档到 `docs/history/`，根目录重建为 CTLink 自身路线（本文）。
- `AGENTS.md` 按真实源码重写：删除失效条目（AIDL、`capture/render/shizuku`、`standard` flavor 等），修正 `run-as` 包名，补充实际的包结构与测试门禁。
- `BUILD.md`、`keystore.properties.example`、`THIRD_PARTY_NOTICES.md`、`docs/development/GITHUB_SETUP.md`、`docs/development/UPDATES.md` 与当前构建/签名/更新机制对齐。
- `README.md`（英文）与 `README.zh-CN.md`（中文）拆分为两份内容一致的语言版本，CT5 实测状态写入两边。
- 新增 `CONTRIBUTING.md`；`NOTICE` 补充 CTLink 更名与 `v1.0.0` 发布说明。
- `docs/` 按 `architecture/ protocol/ development/ history/ assets/` 分层，并新增 `docs/README.md` 导航；`docs/licenses/` 保持原位。

## 4. 后续路线

按优先级排列，每一项单独提 PR，并各自附带门禁输出。

### P0 稳定性与回归

- 解决已知偶发失败用例 `StreamPipelineIntegrationTest.staleCarLifeEndedAfterRecoveryDoesNotStopNewSender`（测试替身共享列表的并发读写）。
- 补齐发布与打包链路的回归测试，避免再次出现「脚本未进源码包」一类只在发版时暴露的问题。
- 每次真机验证后把日志结论回写到 `docs/architecture/` 或 `docs/protocol/` 对应文档。

### P1 兼容性与诊断

- 只围绕 CT5 车机与 HyperOS 手机做兼容性收敛：车机固件差异、分辨率/密度差异、音频路由与暂停行为。
- 诊断导出链路保持脱敏优先；任何新增日志文本都需同步 `tools/logbot/rules.py` 并通过 `LogContractTest`。
- 其他车型或其他手机的报告以 issue 模板收集，未经实车验证不写入「已支持」列表。

### P2 工程健康

- `SessionController` 等大文件的职责拆分按 `docs/architecture/ARCHITECTURE-REFACTOR.md` 的分阶段路线推进，每阶段行为保持。
- 依赖清理（确认未使用的库后再移除）与构建配置收敛（版本目录、依赖声明）。
- 授权合规补齐：后续版本在 APK 内嵌 `LICENSE` / `NOTICE` / `DISCLAIMER.md`，或在 Release 正文固定附对应 tag 的源码链接。
- 文档按分层继续维护，过时结论直接改或在顶部加历史横幅，不静默删除。

## 5. 验收与门禁

每个 PR 必须通过：

```bash
./gradlew spotlessCheck :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease
python -m unittest discover -s tools -p 'test_*.py'
```

文档类改动同样需要跑上述门禁（至少 `spotlessCheck` 与 Python 单测），并核对 `git diff --stat` 不含预期之外的文件。

涉及连接行为的改动还必须附上实车或台架的验证记录（脱敏日志、复现步骤、回滚方式）。

## 6. 相关文档

- 架构与护栏：`AGENTS.md`、`docs/architecture/ARCHITECTURE-REFACTOR.md`
- 构建、签名与发布：`BUILD.md`、`docs/development/GITHUB_SETUP.md`、`docs/development/UPDATES.md`
- 诊断：`docs/architecture/DIAGNOSTICS.md`
- 文档导航：`docs/README.md`
