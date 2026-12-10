package com.vanillanahida.hoyogetnext.adb

import com.vanillanahida.hoyogetnext.IShellService
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Shizuku / Stellar 用户服务。
 *
 * 注意：Shizuku 会用反射实例化本类，并把实例直接当作 IBinder 使用
 * （ShizukuServiceStarter: "cannot be cast to android.os.IBinder"）。
 * 因此必须是 IShellService.Stub 的子类，而不是 Service。
 */
class ShellUserService : IShellService.Stub() {

    override fun exec(command: String): String = runCatching {
        val p = ProcessBuilder("sh", "-c", command).redirectErrorStream(true).start()
        val out = BufferedReader(InputStreamReader(p.inputStream, Charsets.UTF_8), 8192).use { it.readText() }
        p.waitFor()
        out
    }.getOrElse { "ERR: ${it.message}" }

    override fun destroy() {
        System.exit(0)
    }
}
