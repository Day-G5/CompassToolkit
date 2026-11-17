package com.dextral.toolkit.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SquareFoot
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.dextral.toolkit.AppContainer
import com.dextral.toolkit.BuildConfig
import com.dextral.toolkit.ads.BannerAd

private enum class Tool(val label: String, val icon: ImageVector) {
    Compass("Compass", Icons.Filled.Explore),
    Level("Level", Icons.Filled.Adjust),
    Ruler("Ruler", Icons.Filled.Straighten),
    Angle("Angle", Icons.Filled.SquareFoot),
    Sound("Sound", Icons.Filled.Mic),
    Light("Light", Icons.Filled.FlashlightOn),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(c: AppContainer, activity: Activity) {
    var tool by rememberSaveable { mutableStateOf(Tool.Compass) }
    var showMenu by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val adsRemoved by c.billing.adsRemoved.collectAsState()
    val adsReady by c.ads.ready.collectAsState()
    val ctx = LocalContext.current

    LaunchedEffect(Unit) {
        c.billing.messages.collect { snackbar.showSnackbar(ctx.getString(it)) }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(tool.label) },
                actions = { IconButton({ showMenu = true }) { Icon(Icons.Filled.MoreVert, "Menu") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Column {
                if (adsReady && !adsRemoved) BannerAd()
                NavigationBar {
                    Tool.values().forEach { t ->
                        NavigationBarItem(
                            selected = t == tool,
                            onClick = {
                                if (t != tool) {
                                    tool = t
                                    c.ads.onToolSwitched(activity) {}
                                }
                            },
                            icon = { Icon(t.icon, t.label) },
                            label = { Text(t.label) },
                        )
                    }
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            // Only the selected tool is composed, so only its sensor/mic is ever registered.
            when (tool) {
                Tool.Compass -> CompassScreen(c.caps, c.prefs)
                Tool.Level -> LevelScreen(c.caps, c.prefs)
                Tool.Ruler -> RulerScreen(c.prefs)
                Tool.Angle -> ProtractorScreen(c.caps, c.prefs)
                Tool.Sound -> SoundScreen(c.caps)
                Tool.Light -> FlashlightScreen(c.caps)
            }
        }
    }

    if (showMenu) {
        val price by c.billing.price.collectAsState()
        val privacyRequired by c.ads.privacyOptionsRequired.collectAsState()
        AlertDialog(
            onDismissRequest = { showMenu = false },
            title = { Text("Compass Toolkit") },
            text = {
                Column {
                    Text(if (adsRemoved) "Ads removed. Thank you!" else "Support the app and remove ads with a one-time purchase.")
                    if (!adsRemoved) TextButton({ c.billing.purchase(activity); showMenu = false }) {
                        Text("Remove ads" + (price?.let { " ($it)" } ?: ""))
                    }
                    if (!adsRemoved) TextButton({ c.billing.start() }) { Text("Restore purchase") }
                    if (privacyRequired) TextButton({ showMenu = false; c.ads.showPrivacyOptions(activity) }) { Text("Ad privacy choices") }
                    TextButton({ ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_POLICY_URL))) }) { Text("Privacy policy") }
                    Text("Version ${BuildConfig.VERSION_NAME}")
                }
            },
            confirmButton = { TextButton({ showMenu = false }) { Text("Close") } },
        )
    }
}
