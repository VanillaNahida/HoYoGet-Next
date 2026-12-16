package com.vanillanahida.hoyogetnext

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.vanillanahida.hoyogetnext.adb.CaptureState
import com.vanillanahida.hoyogetnext.adb.Shell
import com.vanillanahida.hoyogetnext.ui.AppRoot
import com.vanillanahida.hoyogetnext.vm.AppViewModel
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val binderReceived = Shizuku.OnBinderReceivedListener { refreshManager() }
    private val binderDead = Shizuku.OnBinderDeadListener { refreshManager() }

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        CaptureState.status.value = if (grantResult == PackageManager.PERMISSION_GRANTED) 3 else 2
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        runCatching { Shizuku.addRequestPermissionResultListener(permissionListener) }
        setContent { AppRoot(vm, onAppReady = { requestNotificationPermissionIfNeeded() }) }
    }

    /** 通知权限只用于 ADB 抓取的前台服务通知，等用户同意协议后再申请。 */
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onResume() {
        super.onResume()
        Shizuku.addBinderReceivedListener(binderReceived)
        Shizuku.addBinderDeadListener(binderDead)
        refreshManager()
    }

    override fun onPause() {
        Shizuku.removeBinderReceivedListener(binderReceived)
        Shizuku.removeBinderDeadListener(binderDead)
        super.onPause()
    }

    private fun refreshManager() {
        CaptureState.status.value = Shell.status(packageManager)
        if (CaptureState.status.value == 3 && !CaptureState.running.value) {
            CaptureState.backend.value = Shell.managerLabel(packageManager)
        }
    }

    override fun onDestroy() {
        runCatching { Shizuku.removeRequestPermissionResultListener(permissionListener) }
        super.onDestroy()
    }
}
