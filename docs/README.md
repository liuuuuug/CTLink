# CTLink 文档索引

本目录保存架构约定、协议资料、开发流程和历史调查记录。根目录的 `README.md` / `README.zh-CN.md` 是项目入口，
`BUILD.md`、`CONTRIBUTING.md`、`IMPLEMENTATION_PLAN.md`、`AGENTS.md` 是构建、贡献、路线与仓库规则。

## architecture/ — 现行架构与兼容性约定

| 文档 | 内容 |
| --- | --- |
| [ARCHITECTURE-REFACTOR.md](architecture/ARCHITECTURE-REFACTOR.md) | `SessionController` 分阶段拆分路线、依赖规则与每 PR 回归模板（现行契约） |
| [DIAGNOSTICS.md](architecture/DIAGNOSTICS.md) | 诊断报告内容、保留策略与错误码；与 `diagnostics/`、`tools/logbot/rules.py` 保持同步 |
| [RECEIVER-COMPATIBILITY.md](architecture/RECEIVER-COMPATIBILITY.md) | 兼容性修复策略（G0–G3 分级）与接收端例外规则 |
| [RECEIVER-AUTODETECT.md](architecture/RECEIVER-AUTODETECT.md) | 接收端能力探测与识别 |
| [AUTO-CONNECT.md](architecture/AUTO-CONNECT.md) | 自动连接 / 重连策略与限制 |
| [VEHICLE-COVERAGE.md](architecture/VEHICLE-COVERAGE.md) | 车型与车机覆盖情况 |
| [HYPEROS-PHONE-COMPATIBILITY.md](architecture/HYPEROS-PHONE-COMPATIBILITY.md) | HyperOS 手机侧兼容性记录与测试环境 |
| [UI-REDESIGN.md](architecture/UI-REDESIGN.md) | 界面重构记录与设计约束 |
| [AUDIO-DUCKING.md](architecture/AUDIO-DUCKING.md) | 音频闪避与混音行为 |

## protocol/ — 协议资料与回归记录

| 文档 | 内容 |
| --- | --- |
| [WIRED-CARPLAY.md](protocol/WIRED-CARPLAY.md) | 有线 CarPlay 相关调查记录 |
| [CARPLAY-IPHONE-SENDER-REFERENCE.md](protocol/CARPLAY-IPHONE-SENDER-REFERENCE.md) | 作为 CarPlay 手机端发送方的协议参考 |
| [CARPLAY-MEDIA-NAVIGATION-TLV.md](protocol/CARPLAY-MEDIA-NAVIGATION-TLV.md) | 媒体与导航 TLV 结构 |
| [CARWITH-4.0.4-ANALYSIS.md](protocol/CARWITH-4.0.4-ANALYSIS.md) | CarWith 4.0.4 行为分析 |
| [CARWITH-PIXEL5-PORT-RECOVERY-2026-11-06.md](protocol/CARWITH-PIXEL5-PORT-RECOVERY-2026-11-06.md) | Pixel 5 端口恢复记录 |
| [ARRIZO8-PROTOCOL-REGRESSION.md](protocol/ARRIZO8-PROTOCOL-REGRESSION.md) | 协议回归记录（其他车型实测，仅作参考） |

## development/ — 开发与发布流程

| 文档 | 内容 |
| --- | --- |
| [GITHUB_SETUP.md](development/GITHUB_SETUP.md) | 源码上传、签名密钥、Secrets 与标签发布流程 |
| [UPDATES.md](development/UPDATES.md) | 应用内更新机制、校验与隐私约束 |

## history/ — 历史调查与评审（归档）

这些文档记录特定日期的调查结论，保留原文与结论以便追溯来源；其中的车型结论、路径与流程可能已经过时。
需要更正时在顶部加说明或链接到现行文档，不静默改写结论。

| 文档 | 内容 |
| --- | --- |
| [CARWITH-ENTRY-FINDINGS.md](history/CARWITH-ENTRY-FINDINGS.md) | 按日期记录的设备侧证据与早期结论更正（也是发布前设备证据的登记处） |
| [CARPLAY-REVIEW-2026-11-01.md](history/CARPLAY-REVIEW-2026-11-01.md) | CarPlay 侧代码评审记录 |
| [HYPERCAR-REVIEW-2026-11-28.md](history/HYPERCAR-REVIEW-2026-11-28.md) | hypercar 参考项目评审 |
| [ORANGECAR-RESEARCH-2026-11-28.md](history/ORANGECAR-RESEARCH-2026-11-28.md) | orangecar 参考项目研究记录 |
| [RELATED-PROJECTS-2026-11-05.md](history/RELATED-PROJECTS-2026-11-05.md) | 相关开源项目与差异对比 |
| [mcarplay-implementation-plan.md](history/mcarplay-implementation-plan.md) | 旧 mcarplay 多车型实施计划（已归档，不再作为路线依据） |

## assets/ — 图片与图示

- [assets/branding/](assets/branding/README.md)：应用图标（SVG 与 512px 预览）
- [assets/diagrams/](assets/diagrams)：架构图（英文 / 中文）
- [assets/screenshots/](assets/screenshots)：界面截图与其他车型实测记录截图

## licenses/ — 第三方与上游许可文本

`licenses/` 保持原位（不随文档分层移动），由 `NOTICE` 与 `THIRD_PARTY_NOTICES.md` 直接引用：Apache-2.0、Bouncy Castle、
CarDeck-MIT、DroidCar-NOTICE、JSON-java、JUnit-EPL-1.0、SLF4J-MIT、Shizuku-API-MIT。

## 维护约定

- 现行结论写在 `architecture/` 或 `protocol/`；`history/` 只增不改结论。
- 移动或重命名文档后，用 `grep` 检查全仓相对链接与 `docs/...` 文本引用。
- 文档只描述仓库里真实存在的行为；改动代码时同步更新对应文档。
