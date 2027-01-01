package com.tera.radio

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.tera.radio.data.RadioRepository
import com.tera.radio.player.RadioPlayer
import com.tera.radio.ui.TeraApp
import com.tera.radio.ui.theme.TeraTheme
import com.tera.radio.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    private val incomingStreamUrl = mutableStateOf<String?>(null)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingStreamUrl.value = intent.dataString
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.tera.radio.data.RadioLog.init(applicationContext)
        com.tera.radio.data.RadioLog.i("app", "Launched Tricklenet Planetary Radio")
        incomingStreamUrl.value = intent?.dataString
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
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
                TeraApp(
                    repo = repo,
                    player = player,
                    initialStreamUrl = incomingStreamUrl.value
                )
            }
        }
    }
}
