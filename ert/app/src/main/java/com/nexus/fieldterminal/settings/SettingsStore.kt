package com.nexus.fieldterminal.settings

import android.content.Context

/** Preferencias locales. Se ampliara en la Fase 14. */
object SettingsStore {
    private const val PREFS = "ert_prefs"
    private const val KEY_ANIMATIONS = "animations_enabled"

    fun animationsEnabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ANIMATIONS, true)

    fun historyEnabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("gps_history", false)

    fun setHistoryEnabled(ctx: Context, on: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("gps_history", on).apply()
    }

    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun offlinePack(ctx: Context): String? = sp(ctx).getString("offline_pack", null)
    fun setOfflinePack(ctx: Context, n: String?) { sp(ctx).edit().putString("offline_pack", n).apply() }
    fun offlineMode(ctx: Context) = sp(ctx).getBoolean("offline_mode", false)
    fun setOfflineMode(ctx: Context, v: Boolean) { sp(ctx).edit().putBoolean("offline_mode", v).apply() }

    fun voice(ctx: Context) = sp(ctx).getBoolean("voice", false)
    fun setVoice(ctx: Context, v: Boolean) { sp(ctx).edit().putBoolean("voice", v).apply() }
    fun str(ctx: Context, k: String): String = sp(ctx).getString(k, "") ?: ""
    fun setStr(ctx: Context, k: String, v: String) { sp(ctx).edit().putString(k, v).apply() }

    fun setAnimationsEnabled(ctx: Context, enabled: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ANIMATIONS, enabled).apply()
    }
}
