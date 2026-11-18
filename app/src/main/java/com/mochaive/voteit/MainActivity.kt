package com.mochaive.voteit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.navigation3.runtime.NavKey
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme
import com.mochaive.voteit.navigation.VoteitNavHost
import com.mochaive.voteit.navigation.startRoute
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        var start by mutableStateOf<NavKey?>(null)
        splash.setKeepOnScreenCondition { start == null }
        lifecycleScope.launch {
            val c = (application as VoteitApp).container
            val uid = c.authRepository.currentUserId()
            val complete = uid != null && c.profileRepository.getMyProfile()?.isComplete == true
            start = startRoute(uid != null, complete)
        }
        setContent {
            VoteitTheme {
                start?.let { VoteitNavHost(it) }
            }
        }
    }
}
