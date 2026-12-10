package com.vanillanahida.hoyogetnext.adb

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.vanillanahida.hoyogetnext.R
import com.vanillanahida.hoyogetnext.core.GachaLog
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * 前台服务：以 Shizuku/Stellar 或 Root 身份读取 logcat 并匹配抽卡链接。
 *
 * 还原自原版 CommandExecService / ShizukuAdbService：
 *  - 先 setprop log.tag I; setprop persist.log.tag I，再 logcat -b all -c 清空
 *  - 普通模式：流式/近实时读取；兼容模式：每 500ms 全量 logcat -d 扫描
 */
class AdbCaptureService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    @Volatile private var logcatProcess: Process? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_SHIZUKU -> {
                startForegroundCompat()
                CaptureState.backend.value = if (Shell.isStellar(packageManager)) "Stellar" else "Shizuku"
                CaptureState.reset()
                startCapture(useRoot = false, compatibility = intent.getBooleanExtra(EXTRA_COMPAT, false))
            }
            ACTION_START_ROOT -> {
                startForegroundCompat()
                CaptureState.backend.value = "Root"
                CaptureState.reset()
                startCapture(useRoot = true, compatibility = intent.getBooleanExtra(EXTRA_COMPAT, false))
            }
            ACTION_STOP -> stopCapture()
        }
        return START_NOT_STICKY
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(CHANNEL_ID, "HoYoGet Next前台服务", NotificationManager.IMPORTANCE_LOW)
            ch.description = "用于前台执行ADB命令"
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    private fun startForegroundCompat() {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        val pi = launch?.let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("HoYoGet Next ADB 正在运行")
            .setContentText("HoYoGet Next 使用此通知维持前台服务运行")
            .setSmallIcon(R.drawable.ic_stat_hoyoget)
            .setOngoing(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pi)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startCapture(useRoot: Boolean, compatibility: Boolean) {
        stopJobOnly()
        CaptureState.running.value = true
        CaptureState.status.value = 5
        CaptureState.error.value = null
        job = scope.launch {
            try {
                if (useRoot) {
                    if (!Shell.hasRoot()) {
                        CaptureState.error.value = "仍然无法获取Root权限"
                        CaptureState.status.value = 3
                        stopCapture()
                        return@launch
                    }
                    Shell.execRoot("setprop log.tag I; setprop persist.log.tag I")
                    Shell.execRoot("logcat -b all -c")
                    if (compatibility) pollRoot() else streamRoot()
                } else {
                    Shell.ensureBound(applicationContext)
                    var waited = 0
                    while (!Shell.isRemoteReady() && waited < 8000 && scope.isActive) {
                        delay(200)
                        waited += 200
                    }
                    if (!Shell.isRemoteReady()) {
                        CaptureState.error.value = "无法连接 ${CaptureState.backend.value} 服务，请确认已授权"
                        CaptureState.status.value = 3
                        stopCapture()
                        return@launch
                    }
                    Shell.execRemote("setprop log.tag I; setprop persist.log.tag I")
                    Shell.execRemote("logcat -b all -c")
                    pollRemote()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                // 用户主动停止，不是错误
            } catch (e: Exception) {
                CaptureState.error.value = e.message ?: "获取失败"
            } finally {
                CaptureState.running.value = false
                if (CaptureState.status.value == 5) CaptureState.status.value = 3
                stopSelf()
            }
        }
    }

    private suspend fun streamRoot() {
        val p = ProcessBuilder("su", "-c", "logcat").redirectErrorStream(true).start()
        logcatProcess = p
        BufferedReader(InputStreamReader(p.inputStream, Charsets.UTF_8), 8192).use { reader ->
            while (scope.isActive) {
                val line = reader.readLine() ?: break
                onLine(line)
            }
        }
        runCatching { p.destroy() }
        logcatProcess = null
    }

    private suspend fun pollRoot() {
        while (scope.isActive) {
            val out = Shell.execRoot("logcat -d -t 4000")
            out?.let { GachaLog.extractLast(it)?.let(::onMatch) }
            delay(500)
        }
    }

    private suspend fun pollRemote() {
        while (scope.isActive) {
            val out = Shell.execRemote("logcat -d -t 4000")
            out?.let { GachaLog.extractLast(it)?.let(::onMatch) }
            delay(500)
        }
    }

    private fun onLine(line: String) {
        GachaLog.extract(line)?.let(::onMatch)
    }

    private fun onMatch(url: String) {
        if (CaptureState.link.value != url) {
            CaptureState.link.value = url
            CaptureState.hits.value = CaptureState.hits.value + 1
        }
    }

    private fun stopJobOnly() {
        runCatching { logcatProcess?.destroy() }
        logcatProcess = null
        job?.cancel()
        job = null
    }

    private fun stopCapture() {
        stopJobOnly()
        CaptureState.running.value = false
        if (CaptureState.status.value == 5) CaptureState.status.value = 3
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else @Suppress("DEPRECATION") stopForeground(true)
        stopSelf()
    }

    override fun onDestroy() {
        stopJobOnly()
        scope.cancel()
        CaptureState.running.value = false
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "adb_exec_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START_SHIZUKU = "com.vanillanahida.hoyogetnext.SHIZUKU_START"
        const val ACTION_START_ROOT = "com.vanillanahida.hoyogetnext.ROOT_START"
        const val ACTION_STOP = "com.vanillanahida.hoyogetnext.STOP"
        const val EXTRA_COMPAT = "compat"

        fun start(context: Context, useRoot: Boolean, compatibility: Boolean) {
            val i = Intent(context, AdbCaptureService::class.java).apply {
                action = if (useRoot) ACTION_START_ROOT else ACTION_START_SHIZUKU
                putExtra(EXTRA_COMPAT, compatibility)
            }
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i)
        }

        fun stop(context: Context) {
            runCatching {
                context.startService(Intent(context, AdbCaptureService::class.java).apply { action = ACTION_STOP })
            }
        }
    }
}