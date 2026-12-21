package com.barabox.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.barabox.app.core.theme.BaraboxTheme
import com.barabox.app.navigation.BaraboxAppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BaraboxTheme {
                BaraboxAppRoot()
            }
        }
    }
}
