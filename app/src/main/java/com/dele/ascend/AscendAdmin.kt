package com.dele.ascend

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/** Lets ASCEND lock the screen (double-tap or the "Lock now" button). Nothing else. */
class AscendAdmin : DeviceAdminReceiver()

object ScreenLock {
    private fun component(ctx: Context) = ComponentName(ctx, AscendAdmin::class.java)

    fun allowed(ctx: Context): Boolean =
        ctx.getSystemService(DevicePolicyManager::class.java)?.isAdminActive(component(ctx)) == true

    /** Locks now, or asks for permission the first time. */
    fun lockOrAsk(ctx: Context) {
        val dpm = ctx.getSystemService(DevicePolicyManager::class.java) ?: return
        if (dpm.isAdminActive(component(ctx))) {
            runCatching { dpm.lockNow() }
        } else {
            val i = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component(ctx))
                .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Lets ASCEND turn the screen off and lock it when you double-tap the home screen.")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { ctx.startActivity(i) }
        }
    }

    /** Gives the permission back (needed before ASCEND can be uninstalled). */
    fun remove(ctx: Context) {
        runCatching { ctx.getSystemService(DevicePolicyManager::class.java)?.removeActiveAdmin(component(ctx)) }
    }
}
