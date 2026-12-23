/*
 * Zhihu++ - Free & Ad-Free Zhihu client for all platforms.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation (version 3 only).
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.platform

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.github.zly2006.zhihu.data.currentAndroidApplicationContext
import com.github.zly2006.zhihu.viewmodel.filter.KeywordSemanticMatcher
import com.github.zly2006.zhihu.viewmodel.filter.androidKeywordSemanticMatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.io.files.Path
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArraySet

actual val platformBottomBarItemLimit: Int? = 5

actual val platformName: String = "Android"

actual val isJvm: Boolean = false

actual val isNative: Boolean = false

actual val defaultAnswerSwitchMode: String = "vertical"

actual fun platformSettingsStore(): SettingsStore = androidSettingsStore(currentAndroidApplicationContext())

actual fun appPrivateDirectory(): Path = Path(currentAndroidApplicationContext().filesDir.absolutePath)

actual val platformKeywordSemanticMatcher: KeywordSemanticMatcher?
    get() = if (isBlocklistNlpSupported) androidKeywordSemanticMatcher else null

actual val platformSemanticRuntimeGeneration: StateFlow<Long> = MutableStateFlow(0L).asStateFlow()

private const val PREFERENCE_NAME = "com.github.zly2006.zhihu_preferences"

private class CachedAndroidSettingsStore(
    val appContext: Context,
    val store: AndroidSettingsStore,
)

@Volatile
private var cachedAndroidSettingsStore: CachedAndroidSettingsStore? = null

private val androidSettingsStoreLock = Any()

fun androidSettingsStore(context: Context): SettingsStore {
    val appContext = context.applicationContext ?: context
    val cached = cachedAndroidSettingsStore
    if (cached != null && cached.appContext === appContext) {
        return cached.store
    }
    return synchronized(androidSettingsStoreLock) {
        val current = cachedAndroidSettingsStore
        if (current != null && current.appContext === appContext) {
            current.store
        } else {
            val preferences = appContext.getSharedPreferences(PREFERENCE_NAME, Context.MODE_PRIVATE)
            AndroidSettingsStore(preferences).also { created ->
                cachedAndroidSettingsStore = CachedAndroidSettingsStore(appContext, created)
            }
        }
    }
}

private class AndroidSettingsStore(
    private val preferences: SharedPreferences,
) : SettingsStore() {
    private class KeyChangeObserver(
        val onChanged: (String) -> Unit,
    )

    private val cache = ConcurrentHashMap<String, SettingValue>()
    private val listeners = CopyOnWriteArraySet<KeyChangeObserver>()

    // Android 用 WeakHashMap 保存监听器；由单例持有强引用以同步外部修改并统一扇出通知。
    private val preferenceChangeListener =
        SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (key == null) {
                synchronized(preferences) {
                    reloadCacheLocked(prefs)
                }
                return@OnSharedPreferenceChangeListener
            }
            synchronized(preferences) {
                syncKeyLocked(prefs, key)
            }
            listeners.forEach { it.onChanged(key) }
        }

    init {
        synchronized(preferences) {
            preferences.registerOnSharedPreferenceChangeListener(preferenceChangeListener)
            reloadCacheLocked(preferences)
        }
    }

    // 平台类型只在适配器解码；类型错配交由 common getter 返回默认值。
    private fun valueOf(value: Any?): SettingValue? = when (value) {
        null -> null
        is Boolean -> SettingValue.BooleanValue(value)
        is Int -> SettingValue.IntValue(value)
        is Long -> SettingValue.LongValue(value)
        is Float -> SettingValue.FloatValue(value.toRawBits())
        is String -> SettingValue.StringValue(value)
        is Set<*> -> SettingValue.StringSetValue(value.map { it as String }.toSet())
        else -> error("Unsupported SharedPreferences value type")
    }

    private fun SharedPreferences.Editor.putValue(key: String, value: SettingValue) {
        when (value) {
            is SettingValue.BooleanValue -> putBoolean(key, value.value)
            is SettingValue.IntValue -> putInt(key, value.value)
            is SettingValue.LongValue -> putLong(key, value.value)
            is SettingValue.FloatValue -> putFloat(key, value.value)
            is SettingValue.StringValue -> putString(key, value.value)
            is SettingValue.StringSetValue -> putStringSet(key, value.value.toSet())
        }
    }

    private fun reloadCacheLocked(prefs: SharedPreferences) {
        cache.clear()
        prefs.all.forEach { (key, rawValue) ->
            valueOf(rawValue)?.let { cache[key] = it }
        }
    }

    private fun matchesPreference(prefs: SharedPreferences, key: String, expected: SettingValue): Boolean = try {
        when (expected) {
            is SettingValue.BooleanValue -> prefs.getBoolean(key, !expected.value) == expected.value
            is SettingValue.IntValue -> prefs.getInt(key, expected.value xor 1) == expected.value
            is SettingValue.LongValue -> prefs.getLong(key, expected.value xor 1L) == expected.value
            is SettingValue.FloatValue -> prefs.getFloat(key, if (expected.bits == 0) 1f else 0f).toRawBits() == expected.bits
            is SettingValue.StringValue -> prefs.getString(key, null) == expected.value
            is SettingValue.StringSetValue -> prefs.getStringSet(key, null) == expected.value
        }
    } catch (_: ClassCastException) {
        false
    }

    private fun syncKeyLocked(prefs: SharedPreferences, key: String) {
        if (!prefs.contains(key)) {
            cache.remove(key)
            return
        }
        val cached = cache[key]
        if (cached != null && matchesPreference(prefs, key, cached)) {
            return
        }
        val externalValue = valueOf(prefs.all[key])
        if (externalValue == null) {
            cache.remove(key)
        } else {
            cache[key] = externalValue
        }
    }

    override fun readValue(key: String): SettingValue? = cache[key]

    override fun <T> readBatch(read: SettingsReader.() -> T): T = read()

    override fun commit(updates: Map<String, SettingValue?>) = synchronized(preferences) {
        val normalized = updates.mapValues { (_, value) ->
            if (value is SettingValue.StringSetValue) value.copy(value = value.value.toSet()) else value
        }
        val changed = normalized.filter { (key, value) -> cache[key] != value }
        if (changed.isEmpty()) return@synchronized
        changed.forEach { (key, value) ->
            if (value == null) cache.remove(key) else cache[key] = value
        }
        // 一个 Editor 原子发布整批内存值；仍沿用 SharedPreferences 的异步落盘语义。
        preferences.edit {
            changed.forEach { (key, value) -> if (value == null) remove(key) else putValue(key, value) }
        }
    }

    override fun readEntries(): Map<String, SettingValue> = cache.toMap()

    override fun removeByPrefix(prefix: String) = synchronized(preferences) {
        val removals = cache.keys
            .filter { it.startsWith(prefix) }
            .associateWith { null }
        if (removals.isNotEmpty()) {
            commit(removals)
        }
    }

    override fun observeKeyChanges(onChanged: (String) -> Unit): AutoCloseable {
        val observer = KeyChangeObserver(onChanged)
        listeners.add(observer)
        return AutoCloseable {
            listeners.remove(observer)
        }
    }
}
