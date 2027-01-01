package com.destiny.now.ui.screens.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.destiny.now.data.prefs.AppIconStyle

object AppIconHelper {
    private const val ALIAS_SOLID = "com.destiny.now.LauncherSolid"
    private const val ALIAS_GRADIENT = "com.destiny.now.LauncherGradient"
    private const val ALIAS_EXPRESSIVE = "com.destiny.now.LauncherExpressive"

    fun applyIcon(context: Context, style: AppIconStyle) {
        val pm = context.packageManager
        val target = when (style) {
            AppIconStyle.STATIC_SOLID -> ALIAS_SOLID
            AppIconStyle.STATIC_GRADIENT -> ALIAS_GRADIENT
            AppIconStyle.EXPRESSIVE -> ALIAS_EXPRESSIVE
        }
        listOf(ALIAS_SOLID, ALIAS_GRADIENT, ALIAS_EXPRESSIVE).forEach { alias ->
            val state = if (alias == target) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            pm.setComponentEnabledSetting(
                ComponentName(context, alias),
                state,
                PackageManager.DONT_KILL_APP
            )
        }
    }
}
