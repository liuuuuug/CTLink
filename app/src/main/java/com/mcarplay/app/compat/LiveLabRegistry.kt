package com.mcarplay.app.compat

/**
 * CT5 / GM A2LL 单变量实验的固化配置（原云端调试桥的调控注册表）。
 *
 * 2026-12-30 起远程调试与云端桥已整体移除，原先可由桥接命令改写的变量
 * 全部固化为当时实车验证过的取值，协议行为与之前保持一致：
 *  - 会话内 marker 重识别关闭（实验 A）：避免把已 RECORD 的会话打回 iAP2 重建；
 *  - GM 双 group、等待窗口、MFi 应答要求保持不变；
 *  - 画质超采样 1：保持 CarWith 原生 1896×554 透传。
 */
object LiveLabRegistry {
    val markerRenegotiate: Boolean = true

    val gmDualGroup: Boolean = true

    val startSessionWaitMs: Int = 8_000

    /** MFi 严格认证实验开关；保持 false = 维持既有已验证行为。 */
    val mfiRequireResponse: Boolean = false

    /** CT5/A2LL 会话内 marker 重识别（实验 A 默认关闭）。 */
    val sessionRestartOnMarker: Boolean = false

    /** CT5/A2LL 画质超采样倍率（1 = 精确几何透传）。 */
    val ct5VideoSupersample: Int = 1
}
