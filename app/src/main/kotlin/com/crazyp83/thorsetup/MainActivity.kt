package com.crazyp83.thorsetup

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.crazyp83.thorsetup.ui.ThorApp
import com.crazyp83.thorsetup.ui.ThorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ThorTheme {
                ThorApp()
            }
        }
    }
}
