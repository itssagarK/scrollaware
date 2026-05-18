package com.sagar.scrollaware

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.sagar.scrollaware.data.UsageRepository
import com.sagar.scrollaware.ui.screens.UsageScreen
import com.sagar.scrollaware.ui.theme.ScrollAwareTheme
import com.sagar.scrollaware.ui.viewmodel.UsageViewModel

/**
 * The main entry point of the application.
 * This activity sets up the UI and initializes the ViewModel with its dependencies.
 */
class MainActivity : ComponentActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Manual Dependency Injection (Simple for MVP)
        val repository = UsageRepository(applicationContext)
        val viewModel = UsageViewModel(repository, applicationContext)
        
        enableEdgeToEdge()
        setContent {
            ScrollAwareTheme {
                // Observe lifecycle events to refresh permission status when user returns to app
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.checkPermission()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    // Main usage dashboard screen
                    UsageScreen(
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}
