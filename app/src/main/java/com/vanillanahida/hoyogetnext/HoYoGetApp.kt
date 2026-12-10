package com.vanillanahida.hoyogetnext

import android.app.Application
import com.vanillanahida.hoyogetnext.core.AppGraph

class HoYoGetApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
        runCatching {
            Thread {
                com.vanillanahida.hoyogetnext.core.CacheManager.trimOld(this)
            }.start()
        }
    }
}