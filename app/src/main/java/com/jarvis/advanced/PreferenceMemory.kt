package com.jarvis.advanced

import android.content.Context

/**
 * Small on-device preference memory. Data stays in the app's private storage.
 * This is a local foundation, not a substitute for conversational AI memory.
 */
object PreferenceMemory {
    private const val FILE = "jarvis_preference_memory"
    private const val KEY_ITEMS = "items"

    fun remember(context: Context, preference: String): String {
        val value = preference.trim().take(240)
        if (value.isBlank()) return "Nisam čuo što želiš da zapamtim."
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val items = prefs.getStringSet(KEY_ITEMS, emptySet())?.toMutableSet() ?: mutableSetOf()
        items.add(value)
        prefs.edit().putStringSet(KEY_ITEMS, items).apply()
        return "Zapamtio sam: $value."
    }

    fun recall(context: Context): List<String> {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_ITEMS, emptySet())?.toList()?.sorted() ?: emptyList()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
