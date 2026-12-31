# CTLink

[English](README.md) | [简体中文](README.zh-CN.md)

Android → Cadillac CT5 原厂车机无线投屏桥接项目。

CTLink 是一个独立的社区项目：让 Android 手机（Xiaomi / HyperOS，经 CarWith 本地 CarLife 通道）以 CarPlay **手机端**身份连接
无线 CarPlay 车机，并针对 Cadillac CT5 原厂车机进行协议适配、连接稳定性与显示兼容性开发。本项目与任何上游项目都不存在
官方隶属关系。

> 本项目为实验性项目。目前只验证了下表中的单一车辆 / 手机组合，不代表其他车型、车机固件或手机可用。

## 支持范围

CTLink **不是**通用的 CarPlay 桥接软件，目前仅验证以下组合：

- **车机：** 2024 款 Cadillac CT5 原厂车机（General Motors **A2LL**，33 英寸曲面屏）。
- **手机：** 小米 / Redmi，HyperOS，且已安装 CarWith。
- **首次使用：** 在软件内填写**当前这台手机自己的**真实蓝牙 MAC，并在车机端完成这台手机的蓝牙配对与 Apple CarPlay（无线）授权；换手机时先在车机端删除旧手机配对。

其他车型（包括凯迪拉克 CT6 / O1SL_2 等）、其他车机固件版本及其他品牌手机**均不在支持范围内**，通常会在 `0x4300`/`0x4301` 或 AirPlay `SETUP` 阶段失败。适配新车机需要实车日志与独立的兼容性配置，见[问题反馈](#问题反馈)。

## 项目目标

- 实现 Android 手机与 Cadillac CT5 原厂车机之间的无线连接。
- 完成蓝牙 iAP2 连接及协议交互。
- 加入车机 Wi-Fi 网络并建立 CarWith / CarLife 会话。
- 在车机上显示手机导航画面，并支持触控与声音。
- 保持首次连接流程简单：**不自动重连**，断开后不会循环重连。
- 提高投屏会话稳定性，优化不同手机与车机分辨率下的画面适配。

## 技术架构

```text
Android Phone
     |
     | Bluetooth (iAP2 / RFCOMM)
     v
Wi-Fi transport (app-private network)
     |
     v
CarWith / CarLife + AirPlay protocol bridge
     |
     v
Video / Audio / HID
     |
     v
Cadillac CT5 OEM Head Unit
```

## 上游项目与致谢

本项目基于以下开源项目二次开发：

| 项目 | 原始仓库 | 来源说明 |
| --- | --- | --- |
| CT5-CarWith-Bridge（直接基线，源码包名 `mcarplay-ct5-source`） | https://github.com/liuuuuug/CT5-CarWith-Bridge | 整树基线 @ `0205884`，来源沿革见 `NOTICE` |
| mcarplay（及其上游 CarDeck） | https://github.com/wangxso/mcarplay | MIT |
| DroidCar（融合协议实现） | https://github.com/ezn24/DroidCar | GPL-3.0-or-later（依 §13 并入后整体以 GPL-3.0-only 发布） |

感谢原项目作者及开源社区的技术贡献。上游版权声明与许可文本均已保留，详情见
[LICENSE](LICENSE)、[NOTICE](NOTICE)、[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) 与 [DISCLAIMER.md](DISCLAIMER.md)。

## 测试环境

| 项目 | 测试环境 |
| --- | --- |
| 车辆 | 2024 款 Cadillac CT5（GM A2LL 车机，车机版本 6.0，1896×554 曲面屏） |
| 手机 | Redmi Turbo 5 Pro |
| Android | Android 17 |
| 系统 | HyperOS 4.0.5 |
| 车机端 | 原厂无线 CarPlay + CarWith / 百度 CarLife+ |

这是目前唯一完成实车验证的组合；其他基线组合见 [DISCLAIMER.md](DISCLAIMER.md)。
不代表已经兼容所有 CT5 配置、车机固件或其他车型。

## 当前功能与状态

**状态：** 实验性项目，当前发布版本 `v1.0.5`。

| 功能 | 当前状态 |
| --- | --- |
| 蓝牙设备连接 / iAP2 协议 | 已实现，需手动填写本机蓝牙地址 |
| Wi-Fi 应用专属网络 | 已实现，由软件请求加入车机热点 |
| CarWith / AirPlay 会话 | 已实现 |
| 导航画面显示与触控 | 已实现，高德地图可点击 |
| 视频传输 | 已实现，推荐两端 30 FPS |
| 声音选择 | 连接时可选「开启声音」或「仅视频（更流畅）」 |
| 长时间连续投屏 | 实车已验证连续投屏 5 分钟以上，仍在持续验证 |
| 自动重连 | **不启用**，断开后需手动重新连接 |
| 界面 | 仅「连接」「设置」两页，含三档主题（跟随系统 / 白天 / 黑夜） |
| 检查更新 | 固定读取 `liuuuuug/CTLink` 的 GitHub Releases |
| 诊断日志 | 导出时可选脱敏版或未脱敏版；运行日志仅含本次启动 |

## 推荐配置（实车实测）

1. **车机端屏幕校正**：车机进入 `设置 → 更多连接 → CarWith → 我的车 → 百度 CarLife+ → 投屏屏幕矫正`。
2. **车机端帧率**：进入车机 CarWith 设置，将默认 **20 FPS 改为 30 FPS**。若屏幕标尺挡住选项，可先临时调整标尺。
3. **屏幕标尺**：改完帧率后恢复为推荐值 **上 0、下 100、左 0、右 100**。
4. **手机软件端帧率**：进入 `设置 → 车机设置 → 显示 → 目标帧率`，设为 **30 FPS**。
   **车机端与手机端都需要设为 30 FPS**，只改一端无效。
5. **声音**：连接弹窗选「仅视频（更流畅）」更稳；「开启声音」需要「投屏」权限。
6. **帧率说明**：实测 60 FPS 模式下画面反而更容易卡顿，因此目前推荐两端 30 FPS。

### 连接与网络注意事项

- **本机蓝牙地址**：Android 11+ 无法直接读取真实 MAC，需先在系统设置中复制**当前这台手机自己的**蓝牙地址并填入软件，不能沿用旧手机或他人的地址；否则车机不会对 `0x4300` 返回确认，也不下发 `0x4301` 端点信息。换手机时请先在车机端删除旧手机配对，再进入「移动设备 → 添加新设备 → Apple CarPlay（无线）」完成新手机的配对与授权。
- **Wi-Fi 连接**：软件使用应用专属网络请求加入车机热点（连接时在系统弹窗确认），**不建议手动长期连接车机的无网热点**：
  手动连接可能使手机整机失去互联网。投屏走车机局域网，公网流量默认仍由手机移动数据承担。
- **权限**：按应用内引导开启通知、位置、麦克风、附近设备、后台弹出界面、悬浮窗，并将电池策略设为无限制。
- 详细图文步骤见项目文档。

## 已知问题

1. 车机偶发借用主屏（原车界面 / 语音 / 媒体弹窗），归还后需等待新的关键帧，可能出现约 0.6–1.1 秒停顿。
2. 60 FPS 模式下源端可能周期性掉速，推荐两端 30 FPS 并优先使用「仅视频」。
3. 电话接入及通话功能尚未经过充分测试。
4. 目前仅在上述测试设备上验证，其他手机、车型与车机固件不保证兼容。

以上问题正在通过实车日志和协议分析逐步排查。

## 下载与安装

请前往 GitHub Releases 下载对应版本 APK，并确认系统允许安装来自该来源的应用。
若手机装过旧的 debug 版本，请先卸载再安装正式签名包；之后的版本签名一致，可直接覆盖安装（连接页提供应用内更新）。

## 问题反馈

遇到连接失败、黑屏、自动断开等问题时，请提供：

- 手机型号和 Android 版本。
- 车型及车机系统版本。
- 软件版本号。
- 故障出现的具体阶段。
- **脱敏后**的诊断日志。
- 可重复的故障操作步骤。

导出日志时请选择**脱敏版**再对外分享；请勿上传真实蓝牙 MAC、Wi-Fi 密码、认证密钥和未经脱敏的设备信息。

## 文档

- [docs/README.md](docs/README.md) — 文档索引（架构、协议、开发、历史）
- [BUILD.md](BUILD.md) — 工具链、构建、签名与发布
- [CONTRIBUTING.md](CONTRIBUTING.md) — 贡献流程、格式、测试与许可要求
- [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md) — 当前基线、锁定范围与开发路线
- [CHANGELOG.md](CHANGELOG.md) — 版本说明

## 开源协议

本项目整体采用 GNU General Public License v3.0（GPL-3.0-only）。上游项目与第三方组件的原始版权声明及适用许可证继续保留。
详情见 [LICENSE](LICENSE)、[NOTICE](NOTICE) 与 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

## 免责声明

本项目为独立的开源技术研究和实验项目，未经 Apple、Cadillac、General Motors、Xiaomi 或 Baidu 官方授权、认可或背书。
CarPlay、AirPlay、Cadillac、CT5、小米 / CarWith、百度 CarLife 等名称属于各自权利人，文中仅作描述性引用；
应用图标为本项目独立绘制的原创矢量作品，非任何官方 logo。详见 [DISCLAIMER.md](DISCLAIMER.md)。

本项目不保证兼容所有车型、车机固件或 Android 设备。请仅在车辆安全停放时进行安装、连接和测试，请勿在驾驶过程中操作软件。
