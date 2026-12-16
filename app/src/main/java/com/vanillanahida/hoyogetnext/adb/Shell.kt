package com.vanillanahida.hoyogetnext.adb

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import com.vanillanahida.hoyogetnext.IShellService
import rikka.shizuku.Shizuku

/**
 * 命令执行后端。原版有两条路径：
 *  - Shizuku（含 Stellar，二者共用 Shizuku API）：用户服务在特权进程中执行命令
 *  - Root：直接 ProcessBuilder("su","-c",...)
 */
object Shell {
    const val SHIZUKU_PKG = "moe.shizuku.privileged.api"
    const val STELLAR_PKG = "roro.stellar.manager"
    const val PERMISSION_REQUEST_CODE = 0x1001
    const val API_V23 = "moe.shizuku.manager.permission.API_V23"

    @Volatile private var remote: IShellService? = null
    @Volatile private var binding = false

    fun managerPackage(pm: PackageManager): String? = when {
        isInstalled(pm, STELLAR_PKG) -> STELLAR_PKG
        isInstalled(pm, SHIZUKU_PKG) -> SHIZUKU_PKG
        else -> null
    }

    fun managerLabel(pm: PackageManager): String = when (managerPackage(pm)) {
        STELLAR_PKG -> "Stellar"
        SHIZUKU_PKG -> "Shizuku"
        else -> "Shizuku"
    }

    fun isInstalled(pm: PackageManager, pkg: String): Boolean = try {
        pm.getPackageInfo(pkg, 0)
        true
    } catch (_: Exception) {
        false
    }

    fun isStellar(pm: PackageManager): Boolean = isInstalled(pm, STELLAR_PKG)

    /** 原版 n62.b() 的状态机：0 未安装 / 1 未启动 / 2 未授权 / 3 已就绪 / 5 正在运行。 */
    fun status(pm: PackageManager): Int {
        // thedjchi/Shizuku 隐藏管理器后，仍可能收到有效的 Binder。
        runCatching {
            if (Shizuku.pingBinder()) {
                return if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) 3 else 2
            }
        }
        return if (managerPackage(pm) == null) 0 else 1
    }

    fun requestPermission() {
        runCatching {
            if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(PERMISSION_REQUEST_CODE)
            }
        }
    }

    fun managerVersion(pm: PackageManager): String = try {
        val pkg = managerPackage(pm) ?: return ""
        pm.getPackageInfo(pkg, 0).versionName.orEmpty()
    } catch (_: Exception) {
        ""
    }

    fun managerVersionCode(pm: PackageManager): Int = try {
        val pkg = managerPackage(pm) ?: return -1
        val info = pm.getPackageInfo(pkg, 0)
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt() else @Suppress("DEPRECATION") info.versionCode
    } catch (_: Exception) {
        -1
    }

    /** Root 探测，逐字还原原版 CommandExecService.b()。 */
    fun hasRoot(): Boolean = try {
        val p = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor() == 0 && out.contains("uid=0")
    } catch (_: Throwable) {
        false
    }

    /** 绑定 Shizuku 用户服务（幂等）。 */
    @Synchronized
    fun ensureBound(context: Context) {
        if (remote != null || binding) return
        binding = true
        val args = Shizuku.UserServiceArgs(ComponentName(context, ShellUserService::class.java))
            .daemon(false)
            .processNameSuffix("shell")
            .debuggable(false)
            .version(1)
        val conn = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                remote = IShellService.Stub.asInterface(service)
                binding = false
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                remote = null
                binding = false
            }
        }
        runCatching { Shizuku.bindUserService(args, conn) }.onFailure { binding = false }
    }

    /** 通过特权进程执行命令；未绑定或失败返回 null。 */
    fun execRemote(command: String): String? = try {
        remote?.exec(command)
    } catch (_: Throwable) {
        null
    }

    fun isRemoteReady(): Boolean = remote != null

    fun unbind() {
        runCatching { remote?.destroy() }
        remote = null
    }

    /** 本地执行（Root）。 */
    fun execRoot(command: String): String? = try {
        val p = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor()
        out
    } catch (_: Throwable) {
        null
    }
}
