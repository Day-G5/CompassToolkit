package com.dextral.toolkit

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dextral.toolkit.ui.AppRoot
import com.dextral.toolkit.ui.ToolkitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val container = (application as ToolkitApp).container
        container.billing.start()
        container.ads.start(this)
        setContent { ToolkitTheme { AppRoot(container, this) } }
    }
}
