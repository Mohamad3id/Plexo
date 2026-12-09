package com.example.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build

class AppUpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_INSTALL_RESULT) return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirmIntent: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching {
                        context.startActivity(confirmIntent)
                        InAppUpdateManager.notifyPendingUserAction()
                    }.onFailure { err ->
                        InAppUpdateManager.notifyInstallFailure(
                            status = PackageInstaller.STATUS_FAILURE,
                            rawMessage = err.localizedMessage ?: "Failed to launch installer confirmation",
                        )
                    }
                } else {
                    InAppUpdateManager.notifyInstallFailure(
                        status = PackageInstaller.STATUS_FAILURE,
                        rawMessage = statusMessage,
                    )
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                InAppUpdateManager.notifyInstallSuccess()
            }

            else -> {
                InAppUpdateManager.notifyInstallFailure(status, statusMessage)
            }
        }
    }

    companion object {
        const val ACTION_INSTALL_RESULT = "com.example.update.ACTION_INSTALL_RESULT"
    }
}
