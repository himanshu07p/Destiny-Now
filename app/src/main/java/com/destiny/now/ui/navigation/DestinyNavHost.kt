package com.destiny.now.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.destiny.now.ui.screens.focus.FocusScreen
import com.destiny.now.ui.screens.settings.AboutSettingsScreen
import com.destiny.now.ui.screens.settings.AiSettingsScreen
import com.destiny.now.ui.screens.settings.AppearanceSettingsScreen
import com.destiny.now.ui.screens.settings.DataSettingsScreen
import com.destiny.now.ui.screens.settings.RemindersSettingsScreen
import com.destiny.now.ui.screens.settings.ScheduleSettingsScreen
import com.destiny.now.ui.screens.settings.SettingsHubScreen
import com.destiny.now.ui.screens.settings.WidgetSettingsScreen
import com.destiny.now.ui.screens.today.TodayScreen
import kotlinx.serialization.Serializable

@Serializable data object TodayRoute
@Serializable data class FocusRoute(val taskId: String)
@Serializable data object SettingsRoute
@Serializable data object AppearanceSettingsRoute
@Serializable data object WidgetSettingsRoute
@Serializable data object RemindersSettingsRoute
@Serializable data object ScheduleSettingsRoute
@Serializable data object AiSettingsRoute
@Serializable data object DataSettingsRoute
@Serializable data object AboutSettingsRoute

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DestinyNavHost(
    initialFocusTaskId: String?,
    onConsumeInitialTask: () -> Unit,
    quickAddDraftTitle: String? = null,
    onConsumeQuickAdd: () -> Unit = {},
    openAiVoiceMode: Boolean = false,
    onConsumeAiVoiceMode: () -> Unit = {}
) {
    val navController = rememberNavController()
    val slideSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val fadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    LaunchedEffect(initialFocusTaskId) {
        if (!initialFocusTaskId.isNullOrBlank()) {
            navController.navigate(FocusRoute(initialFocusTaskId)) {
                launchSingleTop = true
            }
            onConsumeInitialTask()
        }
    }

    // Solid theme-matched backdrop prevents any white/grey flash during screen transitions.
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        NavHost(
            navController = navController,
            startDestination = TodayRoute,
            enterTransition = {
                slideInHorizontally(animationSpec = slideSpec) { it / 6 } +
                    fadeIn(animationSpec = fadeSpec)
            },
            exitTransition = {
                slideOutHorizontally(animationSpec = slideSpec) { -it / 10 } +
                    fadeOut(animationSpec = fadeSpec)
            },
            popEnterTransition = {
                slideInHorizontally(animationSpec = slideSpec) { -it / 10 } +
                    fadeIn(animationSpec = fadeSpec)
            },
            popExitTransition = {
                slideOutHorizontally(animationSpec = slideSpec) { it / 6 } +
                    fadeOut(animationSpec = fadeSpec)
            }
        ) {
            composable<TodayRoute> {
                TodayScreen(
                    onOpenFocus = { taskId -> navController.navigate(FocusRoute(taskId)) },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    quickAddDraftTitle = quickAddDraftTitle,
                    onConsumeQuickAdd = onConsumeQuickAdd,
                    openAiVoiceMode = openAiVoiceMode,
                    onConsumeAiVoiceMode = onConsumeAiVoiceMode
                )
            }
            composable<FocusRoute> { entry ->
                val route = entry.toRoute<FocusRoute>()
                FocusScreen(taskId = route.taskId, onBack = { navController.popBackStack() })
            }
            composable<SettingsRoute> {
                SettingsHubScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAppearance = { navController.navigate(AppearanceSettingsRoute) },
                    onOpenWidget = { navController.navigate(WidgetSettingsRoute) },
                    onOpenReminders = { navController.navigate(RemindersSettingsRoute) },
                    onOpenSchedule = { navController.navigate(ScheduleSettingsRoute) },
                    onOpenAi = { navController.navigate(AiSettingsRoute) },
                    onOpenData = { navController.navigate(DataSettingsRoute) },
                    onOpenAbout = { navController.navigate(AboutSettingsRoute) }
                )
            }
            composable<AppearanceSettingsRoute> { AppearanceSettingsScreen(onBack = { navController.popBackStack() }) }
            composable<WidgetSettingsRoute> { WidgetSettingsScreen(onBack = { navController.popBackStack() }) }
            composable<RemindersSettingsRoute> { RemindersSettingsScreen(onBack = { navController.popBackStack() }) }
            composable<ScheduleSettingsRoute> { ScheduleSettingsScreen(onBack = { navController.popBackStack() }) }
            composable<AiSettingsRoute> { AiSettingsScreen(onBack = { navController.popBackStack() }) }
            composable<DataSettingsRoute> { DataSettingsScreen(onBack = { navController.popBackStack() }) }
            composable<AboutSettingsRoute> { AboutSettingsScreen(onBack = { navController.popBackStack() }) }
        }
    }
}
