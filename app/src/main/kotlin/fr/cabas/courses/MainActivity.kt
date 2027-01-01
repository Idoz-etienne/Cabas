package fr.cabas.courses

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.cabas.courses.ui.CabasNavigation
import fr.cabas.courses.ui.theme.CabasTheme
import fr.cabas.courses.ui.theme.isDark

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as CabasApp
        setContent {
            val choice by app.theme.choice.collectAsStateWithLifecycle()
            val dark = choice.isDark()
            val decorated by app.decor.on.collectAsStateWithLifecycle()
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(style, style)
            }
            CabasTheme(dark, decorated) { CabasNavigation(app) }
        }
    }
}
