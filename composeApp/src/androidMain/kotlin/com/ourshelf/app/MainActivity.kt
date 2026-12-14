package com.ourshelf.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ourshelf.app.core.DeepLinks
import com.ourshelf.app.ui.navigation.OurshelfApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Ekran döndürme gibi yeniden oluşturmalarda aynı bağlantı ikinci kez işlenmesin.
        if (savedInstanceState == null) handleDeepLink(intent)
        setContent { OurshelfApp() }
    }

    /** Uygulama açıkken gelen davet bağlantıları (launchMode = singleTop). */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        intent?.dataString?.let(DeepLinks::handle)
    }
}
