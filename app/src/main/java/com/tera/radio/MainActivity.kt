package com.tera.radio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.tera.radio.data.RadioRepository
import com.tera.radio.player.RadioPlayer
import com.tera.radio.ui.TeraApp
import com.tera.radio.ui.theme.TeraTheme
import com.tera.radio.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current.applicationContext
            val repo = remember { RadioRepository(context) }
            val player = remember { RadioPlayer(context) }
            val themeModeName by repo.themeMode.collectAsState(initial = "DARK")
            val themeMode = runCatching { ThemeMode.valueOf(themeModeName) }.getOrDefault(ThemeMode.DARK)
            DisposableEffect(Unit) {
                player.connect()
                onDispose { player.release() }
            }
            TeraTheme(mode = themeMode) {
                TeraApp(repo = repo, player = player)
            }
        }
    }
}
