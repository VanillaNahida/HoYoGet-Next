package com.vanillanahida.hoyogetnext.core

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import com.vanillanahida.hoyogetnext.data.AccountRepository
import com.vanillanahida.hoyogetnext.net.PassportApi
import com.vanillanahida.hoyogetnext.net.TakumiApi

/** 手动依赖容器（避免引入 DI 框架）。 */
object AppGraph {
    lateinit var appContext: Context
        private set

    val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var prefs: Prefs
        private set
    lateinit var accounts: AccountRepository
        private set
    lateinit var passport: PassportApi
        private set
    lateinit var takumi: TakumiApi
        private set

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        appContext = context.applicationContext
        prefs = Prefs(appContext, scope)
        accounts = AccountRepository(prefs, scope)
        passport = PassportApi(appContext, prefs)
        takumi = TakumiApi(prefs)
    }
}
