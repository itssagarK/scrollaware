package com.sagar.scrollaware.ui.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.*
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner

/**
 * Manages the lifecycle and display of floating overlays using WindowManager.
 * Supports Jetpack Compose for rich UI.
 */
class OverlayManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var currentOverlay: View? = null

    /**
     * Shows a full-screen overlay with Compose content.
     */
    fun showFullScreenOverlay(content: @Composable () -> Unit) {
        removeOverlay()
        
        val composeView = createComposeView(content)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        windowManager.addView(composeView, params)
        currentOverlay = composeView
    }

    /**
     * Shows a banner overlay at the top of the screen.
     */
    fun showBannerOverlay(content: @Composable () -> Unit) {
        removeOverlay()
        
        val composeView = createComposeView(content)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP
            y = 100 // Padding from top
        }

        windowManager.addView(composeView, params)
        currentOverlay = composeView
    }

    fun removeOverlay() {
        currentOverlay?.let {
            windowManager.removeView(it)
            currentOverlay = null
        }
    }

    private fun createComposeView(content: @Composable () -> Unit): View {
        return ComposeView(context).apply {
            setContent {
                content()
            }
            
            // Required for Jetpack Compose to work in a WindowManager
            val lifecycleOwner = MyLifecycleOwner()
            lifecycleOwner.performRestore(null)
            lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
            
            // Use reflection as a workaround for mysterious compiler unresolved references
            try {
                Class.forName("androidx.lifecycle.ViewTreeLifecycleOwner")
                    .getMethod("set", View::class.java, LifecycleOwner::class.java)
                    .invoke(null, this, lifecycleOwner)
                
                Class.forName("androidx.savedstate.ViewTreeSavedStateRegistryOwner")
                    .getMethod("set", View::class.java, SavedStateRegistryOwner::class.java)
                    .invoke(null, this, lifecycleOwner)
                
                Class.forName("androidx.lifecycle.ViewTreeViewModelStoreOwner")
                    .getMethod("set", View::class.java, ViewModelStoreOwner::class.java)
                    .invoke(null, this, lifecycleOwner)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private class MyLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val store = ViewModelStore()
        private val savedStateRegistryController = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = lifecycleRegistry
        override val viewModelStore: ViewModelStore get() = store
        override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

        fun handleLifecycleEvent(event: Lifecycle.Event) {
            lifecycleRegistry.handleLifecycleEvent(event)
        }

        fun performRestore(savedState: android.os.Bundle?) {
            savedStateRegistryController.performRestore(savedState)
        }
    }
}
