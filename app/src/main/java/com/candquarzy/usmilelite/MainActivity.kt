package com.candquarzy.usmilelite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme(
                primary = Color(0xff94e4cd), onPrimary = Color(0xff00382f),
                primaryContainer = Color(0xff104c43), onPrimaryContainer = Color(0xffb3f7e0),
                surface = Color(0xff101815), onSurface = Color(0xffe1efe9),
                surfaceContainer = Color(0xff1d2925), onSurfaceVariant = Color(0xffbdcec7),
            ) else lightColorScheme(
                primary = Color(0xff006357), onPrimary = Color.White,
                primaryContainer = Color(0xffb8f2dc), onPrimaryContainer = Color(0xff063d35),
                surface = Color(0xfff3f8f5), onSurface = Color(0xff132f28),
                surfaceContainer = Color.White, onSurfaceVariant = Color(0xff4e645e),
            )
            MaterialExpressiveTheme(colorScheme = colors) {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.Center) {
                        Text("usmile lite", style = MaterialTheme.typography.headlineMedium)
                    }
                }
            }
        }
    }
}
