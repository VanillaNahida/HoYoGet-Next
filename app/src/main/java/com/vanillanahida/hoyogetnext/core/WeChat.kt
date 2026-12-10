package com.vanillanahida.hoyogetnext.core

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri

/** 微信 / 小程序跳转（原版 x51.java / mo.java）。 */
object WeChat {
    const val PKG = "com.tencent.mm"

    fun isInstalled(context: Context): Boolean = try {
        context.packageManager.getPackageInfo(PKG, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    /** 打开微信；path 非空时优先用它（小程序 scheme）。 */
    fun open(context: Context, path: String = ""): Boolean {
        if (!isInstalled(context)) return false
        if (path.isNotBlank()) {
            val ok = runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(path)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                true
            }.getOrDefault(false)
            if (ok) return true
        }
        // 退化为打开微信主界面
        return runCatching {
            val launch = context.packageManager.getLaunchIntentForPackage(PKG)
                ?: Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setPackage(PKG)
                }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("weixin://")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                true
            }.getOrDefault(false)
        }
    }
}
