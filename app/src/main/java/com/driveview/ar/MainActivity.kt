package com.driveview.ar

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.driveview.ar.core.designsystem.DriveViewTheme
import com.driveview.ar.navigation.DriveViewContent
import dagger.hilt.android.AndroidEntryPoint

private const val ANDROID_17 = 37

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Debug builds on Android 17 need this to reach the development server. Once allowed, Android stops asking.
        if (BuildConfig.DEBUG && Build.VERSION.SDK_INT >= ANDROID_17 && savedInstanceState == null) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_LOCAL_NETWORK), 0)
        }
        val lightBars = SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK)
        enableEdgeToEdge(statusBarStyle = lightBars, navigationBarStyle = lightBars)
        setContent {
            DriveViewTheme {
                DriveViewContent()
            }
        }
    }
}
