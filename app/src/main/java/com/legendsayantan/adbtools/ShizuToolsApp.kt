package com.legendsayantan.adbtools

import android.app.Application
import android.content.pm.PackageManager
import com.legendsayantan.adbtools.lib.MutedAppsStore
import com.legendsayantan.adbtools.services.SoundMasterService
import rikka.shizuku.Shizuku

class ShizuToolsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Shizuku hands its connection to this app when the app starts and whenever Shizuku
        // itself starts (for example after a phone restart). At that point, unmute any app
        // that SoundMaster muted but never got to unmute.
        Shizuku.addBinderReceivedListenerSticky {
            try {
                if (!SoundMasterService.running &&
                    Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                ) {
                    MutedAppsStore.restoreAll(this)
                }
            } catch (_: Exception) {
            }
        }
    }
}
