package com.legendsayantan.adbtools.lib

import android.content.Context

/**
 * Remembers which apps SoundMaster has muted (appops PLAY_AUDIO deny).
 *
 * SoundMaster mutes an app while it re-plays that app's audio. If SoundMaster stops without
 * cleaning up (crash, force stop, phone restart), the app used to stay muted. Anything saved
 * here gets unmuted again the next time Shizuku is available and SoundMaster isn't running.
 */
object MutedAppsStore {
    private const val PREFS = "soundmaster_muted"
    private const val KEY = "packages"

    @Synchronized
    fun add(context: Context, pkg: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val set = HashSet(prefs.getStringSet(KEY, null) ?: emptySet())
        // commit() so the entry survives even if the process dies right after muting
        if (set.add(pkg)) prefs.edit().putStringSet(KEY, set).commit()
    }

    @Synchronized
    fun remove(context: Context, pkg: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val set = HashSet(prefs.getStringSet(KEY, null) ?: emptySet())
        if (set.remove(pkg)) prefs.edit().putStringSet(KEY, set).commit()
    }

    @Synchronized
    fun all(context: Context): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return HashSet(prefs.getStringSet(KEY, null) ?: emptySet())
    }

    /**
     * Unmutes every app SoundMaster left muted. Entries that can't be restored yet
     * (for example because Shizuku isn't running) stay saved and are retried next time.
     */
    fun restoreAll(context: Context) {
        val appContext = context.applicationContext
        all(appContext).forEach { pkg ->
            ShizukuRunner.command(
                "appops set $pkg PLAY_AUDIO allow",
                object : ShizukuRunner.CommandResultListener {
                    override fun onCommandResult(output: String, done: Boolean) {
                        if (done) remove(appContext, pkg)
                    }

                    override fun onCommandError(error: String) {
                        // An uninstalled app can't be unmuted and doesn't need to be.
                        if (!isInstalled(appContext, pkg)) remove(appContext, pkg)
                    }
                })
        }
    }

    private fun isInstalled(context: Context, pkg: String): Boolean {
        return try {
            context.packageManager.getApplicationInfo(pkg, 0)
            true
        } catch (_: Exception) {
            false
        }
    }
}
