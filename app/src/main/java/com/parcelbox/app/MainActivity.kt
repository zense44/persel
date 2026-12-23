package com.parcelbox.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.parcelbox.app.ui.MainScreen
import com.parcelbox.app.ui.theme.ParcelBoxTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ParcelBoxTheme {
                MainScreen()
            }
        }
    }
}
