package com.brooknimuit.purduepetesplate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import com.brooknimuit.purduepetesplate.ui.PurduePlateTheme
import com.brooknimuit.purduepetesplate.ui.PurduePlateApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PurduePlateTheme {
                PurduePlateApp(
                    repository = (application as PurduePlateApp).repository
                )
            }
        }
    }
}
