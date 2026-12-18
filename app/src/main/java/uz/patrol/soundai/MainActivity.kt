package uz.patrol.soundai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.patrol.soundai.domain.model.AppSettings
import uz.patrol.soundai.ui.navigation.PatrolAppRoot
import uz.patrol.soundai.ui.splash.SplashScreen
import uz.patrol.soundai.ui.theme.PatrolTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        val container = (application as PatrolApp).container
        // Splash faqat ilova sovuq ishga tushganda ko'rsatiladi (ekran burilishi yoki qaytishda emas).
        val coldStart = savedInstanceState == null

        setContent {
            val settings by container.settingsRepository.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            PatrolTheme(settings.themeMode) {
                var showSplash by rememberSaveable { mutableStateOf(coldStart) }
                AnimatedContent(
                    targetState = showSplash,
                    transitionSpec = { fadeIn(tween(550)) togetherWith fadeOut(tween(250)) },
                    label = "splashTransition"
                ) { splash ->
                    if (splash) SplashScreen(onFinished = { showSplash = false }) else PatrolAppRoot()
                }
            }
        }
    }
}
