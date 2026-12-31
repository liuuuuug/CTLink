package com.mcarplay.app.net

import java.io.File
import java.net.Inet6Address
import java.net.InetAddress
import java.net.NetworkInterface

/**
 * 本机在车机热点上的 Wi-Fi MAC（会话 SETUP 的 `macAddress`）。
 *
 * 2026-11-02 艾瑞泽 8 车机日志：真 iPhone 在这里填自己的 Wi-Fi 地址（热点上的随机化地址），车机记为
 * `mAutoReConnectMacAddress`，用来把热点上的终端与会话对上；mcarplay 一直填占位 `aa:bb:cc:dd:ee:ff`。
 *
 * Android 11+ 普通应用拿不到硬件地址，依次尝试：手动填写（仅旧版本保存过的值，界面入口已移除）→
 * 接口硬件地址 → sysfs 直读 → 由 EUI-64 形式的链路本地 IPv6 反推，最后是占位值。
 * 随机化地址的本地管理位是置位的，与蓝牙地址的校验不同，这里必须接受。
 *
 * [candidates] 给出完整的候选顺序：SETUP 返回 500 时由客户端依次换下一个候选重发（只改 macAddress）。
 */
object WifiMacResolver {
    const val SOURCE_MANUAL = "手动填写"
    const val SOURCE_INTERFACE = "接口硬件地址"
    const val SOURCE_SYSFS = "sysfs"
    const val SOURCE_EUI64 = "链路本地 IPv6（EUI-64）"
    const val SOURCE_PLACEHOLDER = "占位值"

    /** catplay 沿用的占位值；不是任何手机的真实地址，手动填写也要丢弃。 */
    const val PLACEHOLDER_MAC = "aa:bb:cc:dd:ee:ff"

    data class Resolved(
        val mac: String,
        val source: String,
    )

    private val MAC_REGEX = Regex("(?i)\\b([0-9a-f]{2}:){5}[0-9a-f]{2}\\b")
    private val INTERFACE_NAME = Regex("[A-Za-z0-9_.-]{1,32}")

    /**
     * 与 [localAddress] 同一接口的 Wi-Fi MAC；须在后台线程调用。取不到真实值返回 null。
     *
     * @param manualMac 旧版本保存过的手动填写地址；合法时最优先。
     * @param allowDerivedEui64 false = REAL_WIFI_MAC 单变量实验：不采用 EUI-64 反推值，
     *   只接受手动填写或接口/sysfs 读到的真实值，取不到返回 null（调用方回退占位值）。
     */
    fun resolve(
        localAddress: InetAddress?,
        manualMac: String? = null,
        allowDerivedEui64: Boolean = true,
    ): Resolved? =
        candidates(localAddress, manualMac, allowDerivedEui64)
            .firstOrNull { it.source != SOURCE_PLACEHOLDER }

    /**
     * SETUP `macAddress` 的完整候选顺序（去重）：手动填写 → 接口硬件地址 → sysfs →
     * EUI-64 反推 → 占位值。末位恒为占位值，保证 SETUP 500 时总有「只改 macAddress」的下一个候选。
     * 须在后台线程调用。
     */
    fun candidates(
        localAddress: InetAddress?,
        manualMac: String? = null,
        allowDerivedEui64: Boolean = true,
    ): List<Resolved> {
        val out = ArrayList<Resolved>(5)

        fun add(
            mac: String?,
            source: String,
        ) {
            if (mac != null && out.none { it.mac == mac }) out += Resolved(mac, source)
        }
        add(manualMac?.let(::parseMac)?.takeUnless { it == PLACEHOLDER_MAC }, SOURCE_MANUAL)
        val nif = localAddress?.let { runCatching { NetworkInterface.getByInetAddress(it) }.getOrNull() }
        if (nif != null) {
            val name = nif.name
            add(runCatching { nif.hardwareAddress }.getOrNull()?.let(::formatMac), SOURCE_INTERFACE)
            if (name != null && INTERFACE_NAME.matches(name)) {
                add(runCatching { File("/sys/class/net/$name/address").readText() }.getOrNull()?.let(::parseMac), SOURCE_SYSFS)
            }
            if (allowDerivedEui64) {
                val addresses = runCatching { nif.inetAddresses.toList() }.getOrDefault(emptyList())
                add(addresses.firstNotNullOfOrNull(::macFromEui64), SOURCE_EUI64)
            }
        }
        out += Resolved(PLACEHOLDER_MAC, SOURCE_PLACEHOLDER)
        return out
    }

    /** 真实来源（手动填写 / 接口硬件地址 / sysfs）才算拿到真实 Wi-Fi MAC；EUI-64 反推只是近似。 */
    fun isRealSource(resolved: Resolved?): Boolean = resolved != null && resolved.source != SOURCE_EUI64

    /** 文本里第一个可用的单播 MAC，输出小写冒号格式。 */
    internal fun parseMac(text: String?): String? {
        val match = text?.let { MAC_REGEX.find(it)?.value } ?: return null
        val bytes = match.split(':').map { it.toInt(16).toByte() }.toByteArray()
        return formatMac(bytes)
    }

    /** 拒绝空值、全 0、系统占位 `02:00:00:00:00:00` 与组播地址；随机化（本地管理位）地址照收。 */
    internal fun formatMac(bytes: ByteArray?): String? {
        if (bytes == null || bytes.size != 6) return null
        if (bytes.all { it.toInt() == 0 }) return null
        if (bytes[0].toInt() and 0x01 != 0) return null
        val mac = bytes.joinToString(":") { "%02x".format(it.toInt() and 0xFF) }
        return mac.takeUnless { it == "02:00:00:00:00:00" }
    }

    /** `fe80::xxxx:xxff:fexx:xxxx` 反推 MAC（翻转 U/L 位）；随机接口标识的地址返回 null。 */
    internal fun macFromEui64(address: InetAddress): String? {
        if (address !is Inet6Address) return null
        val b = address.address
        if ((b[0].toInt() and 0xFF) != 0xFE || (b[1].toInt() and 0xC0) != 0x80) return null
        if ((b[11].toInt() and 0xFF) != 0xFF || (b[12].toInt() and 0xFF) != 0xFE) return null
        return formatMac(byteArrayOf((b[8].toInt() xor 0x02).toByte(), b[9], b[10], b[13], b[14], b[15]))
    }
}
