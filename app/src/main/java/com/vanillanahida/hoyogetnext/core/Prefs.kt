package com.vanillanahida.hoyogetnext.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 一个偏好键：名字、默认值。类型由默认值决定。 */
class PrefKey<T : Any>(val name: String, val default: T)

/**
 * 原版把偏好分散在 5 个 DataStore 文件里（见 recovery 分析）。
 * 本工程合并为一个 DataStore，并把重名的 version / ignore 改成 updateVersion / ignoredVersions。
 */
object PrefKeys {
    val version = PrefKey("version", "x")
    val mid = PrefKey("mid", "x")
    val stoken = PrefKey("stoken", "x")
    val randomId = PrefKey("randomID", "x")
    val showUrl = PrefKey("showUrlSwitchState", false)
    val jumpToWx = PrefKey("jumpToWxSwitchState", true)
    val fp = PrefKey("fp", "")
    val userList = PrefKey("userList", "{}")
    val gameAccountList = PrefKey("gameAccountList", "[]")
    val getUrlCount = PrefKey("getUrlCount", 0)
    val adbExecMode = PrefKey("adbExecMode", 0)
    val androidId = PrefKey("androidId", "")
    val fpSeedId = PrefKey("fpSeedId", "x")
    val fpSeedTime = PrefKey("fpSeedTime", 0L)
    val adbExecMethod = PrefKey("adbExecMethod", 0)
    val showDonateTipSwitch = PrefKey("showDonateTipSwitch", false)
    val showDonateTip = PrefKey("showDonateTip", true)
    val starPromptShown = PrefKey("starPromptShown", false)
    val starRailNoticeShown = PrefKey("starRailNoticeShown", false)
    val wxAppConfig = PrefKey("wxAppConfig", "{}")
    val defaultPage = PrefKey("defaultPage", 0)
    /** 更新弹窗被「取消」的时间戳；同一天内不再弹，跨天恢复。 */
    val updateDismissedAt = PrefKey("updateDismissedAt", 0L)
    val ignoreShizukuver = PrefKey("ignoreShizukuver", 0)
    val ignoreMsgList = PrefKey("ignoreMsgList", "")
    val interfaceStyle = PrefKey("interfaceStyle", 1)
    val theme = PrefKey("theme", 3)
    val bgImgDark = PrefKey("bgImgDark", true)
    val bgImgColor = PrefKey("bgImgColor", 0L)
    val rgbSpeed = PrefKey("rgbSpeed", 1.0f)
    val cardAlphaNormal = PrefKey("cardAlphaForNormal", 0.5f)
    val cardAlphaBgimg = PrefKey("cardAlphaForBgimg", 0.5f)
    val accentColor = PrefKey("accentColorL", 0xFF1289F9L)
    /** 背景图片源：0 内置随机壁纸（默认），1 自定义图片。 */
    val imageSource = PrefKey("imageSource", 0)
    /** 内置壁纸的缓存时间，超过一天重新拉取。 */
    val wallpaperAt = PrefKey("wallpaperAt", 0L)
    val accentColorMode = PrefKey("accentColorMode", 3)
    val updateVersion = PrefKey("updateVersion", -1)
    val ignoredVersions = PrefKey("ignoredVersions", "[]")
    /** 公告与更新数据源，0 = CNB（默认），1 = GitHub。 */
    val updateSource = PrefKey("updateSource", 0)
    /** 已缓存的公告正文与哈希，每次启动与云端对比，哈希变了才展示。 */
    val announcementText = PrefKey("announcementText", "")
    val announcementHash = PrefKey("announcementHash", "")
    val order = PrefKey("order", "{}")
    val bgImageVersion = PrefKey("bgImageVersion", 0)
    val jumpTarget = PrefKey("jumpTarget", "")
    val privacyAgreed = PrefKey("privacyAgreed", false)
    val accentFromWallpaper = PrefKey("accentFromWallpaper", false)
    /** 0 = 应用内背景图取色（默认），1 = 系统壁纸取色，2 = 自定义颜色 */
    val accentSource = PrefKey("accentSource", 0)
    val fpVersion = PrefKey("fpVersion", 0)
    val announce = PrefKey("announce", "{\"adb\":[],\"cloud\":[],\"local\":[]}")
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hoyoget")

class Prefs(private val context: Context, private val scope: CoroutineScope) {

    private val store get() = context.dataStore

    /** DataStore 首次读取完成前为 false，避免用默认值闪一下未同意的协议页。 */
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    /**
     * 当前快照。所有 [state] / [flow] 都从它派生：快照写入后各流会立即更新，
     * 因此 [_loaded] 变为 true 时，已创建的流都已经拿到真实值，
     * 冷启动第一帧不会再拿 [PrefKey.default] 渲染（协议页、默认主题闪一下）。
     */
    private val _data = MutableStateFlow<Preferences?>(null)

    init {
        scope.launch {
            try {
                store.data.collect { prefs ->
                    _data.value = prefs
                    _loaded.value = true
                }
            } finally {
                // 读取出错时也要放行，否则界面会一直空着。
                _loaded.value = true
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> flow(key: PrefKey<T>): Flow<T> =
        _data.map { p -> if (p == null) key.default else read(p, key) }

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> state(key: PrefKey<T>): StateFlow<T> =
        flow(key).stateIn(scope, SharingStarted.Eagerly, key.default)

    /** 从已加载的快照取值；快照还没读到（冷启动极早期）时返回 null。 */
    @Suppress("UNCHECKED_CAST")
    fun <T : Any> loadedValue(key: PrefKey<T>): T? = _data.value?.let { read(it, key) }

    suspend fun <T : Any> get(key: PrefKey<T>): T = read(store.data.first(), key)

    fun <T : Any> set(key: PrefKey<T>, value: T) {
        scope.launch { write(key, value) }
    }

    suspend fun <T : Any> setNow(key: PrefKey<T>, value: T) = write(key, value)

    suspend fun clearAll() {
        store.edit { it.clear() }
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> read(p: Preferences, key: PrefKey<T>): T = when (val d = key.default) {
        is String -> p[stringPreferencesKey(key.name)] ?: d
        is Boolean -> p[booleanPreferencesKey(key.name)] ?: d
        is Int -> p[intPreferencesKey(key.name)] ?: d
        is Long -> p[longPreferencesKey(key.name)] ?: d
        is Float -> p[floatPreferencesKey(key.name)] ?: d
        else -> throw IllegalArgumentException("unsupported pref default: ${d::class}")
    } as T

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T : Any> write(key: PrefKey<T>, value: T) {
        store.edit { p ->
            val v = value as Any
            when (v) {
                is String -> p[stringPreferencesKey(key.name)] = v
                is Boolean -> p[booleanPreferencesKey(key.name)] = v
                is Int -> p[intPreferencesKey(key.name)] = v
                is Long -> p[longPreferencesKey(key.name)] = v
                is Float -> p[floatPreferencesKey(key.name)] = v
                else -> throw IllegalArgumentException("unsupported pref value: ${v::class}")
            }
        }
    }
}