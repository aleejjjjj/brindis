package com.example.widget

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.prefs.AppIconStyle

object AppIconManager {

    /**
     * Enables the selected launcher activity-alias and disables the rest
     * with DONT_KILL_APP so the home screen icon updates without crashing the session.
     */
    fun applyIcon(context: Context, style: AppIconStyle): Result<Unit> {
        return try {
            val pm = context.packageManager
            val pkg = context.packageName

            // Enable target FIRST so there is always an active launcher entry
            val targetComponent = ComponentName(pkg, style.aliasClassName)
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            AppIconStyle.entries.forEach { entry ->
                if (entry != style) {
                    val comp = ComponentName(pkg, entry.aliasClassName)
                    pm.setComponentEnabledSetting(
                        comp,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
