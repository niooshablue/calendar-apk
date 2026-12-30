package ir.niooshablue.calendarapk

import android.Manifest
import android.content.Intent
import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState
import ir.niooshablue.calendarapk.nav.AppNav
import ir.niooshablue.calendarapk.widget.Widgets
import ir.niooshablue.calendarapk.ui.CalendarScreen
import ir.niooshablue.calendarapk.ui.SettingsScreen
import ir.niooshablue.calendarapk.ui.TasksScreen
import ir.niooshablue.calendarapk.ui.theme.CalendarTheme
import ir.niooshablue.calendarapk.ui.theme.HolidayStore
import ir.niooshablue.calendarapk.ui.theme.OccasionStore
import ir.niooshablue.calendarapk.ui.theme.ThemeStore

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // باز شدن از نوتیفیکیشن یا ویجت (فقط بار اول، نه بعد از چرخش صفحه)
        if (savedInstanceState == null) AppNav.handle(intent)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                val context = LocalContext.current
                var themeIndex by rememberSaveable { mutableIntStateOf(ThemeStore.get(context)) }
                var holidaysEnabled by rememberSaveable { mutableStateOf(HolidayStore.get(context)) }
                var lunarOffset by rememberSaveable { mutableIntStateOf(HolidayStore.getLunarOffset(context)) }
                var occasionsEnabled by rememberSaveable { mutableStateOf(OccasionStore.get(context)) }
                CalendarTheme(themeIndex) {
                    NotificationPermissionRequester()
                    AppRoot(
                        themeIndex = themeIndex,
                        holidaysEnabled = holidaysEnabled,
                        lunarOffset = lunarOffset,
                        onThemeChange = {
                            themeIndex = it
                            ThemeStore.set(context, it)
                        },
                        onHolidaysChange = {
                            holidaysEnabled = it
                            HolidayStore.set(context, it)
                            Widgets.refreshAll(context)
                        },
                        onLunarOffsetChange = {
                            lunarOffset = it
                            HolidayStore.setLunarOffset(context, it)
                            Widgets.refreshAll(context)
                        },
                        occasionsEnabled = occasionsEnabled,
                        onOccasionsChange = {
                            occasionsEnabled = it
                            OccasionStore.set(context, it)
                            Widgets.refreshAll(context)
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        AppNav.handle(intent)
    }
}

@Composable
private fun NotificationPermissionRequester() {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
private fun AppRoot(
    vm: AppViewModel = viewModel(),
    themeIndex: Int,
    holidaysEnabled: Boolean,
    lunarOffset: Int,
    occasionsEnabled: Boolean,
    onThemeChange: (Int) -> Unit,
    onHolidaysChange: (Boolean) -> Unit,
    onLunarOffsetChange: (Int) -> Unit,
    onOccasionsChange: (Boolean) -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val nav by AppNav.requests.collectAsState()
    LaunchedEffect(nav) {
        val req = nav ?: return@LaunchedEffect
        tab = req.tab
        // درخواست‌های تب تقویم را خود صفحهٔ تقویم مصرف می‌کند
        if (req.tab != AppNav.TAB_CALENDAR) AppNav.consume(req)
    }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val tabs = listOf(
        Icons.Filled.Event to "تقویم",
        Icons.Filled.List to "کارها",
        Icons.Filled.Settings to "تنظیمات"
    )
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!landscape) {
                NavigationBar {
                    tabs.forEachIndexed { i, (icon, label) ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Icon(icon, contentDescription = null) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    ) { scaffoldPad ->
        // در حالت افقی نوار ناوبری به کنار صفحه می‌رود تا ارتفاع برای تقویم بماند
        val dir = LocalLayoutDirection.current
        val pad = if (landscape) PaddingValues(
            top = scaffoldPad.calculateTopPadding(),
            bottom = scaffoldPad.calculateBottomPadding(),
            end = scaffoldPad.calculateEndPadding(dir)
        ) else scaffoldPad
        Row(modifier = Modifier.fillMaxSize()) {
            if (landscape) {
                NavigationRail(modifier = Modifier.fillMaxHeight()) {
                    Spacer(Modifier.weight(1f))
                    tabs.forEachIndexed { i, (icon, label) ->
                        NavigationRailItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Icon(icon, contentDescription = null) },
                            label = { Text(label) }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
        Crossfade(targetState = tab, label = "tabs") { t ->
            when (t) {
                0 -> CalendarScreen(
                    vm = vm,
                    pad = pad,
                    holidaysEnabled = holidaysEnabled,
                    lunarOffset = lunarOffset,
                    occasionsEnabled = occasionsEnabled,
                    navRequest = nav?.takeIf { it.tab == AppNav.TAB_CALENDAR },
                    onNavHandled = { AppNav.consume(it) }
                )
                1 -> TasksScreen(vm, pad)
                else -> SettingsScreen(
                    vm = vm,
                    pad = pad,
                    themeIndex = themeIndex,
                    onThemeChange = onThemeChange,
                    holidaysEnabled = holidaysEnabled,
                    onHolidaysChange = onHolidaysChange,
                    lunarOffset = lunarOffset,
                    onLunarOffsetChange = onLunarOffsetChange,
                    occasionsEnabled = occasionsEnabled,
                    onOccasionsChange = onOccasionsChange
                )
            }
        }
            }
        }
    }
}
