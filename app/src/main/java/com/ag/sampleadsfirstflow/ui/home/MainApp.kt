package com.ag.sampleadsfirstflow.ui.home

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.ui.component.ExitDialog
import com.ag.sampleadsfirstflow.ui.component.LocalTopInset
import com.ag.sampleadsfirstflow.ui.component.NotificationDialog
import com.ag.sampleadsfirstflow.ui.component.PermissionDialog
import com.ag.sampleadsfirstflow.ui.component.RatingDialog
import com.ag.sampleadsfirstflow.ui.editor.CustomTab
import com.ag.sampleadsfirstflow.ui.editor.EditorArgs
import com.ag.sampleadsfirstflow.ui.editor.EditorScreen
import com.ag.sampleadsfirstflow.ui.editor.EditorTarget
import com.ag.sampleadsfirstflow.ui.editor.EditorViewModel
import com.ag.sampleadsfirstflow.ui.explore.ExploreScreen
import com.ag.sampleadsfirstflow.ui.gestures.GesturesScreen
import com.ag.sampleadsfirstflow.ui.guide.GuideScreen
import com.ag.sampleadsfirstflow.ui.setting.LanguageScreen
import com.ag.sampleadsfirstflow.ui.setting.SettingsScreen
import com.ag.sampleadsfirstflow.ui.theme.AppColors
import com.ag.sampleadsfirstflow.ui.theme.AppTheme
import com.ag.sampleadsfirstflow.ui.theme.appText
import com.ag.sampleadsfirstflow.ui.themes.ThemesScreen
import com.ag.sampleadsfirstflow.utils.extensions.composeFeedbackEmail
import com.ag.sampleadsfirstflow.utils.extensions.openAccessibilitySettings
import com.ag.sampleadsfirstflow.utils.extensions.rateApp
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

private const val TOAST_MS = 2_500L

private enum class MainTab(@param:StringRes val title: Int, @param:DrawableRes val icon: Int) {
    HOME(R.string.tab_home, R.drawable.ic_eb_nav_home),
    EXPLORE(R.string.tab_explore, R.drawable.ic_eb_nav_explore),
    GESTURES(R.string.tab_gestures, R.drawable.ic_eb_nav_gestures),
}

@Composable
fun MainApp(askNotification: Boolean, onNotificationResult: (accepted: Boolean) -> Unit, viewModel: MainViewModel = koinViewModel()) = AppTheme {
    val nav = rememberNavController()
    val activity = LocalActivity.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val checked by viewModel.checked.collectAsStateWithLifecycle()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val isRated by viewModel.isRated.collectAsStateWithLifecycle()

    var showPermission by rememberSaveable { mutableStateOf(false) }
    var showRating by rememberSaveable { mutableStateOf(false) }
    var message by remember { mutableStateOf<Int?>(null) }
    // Đổi mỗi lần hiện để thông báo trùng nội dung vẫn được đếm giờ lại.
    var messageId by remember { mutableIntStateOf(0) }
    val showMessage: (Int) -> Unit = { res ->
        message = res
        messageId++
    }
    LaunchedEffect(messageId) {
        delay(TOAST_MS)
        message = null
    }

    CompositionLocalProvider(LocalTopInset provides viewModel.topInsetDp(settings, checked).dp) {
        Box(Modifier.fillMaxSize().background(Color.White)) {
            NavHost(nav, Routes.MAIN, enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) {
                composable(Routes.MAIN) {
                    MainTabs(
                        viewModel,
                        onNavigate = nav::open,
                        onToggle = {
                            if (!viewModel.toggle()) showPermission = true
                            else if (viewModel.settings.value.emojiBatteryEnabled) showMessage(R.string.emoji_battery_is_on)
                        },
                        onAskRating = {
                            viewModel.onRatingShown()
                            showRating = true
                        },
                    )
                }
                composable(
                    Routes.EDITOR,
                    arguments = listOf(
                        navArgument(Routes.ARG_TARGET) { type = NavType.StringType },
                        navArgument(Routes.ARG_TAB) { nullable = true },
                        navArgument(Routes.ARG_PRESET) { type = NavType.IntType; defaultValue = Routes.NO_ID },
                        navArgument(Routes.ARG_THEME) { type = NavType.IntType; defaultValue = Routes.NO_ID },
                    ),
                ) { entry ->
                    val args = entry.arguments
                    val target = EditorTarget.fromKey(args?.getString(Routes.ARG_TARGET)) ?: EditorTarget.Custom
                    val presetId = args?.getInt(Routes.ARG_PRESET)?.takeIf { it != Routes.NO_ID }
                    val themeId = args?.getInt(Routes.ARG_THEME)?.takeIf { it != Routes.NO_ID }
                    EditorScreen(
                        koinViewModel<EditorViewModel> { parametersOf(EditorArgs(target, presetId, themeId)) },
                        CustomTab.fromKey(args?.getString(Routes.ARG_TAB)),
                        onClose = nav::close,
                        onRequestPermission = { showPermission = true },
                        onMessage = showMessage,
                    )
                }
                composable(Routes.THEMES) {
                    ThemesScreen(catalog.themes, settings.themeId, nav::close) { nav.open(Routes.custom(CustomTab.THEME, themeId = it)) }
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(viewModel.languageCode, !isRated, nav::close, { nav.open(Routes.LANGUAGE) }, { showRating = true })
                }
                composable(Routes.LANGUAGE) {
                    LanguageScreen(viewModel.languageCode, nav::close) { code ->
                        nav.close()
                        if (viewModel.setLanguage(code)) activity?.recreate()
                    }
                }
                composable(Routes.GUIDE) {
                    GuideScreen(
                        nav::close,
                        onOpenSettings = {
                            viewModel.onOpenAccessibilitySettings(true)
                            if (activity?.openAccessibilitySettings() != true) viewModel.onOpenAccessibilitySettings(false)
                        },
                        onResumed = {
                            if (viewModel.onGuideResumed()) {
                                nav.popBackStack(Routes.GUIDE, inclusive = true)
                                showMessage(R.string.emoji_battery_is_on)
                            }
                        },
                    )
                }
            }
            AnimatedVisibility(message != null, Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp), enter = fadeIn(), exit = fadeOut()) {
                // Giữ nội dung cuối trong lúc mờ dần.
                val last = remember { mutableStateOf(message) }
                message?.let { last.value = it }
                last.value?.let { Toast(stringResource(it)) }
            }
        }
        if (showPermission) {
            PermissionDialog(
                onAgree = {
                    showPermission = false
                    nav.open(Routes.GUIDE)
                },
                onDismiss = { showPermission = false },
            )
        }
        if (askNotification) NotificationDialog({ onNotificationResult(true) }, { onNotificationResult(false) })
        if (showRating) {
            RatingDialog(
                onSubmit = { toStore ->
                    showRating = false
                    viewModel.onRated()
                    if (toStore) activity?.rateApp() else activity?.composeFeedbackEmail()
                },
                onDismiss = { showRating = false },
            )
        }
    }
}

private fun NavHostController.open(route: String) = navigate(route) { launchSingleTop = true }

/** Không bao giờ gỡ màn gốc, kể cả khi bấm Back liên tiếp lúc đang chuyển màn. */
private fun NavHostController.close() {
    if (previousBackStackEntry != null) popBackStack()
}

@Composable
private fun Toast(text: String) = Row(
    Modifier.shadow(8.dp, RoundedCornerShape(24.dp)).background(AppColors.Text).padding(start = 12.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
        .semantics { liveRegion = LiveRegionMode.Polite },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
) {
    Icon(painterResource(R.drawable.ic_eb_check_circle), null, Modifier.size(24.dp), tint = Color.Unspecified)
    Text(text, Modifier.widthIn(max = 260.dp), style = appText(14, FontWeight.Medium, 20, Color.White))
}

@Composable
private fun MainTabs(viewModel: MainViewModel, onNavigate: (String) -> Unit, onToggle: () -> Unit, onAskRating: () -> Unit) {
    val activity = LocalActivity.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val checked by viewModel.checked.collectAsStateWithLifecycle()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val showCoachMark by viewModel.showCoachMark.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var showExit by rememberSaveable { mutableStateOf(false) }
    var switchBounds by remember { mutableStateOf<Rect?>(null) }

    BackHandler {
        when {
            showCoachMark -> viewModel.onCoachMarkDone()
            tab != MainTab.HOME -> tab = MainTab.HOME
            viewModel.shouldAskRating() -> onAskRating()
            else -> showExit = true
        }
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                when (tab) {
                    MainTab.HOME -> HomeScreen(settings, catalog, checked, onToggle, onNavigate) { switchBounds = it }
                    MainTab.EXPLORE -> ExploreScreen(catalog, { onNavigate(Routes.SETTINGS) }) { onNavigate(Routes.custom(presetId = it)) }
                    MainTab.GESTURES -> GesturesScreen(settings, checked, onToggle, viewModel::update) { onNavigate(Routes.SETTINGS) }
                }
            }
            BottomNav(tab) { tab = it }
        }
        val bounds = switchBounds
        if (showCoachMark && tab == MainTab.HOME && bounds != null) {
            CoachMark(bounds, onDismiss = viewModel::onCoachMarkDone) {
                viewModel.onCoachMarkDone()
                onToggle()
            }
        }
    }
    if (showExit) ExitDialog(onExit = { activity?.finish() }, onDismiss = { showExit = false })
}

@Composable
private fun BottomNav(selected: MainTab, onSelect: (MainTab) -> Unit) = Column(Modifier.background(Color.White)) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(AppColors.Divider))
    Row(Modifier.fillMaxWidth().height(71.dp).padding(horizontal = 16.dp)) {
        MainTab.entries.forEach { tab ->
            val color = if (tab == selected) AppColors.PrimaryStrong else AppColors.TextSecondary
            Column(
                Modifier.weight(1f).fillMaxHeight().clickable(role = Role.Tab) { onSelect(tab) }.semantics { this.selected = tab == selected },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                Icon(painterResource(tab.icon), null, Modifier.size(24.dp), tint = color)
                Text(stringResource(tab.title), style = appText(12, FontWeight.Medium, 16, color), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Làm tối cả màn, làm nổi switch ở [target] (px, theo gốc cửa sổ). Chạm vào đó là [onTarget], chỗ khác là [onDismiss]. */
@Composable
private fun CoachMark(target: Rect, onDismiss: () -> Unit, onTarget: () -> Unit) = Box(Modifier.fillMaxSize()) {
    val density = LocalDensity.current
    val hole = with(density) { Rect(target.left - 14.dp.toPx(), target.top - 11.dp.toPx(), target.right + 14.dp.toPx(), target.bottom + 11.dp.toPx()) }
    val label = stringResource(R.string.coach_mark_message)
    Canvas(
        Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .semantics { onClick(label) { onTarget(); true } }
            .pointerInput(hole) { detectTapGestures { if (hole.contains(it)) onTarget() else onDismiss() } },
    ) {
        val radius = CornerRadius(28.dp.toPx())
        drawRect(AppColors.Scrim)
        drawRoundRect(AppColors.Text, hole.topLeft, hole.size, radius, blendMode = BlendMode.Src)
        drawRoundRect(Color.White, hole.topLeft, hole.size, radius, style = Stroke(2.dp.toPx()))
        // Vẽ lại switch lớn và sáng hơn để nổi trên nền tối.
        val track = hole.deflate(8.dp.toPx())
        drawRoundRect(Color.White, track.topLeft, track.size, CornerRadius(track.height / 2))
        val knob = track.height / 2 - 4.dp.toPx()
        val knobX = if (layoutDirection == LayoutDirection.Rtl) track.right - track.height / 2 else track.left + track.height / 2
        drawCircle(AppColors.SwitchOff, knob, Offset(knobX, track.center.y))
    }
    Text(
        label,
        Modifier.align(Alignment.TopEnd).padding(horizontal = 28.dp).offset(y = with(density) { hole.bottom.toDp() } + 8.dp).widthIn(max = 232.dp)
            .clip(RoundedCornerShape(24.dp)).background(Color.White).padding(horizontal = 16.dp, vertical = 12.dp),
        style = appText(14, FontWeight.Medium, 20),
    )
}
