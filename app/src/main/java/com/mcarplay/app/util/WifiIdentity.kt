package com.mcarplay.app.util

import android.content.Context

/**
 * 「本机 Wi-Fi 地址」手动填写值的存储（旧版本入口已移除，仅保留读取与校验）。
 *
 * 与 [PhoneIdentity]（蓝牙 MAC，供 iAP2 0x4300 / 0x4E0E / mDNS TXT id / AirPlay `deviceID`）
 * 分开存放：蓝牙 MAC 与 Wi-Fi MAC 是两个字段，不能混填。
 *
 * 背景：Android 11+ 读不到 Wi-Fi 接口硬件地址，[com.mcarplay.app.net.WifiMacResolver] 会依次退回
 * sysfs、由链路本地 IPv6（EUI-64）反推，最后是占位值。v1.0.5 起 SETUP 500 由客户端自动按候选顺序
 * 重试（只改 macAddress），普通用户无需填写；旧版本保存过的值仍作为候选链第一位生效。
 *
 * 与蓝牙地址不同，车机热点上看到的多是系统随机化地址（本地管理位置位），校验必须接受它。
 */
object WifiIdentity {
    private val HEX12 = Regex("[0-9A-Fa-f]{12}")

    /** 明确不是「手机在车机热点上的真实地址」的输入：全 0、广播、系统占位与 AirPlay 占位值。 */
    private val REJECTED =
        setOf(
            "00:00:00:00:00:00",
            "ff:ff:ff:ff:ff:ff",
            "02:00:00:00:00:00",
            "aa:bb:cc:dd:ee:ff",
        )

    /** 已保存的手动值；未填写或文件读失败返回 null。 */
    fun manualMac(context: Context): String? =
        runCatching { prefs(context).getString(KEY_MANUAL, null) }
            .getOrNull()
            ?.let(::normalizeMac)

    /** 保存手动值；传 null 清除。输入非法时返回 null 且不改动已保存值。 */
    fun setManualMac(
        context: Context,
        input: String?,
    ): String? {
        val normalized = input?.let(::normalizeMac)
        if (input != null && normalized == null) return null
        prefs(context)
            .edit()
            .apply {
                if (normalized == null) remove(KEY_MANUAL) else putString(KEY_MANUAL, normalized)
            }.apply()
        return normalized
    }

    /**
     * 接受 `AA:BB:CC:DD:EE:FF`、`aa-bb-…`、空格/点分隔或 12 位连续十六进制，输出小写冒号格式
     * （与 [com.mcarplay.app.net.WifiMacResolver] 自动解析结果同格式）。
     *
     * 拒绝组播（首字节最低位置位）、全 0、全 F、`02:00:00:00:00:00` 与占位 `aa:bb:cc:dd:ee:ff`；
     * 本地管理位（`0x02`）照收——随机化 Wi-Fi 地址正是这种形态。
     */
    fun normalizeMac(input: String): String? {
        val hex = input.trim().replace(Regex("[:\\-\\s.]"), "")
        if (!HEX12.matches(hex)) return null
        val mac = hex.lowercase().chunked(2).joinToString(":")
        val first = mac.substring(0, 2).toInt(16)
        if (first and 0x01 != 0) return null
        if (mac in REJECTED) return null
        return mac
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private const val PREFS = "wifi_identity"
    private const val KEY_MANUAL = "manual_wifi_mac"
}
