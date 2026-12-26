package com.boxremote.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.boxremote.app.hid.HidControllerHolder
import com.boxremote.app.ui.BoxRemoteApp
import com.boxremote.app.ui.theme.DovixRemoteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE),
        )
        super.onCreate(savedInstanceState)

        val hidController = HidControllerHolder.get(this)

        setContent {
            DovixRemoteTheme {
                BoxRemoteApp(hidController = hidController)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing && !isChangingConfigurations) {
            HidControllerHolder.release()
        }
    }
}
