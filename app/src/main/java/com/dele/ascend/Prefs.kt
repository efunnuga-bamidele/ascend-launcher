package com.dele.ascend

import android.content.Context

/** Everything ASCEND remembers lives on the phone, in private app storage. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("ascend", Context.MODE_PRIVATE)

    private fun str(key: String, def: String) = sp.getString(key, def) ?: def
    private fun put(key: String, v: String) = sp.edit().putString(key, v).apply()
    private fun lines(key: String): List<String> = str(key, "").split("\n").filter { it.isNotBlank() }
    private fun putLines(key: String, v: List<String>) = put(key, v.joinToString("\n"))

    var xp: Int
        get() = sp.getInt("xp", 0)
        set(v) = sp.edit().putInt("xp", v).apply()

    var playerName: String
        get() = str("name", "DELE")
        set(v) = put("name", v)

    /** "AUTO", "WORK" or "HOME" */
    var modeOverride: String
        get() = str("mode", "AUTO")
        set(v) = put("mode", v)

    var questDate: String
        get() = str("qdate", "")
        set(v) = put("qdate", v)

    var questDone: Set<String>
        get() = sp.getStringSet("qdone", emptySet())?.toSet() ?: emptySet()
        set(v) = sp.edit().putStringSet("qdone", v).apply()

    var streak: Int
        get() = sp.getInt("streak", 0)
        set(v) = sp.edit().putInt("streak", v).apply()

    var lastClearDate: String
        get() = str("lastclear", "")
        set(v) = put("lastclear", v)

    // ── Look ──
    var themeId: String
        get() = str("theme", "monarch")
        set(v) = put("theme", v)

    var iconStyle: String
        get() = str("iconStyle", "GLOSS")
        set(v) = put("iconStyle", v)

    var iconShape: String
        get() = str("iconShape", "ROUNDED")
        set(v) = put("iconShape", v)

    /** SYSTEM, PAGES (one of your images per page), SLIDESHOW or HIDDEN */
    var wallpaperMode: String
        get() = str("wallMode", "SYSTEM")
        set(v) = put("wallMode", v)

    var wallpaperUris: List<String>
        get() = lines("wallUris")
        set(v) = putLines("wallUris", v)

    /** Icon size in dp: 48, 56, 64 or 72. */
    var iconSize: Int
        get() = sp.getInt("iconSize", 56)
        set(v) = sp.edit().putInt("iconSize", v).apply()

    /** Built-in wallpaper design, or -1 to use the theme's own default. */
    var art: Int
        get() = sp.getInt("art", -1)
        set(v) = sp.edit().putInt("art", v).apply()

    /** OFF, CLOCK, STATUS or FOCUS */
    var coverStyle: String
        get() = str("cover", "OFF")
        set(v) = put("cover", v)

    /** Time zone of the second clock. */
    var city2: String
        get() = str("city2", "Africa/Lagos")
        set(v) = put("city2", v)

    var newsTopic: Int
        get() = sp.getInt("newsTopic", 0)
        set(v) = sp.edit().putInt("newsTopic", v).apply()

    // Last place the phone was seen, so weather still works before a new fix arrives.
    var lastLat: Double
        get() = str("lat", "").toDoubleOrNull() ?: WeatherApi.DEFAULT_LAT
        set(v) = put("lat", v.toString())

    var lastLon: Double
        get() = str("lon", "").toDoubleOrNull() ?: WeatherApi.DEFAULT_LON
        set(v) = put("lon", v.toString())

    var lastPlace: String
        get() = str("place", WeatherApi.DEFAULT_PLACE)
        set(v) = put("place", v)

    var hiddenWidgets: Set<String>
        get() = lines("hiddenWidgets").toSet()
        set(v) = putLines("hiddenWidgets", v.toList())

    // ── Apps ──
    /** Dock apps in order. Empty means "pick sensible defaults". */
    var dock: List<String>
        get() = lines("dock")
        set(v) = putLines("dock", v)

    /** Folders you created yourself. */
    var customFolders: List<String>
        get() = lines("folders")
        set(v) = putLines("folders", v)

    /** The folder you chose for an app, or null to let ASCEND decide. */
    fun folderOverride(pkg: String): String? {
        val v = sp.getString("g_$pkg", null) ?: return null
        // Older versions stored the built-in group's code name.
        return AppGroup.entries.firstOrNull { it.name == v }?.title ?: v
    }

    fun setFolderOverride(pkg: String, folder: String?) {
        if (folder == null) sp.edit().remove("g_$pkg").apply() else put("g_$pkg", folder)
    }

    fun usage(key: String): Int = sp.getInt("u_$key", 0)
    fun bumpUsage(key: String) = sp.edit().putInt("u_$key", usage(key) + 1).apply()

    fun pins(mode: Mode): Set<String> =
        sp.getStringSet("pins_${mode.name}", emptySet())?.toSet() ?: emptySet()

    fun togglePin(mode: Mode, key: String) {
        val cur = pins(mode)
        sp.edit().putStringSet("pins_${mode.name}", if (key in cur) cur - key else cur + key).apply()
    }

    // ── Widgets ──
    /** Each line is "1|text" (done) or "0|text". */
    var tasks: List<String>
        get() = lines("tasks")
        set(v) = putLines("tasks", v)

    /** Each line is "name|address". */
    var places: List<String>
        get() = lines("places")
        set(v) = putLines("places", v)

    var focusEndAt: Long
        get() = sp.getLong("focusEnd", 0L)
        set(v) = sp.edit().putLong("focusEnd", v).apply()

    var focusMinutes: Int
        get() = sp.getInt("focusMin", 25)
        set(v) = sp.edit().putInt("focusMin", v).apply()
}
