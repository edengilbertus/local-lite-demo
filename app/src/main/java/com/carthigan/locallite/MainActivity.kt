package com.carthigan.locallite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.carthigan.locallite.data.local.PreferencesManager
import com.carthigan.locallite.data.model.AppModel
import com.carthigan.locallite.inference.ModelManager
import com.carthigan.locallite.navigation.LocalLiteNavGraph
import com.carthigan.locallite.ui.theme.LocalLiteTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var modelManager: ModelManager

    @Inject
    lateinit var preferences: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                // Release model when app goes to background
                modelManager.releaseModel()
            }

            override fun onStart(owner: LifecycleOwner) {
                // Reload last model when app returns to foreground
                val lastModelId = preferences.lastModelId ?: return
                val model = try {
                    AppModel.valueOf(lastModelId)
                } catch (_: Exception) { return }

                if (modelManager.isModelDownloaded(model)) {
                    CoroutineScope(Dispatchers.Main).launch {
                        modelManager.loadModel(model, preferences.temperature)
                    }
                }
            }
        })

        setContent {
            LocalLiteTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    LocalLiteNavGraph()
                }
            }
        }
    }
}
