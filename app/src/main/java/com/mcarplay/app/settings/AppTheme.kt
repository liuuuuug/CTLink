package com.mcarplay.app.settings

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

/**
 * 界面主题模式：跟随系统 / 白天（浅色）/ 黑夜（深色）。
 *
 * `values/colors_ui.xml` 与 `values-night/colors_ui.xml` 已提供两套完整令牌，
 * `Theme.CarPlaySender` 继承 `Theme.AppCompat.DayNight.NoActionBar`；这里只负责
 * 把用户选择持久化并交给 [AppCompatDelegate.setDefaultNightMode]，由系统按 uiMode
 * 重建界面（状态栏/导航栏明暗由 `themes.xml` 与 `EdgeToEdge` 同步跟随）。
 *
 * 默认「跟随系统」，与项目原有的日夜间行为一致。车机桌面投影界面
 * （`Theme.CarDashboard`）是独立固定主题，不受本偏好影响。
 */
object AppTheme {
    enum class Mode(
        val storageValue: String,
        val nightMode: Int,
    ) {
        SYSTEM("system", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
        LIGHT("light", AppCompatDelegate.MODE_NIGHT_NO),
        DARK("dark", AppCompatDelegate.MODE_NIGHT_YES),
    }

    val DEFAULT = Mode.SYSTEM

    private const val PREFS = "settings"
    private const val KEY_THEME = "app_theme"

    fun current(context: Context): Mode = parse(prefs(context).getString(KEY_THEME, null))

    /** 进程启动时调用（[com.mcarplay.app.SenderApp.onCreate]），须早于任何 Activity 创建。 */
    fun applyAtStartup(context: Context) {
        AppCompatDelegate.setDefaultNightMode(current(context).nightMode)
    }

    /** 保存并立即应用；已打开的 Activity 由 AppCompat 按新 uiMode 重建。 */
    fun set(
        context: Context,
        mode: Mode,
    ) {
        prefs(context).edit().putString(KEY_THEME, mode.storageValue).apply()
        AppCompatDelegate.setDefaultNightMode(mode.nightMode)
    }

    fun parse(value: String?): Mode = Mode.entries.firstOrNull { it.storageValue == value } ?: DEFAULT

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
