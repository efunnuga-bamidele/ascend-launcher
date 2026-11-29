package com.dele.ascend

import android.content.Context

/** Everything ASCEND remembers lives on the phone, in private app storage. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("ascend", Context.MODE_PRIVATE)

    var xp: Int
        get() = sp.getInt("xp", 0)
        set(v) = sp.edit().putInt("xp", v).apply()

    var playerName: String
        get() = sp.getString("name", "DELE") ?: "DELE"
        set(v) = sp.edit().putString("name", v).apply()

    /** "AUTO", "WORK" or "HOME" */
    var modeOverride: String
        get() = sp.getString("mode", "AUTO") ?: "AUTO"
        set(v) = sp.edit().putString("mode", v).apply()

    var questDate: String
        get() = sp.getString("qdate", "") ?: ""
        set(v) = sp.edit().putString("qdate", v).apply()

    var questDone: Set<String>
        get() = sp.getStringSet("qdone", emptySet())?.toSet() ?: emptySet()
        set(v) = sp.edit().putStringSet("qdone", v).apply()

    var streak: Int
        get() = sp.getInt("streak", 0)
        set(v) = sp.edit().putInt("streak", v).apply()

    var lastClearDate: String
        get() = sp.getString("lastclear", "") ?: ""
        set(v) = sp.edit().putString("lastclear", v).apply()

    var themeId: String
        get() = sp.getString("theme", "monarch") ?: "monarch"
        set(v) = sp.edit().putString("theme", v).apply()

    var themedIcons: Boolean
        get() = sp.getBoolean("themedIcons", true)
        set(v) = sp.edit().putBoolean("themedIcons", v).apply()

    var wallpaper: Boolean
        get() = sp.getBoolean("wallpaper", true)
        set(v) = sp.edit().putBoolean("wallpaper", v).apply()

    /** Dock apps in order. Empty means "pick sensible defaults". */
    var dock: List<String>
        get() = (sp.getString("dock", "") ?: "").split("\n").filter { it.isNotBlank() }
        set(v) = sp.edit().putString("dock", v.joinToString("\n")).apply()

    fun groupOverride(pkg: String): AppGroup? =
        sp.getString("g_$pkg", null)?.let { name -> AppGroup.entries.firstOrNull { it.name == name } }

    fun setGroupOverride(pkg: String, group: AppGroup) =
        sp.edit().putString("g_$pkg", group.name).apply()

    fun usage(key: String): Int = sp.getInt("u_$key", 0)
    fun bumpUsage(key: String) = sp.edit().putInt("u_$key", usage(key) + 1).apply()

    fun pins(mode: Mode): Set<String> =
        sp.getStringSet("pins_${mode.name}", emptySet())?.toSet() ?: emptySet()

    fun togglePin(mode: Mode, key: String) {
        val cur = pins(mode)
        sp.edit().putStringSet("pins_${mode.name}", if (key in cur) cur - key else cur + key).apply()
    }
}
