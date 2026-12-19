package com.dronerange.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.dronerange.app.data.AppLanguage
import com.dronerange.app.data.AppPreferences
import com.dronerange.app.ui.DroneRangeApp
import com.dronerange.app.ui.theme.DroneRangeTheme
import org.osmdroid.config.Configuration
import java.io.File

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val lang = AppPreferences(newBase).getLanguage()
        val config = newBase.resources.configuration
        config.setLocale(lang.toLocale())
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = AppPreferences(this)
        val config = Configuration.getInstance()
        config.userAgentValue = packageName
        config.osmdroidBasePath = File(cacheDir, "osmdroid")
        config.osmdroidTileCache = File(config.osmdroidBasePath, "tiles")

        setContent {
            var language by remember { mutableStateOf(prefs.getLanguage()) }
            DroneRangeTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    DroneRangeApp(
                        language = language,
                        onLanguageChange = { selected ->
                            prefs.setLanguage(selected)
                            language = selected
                            recreate()
                        }
                    )
                }
            }
        }
    }
}