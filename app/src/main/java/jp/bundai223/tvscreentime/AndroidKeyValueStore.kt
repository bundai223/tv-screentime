package jp.bundai223.tvscreentime

import android.content.Context
import jp.bundai223.tvscreentime.core.KeyValueStore

/** Android-backed storage for the domain key/value preferences. */
class AndroidKeyValueStore(context: Context) : KeyValueStore {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun get(key: String): String? = preferences.getString(key, null)

    override fun put(key: String, value: String) {
        preferences.edit().putString(key, value).apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "tv_screentime"
    }
}
