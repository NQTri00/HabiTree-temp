package com.mamxanh.app.presentation.bio

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.mamxanh.app.core.components.localization.AppLanguageController
import com.mamxanh.app.feature.settings.presentation.NotificationPermissionResult
import com.mamxanh.app.feature.settings.presentation.ui.settings.SettingsAction
import com.mamxanh.app.feature.settings.presentation.ui.settings.SettingsConfirmation
import com.mamxanh.app.feature.settings.presentation.ui.settings.SettingsEvent
import com.mamxanh.app.feature.settings.presentation.ui.settings.SettingsLink
import com.mamxanh.app.feature.settings.presentation.ui.settings.SettingsViewModel

@Composable
internal fun BindAndroidSettings(
    ui: BioController,
    model: SettingsViewModel,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val permissionPrefs = remember(context) { context.getSharedPreferences("engagement_permissions", Context.MODE_PRIVATE) }
    val permissionDialog = SettingsConfirmation.Permission.dialogId
    val permissionChoice = SettingsConfirmation.PermissionChoice.dialogId
    val permissionSettings = SettingsConfirmation.PermissionSettings.dialogId
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
            if (ui.route == "settings") {
                val result = if (allowed) NotificationPermissionResult.Granted else NotificationPermissionResult.Denied
                model.dispatch(SettingsAction.PermissionFinished(result))
            }
        }

    fun openAppSettings() {
        ui.modal = ""
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
        )
    }

    LaunchedEffect(ui, model, lifecycle, context, permission) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.events.collect { event ->
                if (ui.route != "settings") return@collect
                when (event) {
                    is SettingsEvent.ChangeLanguage -> if (ui.modal.isBlank()) AppLanguageController.select(context, event.tag)
                    is SettingsEvent.Open ->
                        if (ui.modal.isBlank()) {
                            when (event.link) {
                                SettingsLink.Permission -> ui.show(permissionDialog)
                                SettingsLink.Insights -> ui.go("insights")
                                SettingsLink.Data -> ui.go("data")
                                SettingsLink.Onboarding -> ui.go("onboard")
                            }
                        }
                    is SettingsEvent.Feedback -> ui.message = event.message
                    SettingsEvent.OpenPermissionSettings -> if (ui.modal == permissionSettings) openAppSettings()
                    SettingsEvent.ShowPermissionSettings ->
                        if (ui.modal == permissionDialog || ui.modal == permissionChoice) ui.show(permissionSettings)
                    SettingsEvent.RequestPermission ->
                        when (ui.modal) {
                            permissionSettings -> openAppSettings()
                            permissionDialog, permissionChoice -> {
                                val granted =
                                    Build.VERSION.SDK_INT < 33 ||
                                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                                        PackageManager.PERMISSION_GRANTED
                                val rationale =
                                    Build.VERSION.SDK_INT >= 33 &&
                                        findActivity(context)
                                            ?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == true
                                if (granted || permissionPrefs.getBoolean("requested", false) && !rationale) {
                                    model.dispatch(SettingsAction.PermissionRequiresSettings)
                                } else {
                                    permissionPrefs.edit().putBoolean("requested", true).apply()
                                    ui.modal = ""
                                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                            else -> Unit
                        }
                }
            }
        }
    }
}

private tailrec fun findActivity(context: Context): Activity? =
    when (context) {
        is Activity -> context
        is ContextWrapper -> findActivity(context.baseContext)
        else -> null
    }
