package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import android.content.Intent
import androidx.compose.runtime.LaunchedEffect
import com.example.ui.MainApp
import com.example.ui.MainViewModel
import com.example.ui.theme.MyApplicationTheme
import com.startapp.sdk.adsbase.StartAppSDK
import com.startapp.sdk.adsbase.StartAppAd

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

    // Initialize Start.io
    StartAppSDK.init(this, "207804375", false)
    StartAppAd.disableSplash()
    StartAppSDK.setTestAdsEnabled(BuildConfig.DEBUG)

    setContent {
      val mainViewModel: MainViewModel = viewModel()
      val selectedTheme by mainViewModel.selectedTheme.collectAsState()
      val isDarkMode by mainViewModel.isDarkMode.collectAsState()
      
      // Handle Deep Link
      LaunchedEffect(intent) {
          handleIntent(intent, mainViewModel)
      }

      MyApplicationTheme(themeName = selectedTheme, isDark = isDarkMode) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          MainApp(viewModel = mainViewModel)
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
      super.onNewIntent(intent)
      // Note: In a real app, you'd pass this to a State or directly to ViewModel
  }

  private fun handleIntent(intent: Intent?, viewModel: MainViewModel) {
      intent?.data?.let { uri ->
          val isAppLink = uri.host == "25-live.app" && uri.path?.startsWith("/play") == true
          val isCustomScheme = (uri.scheme == "looplive" || uri.scheme == "loolive") && uri.host == "play"
          
          if (isAppLink || isCustomScheme) {
              val shareId = uri.getQueryParameter("id")
              if (shareId != null) {
                  viewModel.handleSharedLink(shareId) { url, title ->
                      viewModel.startPlaying(url, title, isLive = true)
                  }
              }
          }
      }
  }
}

