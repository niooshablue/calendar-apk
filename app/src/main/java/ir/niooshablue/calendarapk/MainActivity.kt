package ir.niooshablue.calendarapk

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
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
    onThemeChange: (Int) -> Unit,
    onHolidaysChange: (Boolean) -> Unit,
    onLunarOffsetChange: (Int) -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val nav by AppNav.requests.collectAsState()
    LaunchedEffect(nav) {
        val req = nav ?: return@LaunchedEffect
        tab = req.tab
        // درخواست‌های تب تقویم را خود صفحهٔ تقویم مصرف می‌کند
        if (req.tab != AppNav.TAB_CALENDAR) AppNav.consume(req)
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Filled.Event, contentDescription = null) },
                    label = { Text("تقویم") }
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Filled.List, contentDescription = null) },
                    label = { Text("کارها") }
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    label = { Text("تنظیمات") }
                )
            }
        }
    ) { pad ->
        Crossfade(targetState = tab, label = "tabs") { t ->
            when (t) {
                0 -> CalendarScreen(
                    vm = vm,
                    pad = pad,
                    holidaysEnabled = holidaysEnabled,
                    lunarOffset = lunarOffset,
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
                    onLunarOffsetChange = onLunarOffsetChange
                )
            }
        }
    }
}
