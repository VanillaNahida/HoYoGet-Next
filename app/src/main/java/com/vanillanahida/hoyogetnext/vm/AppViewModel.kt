package com.vanillanahida.hoyogetnext.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.vanillanahida.hoyogetnext.core.AppGraph
import com.vanillanahida.hoyogetnext.core.GameRole
import com.vanillanahida.hoyogetnext.core.GachaLink
import com.vanillanahida.hoyogetnext.core.LinkSource
import com.vanillanahida.hoyogetnext.core.PrefKeys
import com.vanillanahida.hoyogetnext.core.UpdateSource
import com.vanillanahida.hoyogetnext.core.UserAccount
import com.vanillanahida.hoyogetnext.core.UserSettings
import com.vanillanahida.hoyogetnext.net.BackendApi
import com.vanillanahida.hoyogetnext.net.GachaUrl
import com.vanillanahida.hoyogetnext.net.Http
import com.vanillanahida.hoyogetnext.net.PassportApi
import org.json.JSONObject

/** 全局业务状态机：登录、角色、链接、公告、更新。 */
class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = AppGraph.prefs
    private val accounts = AppGraph.accounts
    private val passport = AppGraph.passport
    private val takumi = AppGraph.takumi

    val userSettings = UserSettings(prefs, accounts)

    val users: StateFlow<List<UserAccount>> = accounts.users
    val roles: StateFlow<List<GameRole>> = accounts.roles
    val selectedMid: StateFlow<String> = accounts.selectedMid
    val selectedStoken: StateFlow<String> = accounts.selectedStoken

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    /** 账号在服务端被风控，需要完成「新设备登录验证」（retcode -464）。 */
    private val _deviceVerifyNeeded = MutableStateFlow(false)
    val deviceVerifyNeeded: StateFlow<Boolean> = _deviceVerifyNeeded.asStateFlow()

    private val _status = MutableStateFlow("")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _linkResult = MutableStateFlow<GachaLink?>(null)
    val linkResult: StateFlow<GachaLink?> = _linkResult.asStateFlow()

    private val _update = MutableStateFlow<com.vanillanahida.hoyogetnext.core.UpdateInfo?>(null)
    val update: StateFlow<com.vanillanahida.hoyogetnext.core.UpdateInfo?> = _update.asStateFlow()

    /** 启动时发现公告有更新：需要弹窗的正文；null 表示不弹。 */
    private val _announcementDialog = MutableStateFlow<String?>(null)
    val announcementDialog: StateFlow<String?> = _announcementDialog.asStateFlow()

    /** 「公告与消息」里展示的正文与加载状态。 */
    private val _announcementText = MutableStateFlow<String?>(null)
    val announcementText: StateFlow<String?> = _announcementText.asStateFlow()
    private val _announcementLoading = MutableStateFlow(false)
    val announcementLoading: StateFlow<Boolean> = _announcementLoading.asStateFlow()

    private val _jumpTargets = MutableStateFlow<List<com.vanillanahida.hoyogetnext.core.JumpTarget>>(emptyList())
    val jumpTargets: StateFlow<List<com.vanillanahida.hoyogetnext.core.JumpTarget>> = _jumpTargets.asStateFlow()

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    private val _navigate = MutableSharedFlow<NavTarget>(extraBufferCapacity = 4)
    val navigate: SharedFlow<NavTarget> = _navigate.asSharedFlow()

    sealed interface NavTarget {
        data class Web(val url: String, val title: String) : NavTarget
        data object Settings : NavTarget
        data object WebLogin : NavTarget
    }

    // ---------- 扫码登录 ----------
    private var qrJob: Job? = null
    private val _qrTicket = MutableStateFlow<PassportApi.QrTicket?>(null)
    val qrTicket: StateFlow<PassportApi.QrTicket?> = _qrTicket.asStateFlow()
    private val _qrState = MutableStateFlow(PassportApi.QrState.INIT)
    val qrState: StateFlow<PassportApi.QrState> = _qrState.asStateFlow()
    private val _qrMessage = MutableStateFlow("")
    val qrMessage: StateFlow<String> = _qrMessage.asStateFlow()

    // ---------- 短信登录 ----------
    private val _aigisSession = MutableStateFlow("")
    val aigisSession: StateFlow<String> = _aigisSession.asStateFlow()
    private val _aigisGt = MutableStateFlow("")
    val aigisGt: StateFlow<String> = _aigisGt.asStateFlow()
    private val _aigisRisk = MutableStateFlow("")
    val aigisRisk: StateFlow<String> = _aigisRisk.asStateFlow()
    private val _aigisVisible = MutableStateFlow(false)
    val aigisVisible: StateFlow<Boolean> = _aigisVisible.asStateFlow()
    private var pendingAigisAction: (suspend (String) -> Unit)? = null

    fun toast(msg: String) {
        viewModelScope.launch { _toast.emit(msg) }
    }

    fun clearLink() {
        _linkResult.value = null
    }

    /** 云游戏网页里捕获到链接（原版 k91 的 shouldInterceptRequest）。 */
    fun onCapturedLink(url: String, source: LinkSource, gameHint: String = "") {
        if (_linkResult.value?.url == url) return
        _linkResult.value = GachaLink(url, source, gameHint = gameHint)
        viewModelScope.launch { accounts.incrementGetUrlCount() }
    }

    // ---------- 账号 ----------

    /**
     * 登录成功后的收尾，对齐原版 b70.m：
     * uid / 昵称获取失败也照样保存账号并继续刷新角色（原版用占位文案）。
     */
    fun loginSuccess(stoken: String, mid: String, nicknameHint: String = "", uidHint: String = "") {
        viewModelScope.launch {
            _busy.value = true
            _status.value = "正在获取数据……"
            try {
                var uid = uidHint
                var nickname = nicknameHint.ifBlank { "[未请求昵称]" }
                var avatar = ""
                var ltoken = ""
                var cookieToken = ""

                // 1) 官方 SDK 路径：exchange(stoken → ltoken) 再用 ltoken 读社区资料
                //    实测可拿到 uid / 昵称 / 头像，不依赖被 -464 拦截的接口
                val profile = runCatching {
                    ltoken = passport.exchangeToken(stoken, mid, 2)
                    passport.profileByLtoken(ltoken, mid)
                }.getOrNull()
                if (profile != null) {
                    uid = profile.uid
                    if (profile.nickname.isNotBlank()) nickname = profile.nickname
                    avatar = profile.avatar
                    _deviceVerifyNeeded.value = false
                }
                // 同时换出 cookie_token 一并保存
                cookieToken = runCatching { passport.exchangeToken(stoken, mid, 4) }.getOrNull().orEmpty()

                // 2) 回退：旧的 getCookieAccountInfoBySToken（可能 -464）
                if (uid.isBlank()) {
                    val uidResult = runCatching { passport.cookieAccountInfo(stoken, mid) }
                    uid = uidResult.getOrNull().orEmpty()
                    if (uidResult.isFailure) {
                        val err = uidResult.exceptionOrNull()
                        android.util.Log.e("HoYoGetLogin", "cookieAccountInfo failed (non-fatal) for mid=$mid", err)
                        val code = (err as? com.vanillanahida.hoyogetnext.net.Http.HttpException)?.code
                        if (code == -464) {
                            _deviceVerifyNeeded.value = true
                            nickname = "[需完成新设备验证]"
                        } else {
                            nickname = "[请重新登录再试]"
                        }
                    } else {
                        _deviceVerifyNeeded.value = false
                    }
                }
                if (uid.isNotBlank() && avatar.isBlank()) {
                    val info = runCatching { passport.userFullInfo(uid) }.getOrNull()
                    val remoteNick = info?.optString("nickname").orEmpty()
                    if (remoteNick.isNotBlank()) nickname = remoteNick
                    avatar = info?.optString("avatar_url").orEmpty()
                }
                val user = UserAccount(
                    mid = mid, nickname = nickname, mysUid = uid,
                    avatar = avatar, stoken = stoken,
                    pendant = profile?.pendant.orEmpty(),
                    cookieToken = cookieToken.ifBlank { passport.lastCookieToken },
                    ltoken = ltoken,
                    loginTime = System.currentTimeMillis(),
                )
                accounts.upsertUser(user)
                accounts.selectUser(user)
                _toast.emit("登录成功")
                refreshRoles()
            } finally {
                _busy.value = false
                _status.value = ""
            }
        }
    }


    /** 网页登录成功后：用官方 Cookie 里的 ltuid/ltmid/stoken 建账号。 */
    fun loginFromWebCookies(cookies: Map<String, String>, rawCookie: String) {
        viewModelScope.launch {
            val uid = cookies["ltuid_v2"] ?: cookies["ltuid"] ?: cookies["account_id_v2"] ?: cookies["account_id"] ?: ""
            val mid = cookies["ltmid_v2"] ?: cookies["ltmid"] ?: cookies["account_mid_v2"] ?: cookies["mid"] ?: uid
            val stoken = cookies["stoken"] ?: cookies["stoken_v2"] ?: ""
            val cookieToken = cookies["cookie_token_v2"] ?: cookies["cookie_token"] ?: ""
            if (uid.isBlank()) {
                _toast.emit("网页登录未取到米游社 UID，请重试")
                return@launch
            }
            _busy.value = true
            _status.value = "正在获取数据……"
            try {
                val info = runCatching { passport.webProfile(rawCookie) }.getOrNull()
                val nickname = info?.optString("nickname").orEmpty().ifBlank { "[未设置米游社昵称]" }
                val avatar = info?.optString("avatar_url").orEmpty()
                // 同一 mid 已有 App 登录（stoken）时保留其 stoken，仅补资料
                val existing = accounts.userOf(mid)
                val finalStoken = stoken.ifBlank { existing?.stoken.orEmpty() }
                val user = UserAccount(
                    mid = mid, nickname = nickname, mysUid = uid,
                    avatar = avatar, stoken = finalStoken, cookieToken = cookieToken,
                    loginTime = System.currentTimeMillis(),
                )
                accounts.upsertUser(user)
                accounts.selectUser(user)
                _deviceVerifyNeeded.value = false
                _toast.emit("登录成功")
                if (finalStoken.isNotBlank()) refreshRoles() else _toast.emit("已同步资料；抽卡链接请用短信或扫码登录")
            } catch (e: Exception) {
                _toast.emit(e.message ?: "登录失败")
            } finally {
                _busy.value = false
                _status.value = ""
            }
        }
    }

    fun loginByCookies(raw: String) {
        viewModelScope.launch {
            val map = parseCookies(raw)
            val mid = map["mid"] ?: map["stmid"] ?: map["ltmid"] ?: map["stmid_v2"] ?: map["ltmid_v2"]
            val stoken = map["stoken"] ?: map["stoken_v2"]
            android.util.Log.i("HoYoGetLogin", "cookie keys=" + map.keys + " mid=" + mid + " stokenLen=" + (stoken?.length ?: 0))
            if (mid.isNullOrBlank() || stoken.isNullOrBlank()) {
                _toast.emit("输入的Cookies缺少\"mid\"或\"stoken\"字段")
                return@launch
            }
            loginSuccess(stoken, mid)
        }
    }

    private fun parseCookies(raw: String): Map<String, String> {
        val out = mutableMapOf<String, String>()
        raw.replace("\n", ";").split(";").forEach { part ->
            val idx = part.indexOf('=')
            if (idx > 0) {
                val k = part.substring(0, idx).trim().removePrefix("Cookie:").trim()
                val v = part.substring(idx + 1).trim().trim('"')
                if (k.isNotEmpty()) out[k] = v
            }
        }
        return out
    }

    fun logout(mid: String) {
        viewModelScope.launch {
            accounts.removeUser(mid)
            accounts.setRoles(emptyList())
            _toast.emit("已退出登录")
        }
    }

    fun selectUser(user: UserAccount) {
        viewModelScope.launch {
            accounts.selectUser(user)
            refreshRoles()
        }
    }

    /** 修复资料：exchange → ltoken → 社区资料（失败再回退旧接口）。 */
    /** 启动或手动刷新时更新一次资料（昵称/UID/头像/头像框）。 */
    fun refreshProfile(force: Boolean = false) {
        viewModelScope.launch { runCatching { repairProfileIfNeeded(force) } }
    }

    private suspend fun repairProfileIfNeeded(force: Boolean = false) {
        val mid = accounts.selectedMid.value
        val stoken = accounts.selectedStoken.value
        if (mid == "x" || stoken == "x") return
        val current = accounts.userOf(mid) ?: return
        if (!force && current.mysUid.isNotBlank() && !current.nickname.startsWith("[")) return

        var ltoken = ""
        val profile = runCatching {
            ltoken = passport.exchangeToken(stoken, mid, 2)
            passport.profileByLtoken(ltoken, mid)
        }.getOrNull()
        if (profile != null) {
            _deviceVerifyNeeded.value = false
            accounts.upsertUser(
                current.copy(
                    mysUid = profile.uid,
                    nickname = profile.nickname.ifBlank { "[未设置米游社昵称]" },
                    avatar = profile.avatar,
                    pendant = profile.pendant,
                    ltoken = ltoken,
                ),
            )
            return
        }

        val uid = runCatching { passport.cookieAccountInfo(stoken, mid) }.getOrElse {
            android.util.Log.e("HoYoGetLogin", "repair uid failed", it)
            val code = (it as? com.vanillanahida.hoyogetnext.net.Http.HttpException)?.code
            if (code == -464) {
                _deviceVerifyNeeded.value = true
                if (current.nickname != "[需完成新设备验证]") {
                    accounts.upsertUser(current.copy(nickname = "[需完成新设备验证]"))
                }
            }
            return
        }
        _deviceVerifyNeeded.value = false
        val info = runCatching { passport.userFullInfo(uid) }.getOrNull()
        val nickname = info?.optString("nickname").orEmpty().ifBlank { "[未设置米游社昵称]" }
        val avatar = info?.optString("avatar_url").orEmpty()
        accounts.upsertUser(
            current.copy(mysUid = uid, nickname = nickname, avatar = avatar),
        )
    }

    fun refreshRoles() {
        viewModelScope.launch {
            val mid = accounts.selectedMid.value
            val stoken = accounts.selectedStoken.value
            if (mid == "x" || stoken == "x") return@launch
            _busy.value = true
            _status.value = "正在刷新数据……"
            try {
                repairProfileIfNeeded(force = true)
                val list = takumi.roles(stoken, mid)
                accounts.setRoles(list)
                if (list.isEmpty()) _toast.emit("没有查询到游戏账号")
            } catch (e: Exception) {
                android.util.Log.e("HoYoGetLogin", "roles failed", e)
                val msg = e.message ?: "无法获取游戏信息，请检查网络"
                _toast.emit(msg)
            } finally {
                _busy.value = false
                _status.value = ""
            }
        }
    }

    /** 账号登录获取：genAuthKey -> 拼链接。 */
    fun fetchLinkByAccount(role: GameRole) {
        viewModelScope.launch {
            val mid = accounts.selectedMid.value
            val stoken = accounts.selectedStoken.value
            _busy.value = true
            _status.value = "正在获取数据……"
            try {
                val key = takumi.genAuthKey(mid, stoken, role)
                val url = GachaUrl.build(role, key)
                if (url == null) {
                    _toast.emit("选择的账号不是原神或绝区零")
                } else {
                    accounts.incrementGetUrlCount()
                    _linkResult.value = GachaLink(url, LinkSource.LOCAL, gameHint = role.displayGame)
                }
            } catch (e: Exception) {
                android.util.Log.e("HoYoGetLogin", "genAuthKey failed", e)
                _toast.emit(e.message ?: "无法请求到链接，请检查网络")
            } finally {
                _busy.value = false
                _status.value = ""
            }
        }
    }

    // ---------- 扫码 ----------

    fun startQrLogin() {
        qrJob?.cancel()
        _qrTicket.value = null
        _qrState.value = PassportApi.QrState.INIT
        _qrMessage.value = "正在请求二维码"
        // 清空上一次的登录成功状态，保证每次打开都是新二维码
        _qrMessage.value = "正在请求二维码"
        qrJob = viewModelScope.launch {
            try {
                val ticket = passport.createQrLogin()
                _qrTicket.value = ticket
                _qrMessage.value = ""
                while (true) {
                    delay(2500)
                    when (val st = passport.queryQrStatus(ticket.ticket)) {
                        else -> {
                            _qrState.value = st.state
                            when (st.state) {
                                PassportApi.QrState.CONFIRMED -> {
                                    loginSuccess(st.stoken, st.mid, st.nickname, st.uidHint)
                                    break
                                }
                                PassportApi.QrState.EXPIRED -> {
                                    _qrMessage.value = "二维码已失效，请刷新后重新扫描"
                                    break
                                }
                                PassportApi.QrState.SCANNED -> _qrMessage.value = "请在米游社APP中确认登录"
                                PassportApi.QrState.ERROR -> {
                                    _qrMessage.value = st.message.ifBlank { "出错，请重试" }
                                    break
                                }
                                else -> Unit
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                _qrMessage.value = "出错，请重试\n${e.message}"
            }
        }
    }

    fun stopQrLogin() {
        qrJob?.cancel()
        qrJob = null
        _qrTicket.value = null
        _qrState.value = PassportApi.QrState.INIT
        _qrMessage.value = ""
    }

    // ---------- 人机验证（极验 v4） ----------

    sealed interface PendingAigis {
        data class Sms(val mobile: String) : PendingAigis
        data class Password(val account: String, val password: String) : PendingAigis
    }

    private val _smsSent = MutableStateFlow(0L)
    /** 每次验证码发送成功 +1，UI 用它启动 60 秒倒计时（含人机验证后重发）。 */
    val smsSentSignal: StateFlow<Long> = _smsSent.asStateFlow()

    private val _aigisChallenge = MutableStateFlow<PassportApi.AigisChallenge?>(null)
    val aigisChallenge: StateFlow<PassportApi.AigisChallenge?> = _aigisChallenge.asStateFlow()

    private var pendingAigis: PendingAigis? = null

    fun cancelAigis() {
        _aigisChallenge.value = null
        pendingAigis = null
    }

    /** 接收到极验 validate JSON 后重放挂起的请求。 */
    fun submitAigis(validateJson: String) {
        val challenge = _aigisChallenge.value ?: return
        val pending = pendingAigis
        _aigisChallenge.value = null
        pendingAigis = null
        if (pending == null) return
        val aigis = passport.aigisHeader(challenge.sessionId, validateJson)
        viewModelScope.launch {
            when (pending) {
                is PendingAigis.Sms -> when (val r = passport.sendSmsCaptcha(pending.mobile, aigis)) {
                    is PassportApi.SmsResult.Sent -> {
                        _smsSent.value = _smsSent.value + 1
                        _toast.emit("验证码已发送")
                    }
                    is PassportApi.SmsResult.Failed -> _toast.emit(r.message)
                    is PassportApi.SmsResult.NeedAigis -> {
                        pendingAigis = PendingAigis.Sms(pending.mobile)
                        _aigisChallenge.value = r.challenge
                    }
                }
                is PendingAigis.Password -> when (val r = passport.loginByPasswordEx(pending.account, pending.password, aigis)) {
                    is PassportApi.PasswordResult.Success -> loginSuccess(r.stoken, r.mid)
                    is PassportApi.PasswordResult.Failed -> _toast.emit(r.message)
                    is PassportApi.PasswordResult.NeedAigis -> {
                        pendingAigis = PendingAigis.Password(pending.account, pending.password)
                        _aigisChallenge.value = r.challenge
                    }
                }
            }
        }
    }

    // ---------- 短信 / 密码 ----------

    fun requestSmsCaptcha(mobile: String, onDone: (Boolean) -> Unit = {}) {
        if (!mobile.matches(Regex("^1\\d{10}$"))) {
            toast("请输入手机号")
            onDone(false)
            return
        }
        viewModelScope.launch {
            try {
                when (val r = passport.sendSmsCaptcha(mobile)) {
                    is PassportApi.SmsResult.Sent -> {
                        _smsSent.value = _smsSent.value + 1
                        toast("验证码已发送")
                        onDone(true)
                    }
                    is PassportApi.SmsResult.NeedAigis -> {
                        pendingAigis = PendingAigis.Sms(mobile)
                        _aigisChallenge.value = r.challenge
                        onDone(false)
                    }
                    is PassportApi.SmsResult.Failed -> {
                        toast(r.message)
                        onDone(false)
                    }
                }
            } catch (e: Exception) {
                toast(e.message ?: "请求验证码失败，请检查网络")
                onDone(false)
            }
        }
    }

    fun loginBySms(mobile: String, captcha: String) {
        viewModelScope.launch {
            try {
                val r = passport.loginBySms(mobile, captcha)
                loginSuccess(r.stoken, r.mid, r.nickname, r.uidHint)
            } catch (e: Exception) {
                toast(e.message ?: "登录时无法获取用户数据，请检查网络")
            }
        }
    }

    fun loginByPassword(account: String, password: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            try {
                when (val r = passport.loginByPasswordEx(account, password)) {
                    is PassportApi.PasswordResult.Success -> {
                        loginSuccess(r.stoken, r.mid)
                        onDone(true)
                    }
                    is PassportApi.PasswordResult.NeedAigis -> {
                        pendingAigis = PendingAigis.Password(account, password)
                        _aigisChallenge.value = r.challenge
                        onDone(false)
                    }
                    is PassportApi.PasswordResult.Failed -> {
                        toast(r.message)
                        onDone(false)
                    }
                }
            } catch (e: Exception) {
                toast(e.message ?: "账号密码登录失败")
                onDone(false)
            }
        }
    }

    // ---------- 公告 / 更新 ----------

    /** 「公告与消息」：先显示本地缓存的公告，再拉云端；云端内容有变化才替换。 */
    fun loadAnnouncement() {
        viewModelScope.launch {
            if (_announcementText.value.isNullOrBlank()) {
                prefs.get(PrefKeys.announcementText).takeIf { it.isNotBlank() }
                    ?.let { _announcementText.value = it }
            }
            _announcementLoading.value = true
            try {
                fetchAnnouncementIfChanged()?.let { _announcementText.value = it }
            } finally {
                _announcementLoading.value = false
            }
        }
    }

    /**
     * 检查更新。[manual] 为 true（设置里手动点）时给出「已是最新版」提示，
     * 并清掉对该版本的忽略，保证手动检查一定能看到新版本弹窗。
     */
    fun checkUpdate(manual: Boolean = false) {
        viewModelScope.launch {
            if (manual) toast("正在检查更新……")
            val source = UpdateSource.of(prefs.get(PrefKeys.updateSource))
            val info = runCatching {
                BackendApi.checkUpdate(com.vanillanahida.hoyogetnext.BuildConfig.VERSION_NAME, source)
            }.getOrNull()
            // 手动检查一定展示弹窗：清掉当天的「取消」记录
            if (manual && info != null) prefs.setNow(PrefKeys.updateDismissedAt, 0L)
            _update.value = info
            if (manual && info == null) toast("你已经是最新版啦！")
        }
    }

    /**
     * 内置随机背景图：图片源是「内置随机背景图」时按需刷新，缓存有效期一天。
     * [force] 为 true 时忽略缓存直接换一张。
     */
    fun ensureWallpaper(force: Boolean = false) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            if (com.vanillanahida.hoyogetnext.core.ImageSource.of(prefs.get(PrefKeys.imageSource)) !=
                com.vanillanahida.hoyogetnext.core.ImageSource.BuiltIn
            ) {
                return@launch
            }
            if (!force && !com.vanillanahida.hoyogetnext.ui.util.Wallpaper.needsRefresh(context, prefs)) return@launch
            if (force) toast("正在获取新的背景图……")
            // 成功就停止；失败才重试，最多三次（之前每次都会拉三遍）
            var ok = false
            for (attempt in 1..3) {
                ok = com.vanillanahida.hoyogetnext.ui.util.Wallpaper.refresh(context, prefs)
                if (ok) break
                if (attempt < 3) kotlinx.coroutines.delay(1200)
            }
            val backgroundMode = com.vanillanahida.hoyogetnext.ui.theme.ThemeMode.of(prefs.get(PrefKeys.theme)) ==
                com.vanillanahida.hoyogetnext.ui.theme.ThemeMode.Background
            when {
                ok -> if (force) toast("已更换背景图")
                // 自动刷新失败：避免界面没有背景又停在背景模式
                !force && backgroundMode -> {
                    prefs.setNow(PrefKeys.theme, com.vanillanahida.hoyogetnext.ui.theme.ThemeMode.System.ordinal)
                    toast("随机壁纸获取失败，外观已回退为跟随系统")
                }
                force -> toast("背景图获取失败，请稍后重试")
            }
        }
    }

    /** 启动时拉取公告：和本地缓存的哈希比较，不一致（公告有更新）才弹窗展示。 */
    fun checkAnnouncement() {
        viewModelScope.launch {
            fetchAnnouncementIfChanged()?.let { _announcementDialog.value = it }
        }
    }

    fun dismissAnnouncement() {
        _announcementDialog.value = null
    }

    /** 拉取云端公告；与本地缓存哈希不同就写回缓存并返回新内容，否则返回 null。 */
    private suspend fun fetchAnnouncementIfChanged(): String? {
        val source = UpdateSource.of(prefs.get(PrefKeys.updateSource))
        val text = runCatching { BackendApi.fetchAnnouncement(source) }.getOrNull() ?: return null
        val hash = BackendApi.hashOf(text)
        if (hash == prefs.get(PrefKeys.announcementHash)) return null
        prefs.setNow(PrefKeys.announcementText, text)
        prefs.setNow(PrefKeys.announcementHash, hash)
        return text
    }

    /** [dismissForToday] 为 true 表示点了「取消」：当天不再自动提示，跨天恢复。 */
    fun dismissUpdate(dismissForToday: Boolean) {
        _update.value = null
        if (dismissForToday) prefs.set(PrefKeys.updateDismissedAt, System.currentTimeMillis())
    }

    fun loadJumpTargets() {
        viewModelScope.launch {
            val remote = runCatching { BackendApi.wxAppConfig() }.getOrDefault(emptyList())
            _jumpTargets.value = listOf(com.vanillanahida.hoyogetnext.core.JumpTarget("wx", "微信", "weixin://")) + remote
        }
    }

    fun setJumpTarget(path: String) {
        prefs.set(PrefKeys.jumpTarget, path)
    }

    fun openWebLogin() {
        viewModelScope.launch { _navigate.emit(NavTarget.WebLogin) }
    }

    fun openWeb(url: String, title: String) {
        viewModelScope.launch { _navigate.emit(NavTarget.Web(url, title)) }
    }

    fun resetAll(onDone: () -> Unit) {
        viewModelScope.launch {
            prefs.clearAll()
            accounts.refresh()
            onDone()
        }
    }
}