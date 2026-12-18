package com.fesu.renjana.utils

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import java.util.Locale

/**
 * Bilingual UI strings (English / Simplified Chinese) with a user-selectable
 * language: follow system (default), English, or Simplified Chinese.
 *
 * Call sites use [L] with both variants inline: `L("实例", "Instances")`.
 * Reading [L] inside a composable subscribes to [revision], so switching the
 * language recomposes the UI immediately. Non-Compose callers (toasts,
 * notifications, view models) simply read the current value.
 */
object I18n {

    enum class LanguageMode { FOLLOW_SYSTEM, ENGLISH, CHINESE }

    private const val PREFS = "renjana_i18n"
    private const val KEY_MODE = "language_mode"

    /** Bumped on every language change; read by [L] to drive recomposition. */
    val revision = mutableStateOf(0)

    var mode: LanguageMode = LanguageMode.FOLLOW_SYSTEM
        private set

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        mode = runCatching {
            LanguageMode.valueOf(prefs.getString(KEY_MODE, null) ?: LanguageMode.FOLLOW_SYSTEM.name)
        }.getOrDefault(LanguageMode.FOLLOW_SYSTEM)
    }

    fun setMode(context: Context, newMode: LanguageMode) {
        mode = newMode
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_MODE, newMode.name).apply()
        revision.value++
    }

    /** True when the effective UI language is Simplified Chinese. */
    val isChinese: Boolean
        get() = when (mode) {
            LanguageMode.CHINESE -> true
            LanguageMode.ENGLISH -> false
            LanguageMode.FOLLOW_SYSTEM ->
                Locale.getDefault().language.equals("zh", ignoreCase = true)
        }
}

/** Returns [zh] when the effective language is Chinese, otherwise [en]. */
fun L(zh: String, en: String): String {
    // Read the revision state so composables recompose on language switch.
    I18n.revision.value
    return if (I18n.isChinese) zh else en
}
