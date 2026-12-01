package com.dele.ascend

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.dele.ascend.ui.AscendApp
import com.dele.ascend.ui.HostActions

class MainActivity : ComponentActivity() {
    private val vm: LauncherViewModel by viewModels()

    private val roleRequest =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            vm.isDefaultHome = isDefaultHome()
        }

    private val calendarRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshAgenda() }

    private val locationRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshWeather(force = true) }

    private val imagePicker =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> vm.setWallpaperImages(uris) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val actions = HostActions(
            requestHome = ::requestHomeRole,
            requestCalendar = { runCatching { calendarRequest.launch(Manifest.permission.READ_CALENDAR) } },
            pickImages = { runCatching { imagePicker.launch(arrayOf("image/*")) } },
            systemWallpaper = {
                runCatching { startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Set wallpaper")) }
            },
            requestLocation = { runCatching { locationRequest.launch(Manifest.permission.ACCESS_COARSE_LOCATION) } },
        )
        setContent { AscendApp(vm, actions) }
    }

    /** Home pressed while ASCEND is already open: snap back to the first page. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        vm.homeSignal++
    }

    override fun onResume() {
        super.onResume()
        vm.refreshDay()
        vm.refreshWeather()
        vm.refreshAgenda()
        vm.refreshNews()
        vm.refreshNextAlarm()
        vm.onResumed()
        vm.resumeEdgePanel()
        vm.reloadIconPacks()
        vm.isDefaultHome = isDefaultHome()
    }

    private fun isDefaultHome(): Boolean {
        val rm = getSystemService(RoleManager::class.java) ?: return true
        return rm.isRoleHeld(RoleManager.ROLE_HOME)
    }

    /** Ask Android to make ASCEND the default home screen (survives reboots). */
    private fun requestHomeRole() {
        val rm = getSystemService(RoleManager::class.java)
        if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
            runCatching { roleRequest.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME)) }
                .onFailure { openHomeSettings() }
        } else {
            openHomeSettings()
        }
    }

    private fun openHomeSettings() {
        runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
            .onFailure { runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) } }
    }
}
