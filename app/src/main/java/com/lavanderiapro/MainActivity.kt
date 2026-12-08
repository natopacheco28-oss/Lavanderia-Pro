package com.lavanderiapro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.lavanderiapro.ui.navigation.LavanderiaNavGraph
import com.lavanderiapro.ui.theme.LavanderiaProTheme

/**
 * Única Activity de la app. Toda la interfaz vive en Jetpack Compose
 * y la navegación en ui/navigation/NavGraph.kt.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Abre la base en segundo plano para que la primera pantalla no espere.
        Thread {
            runCatching { AppContainer.db(applicationContext).readableDatabase }
        }.start()

        setContent {
            LavanderiaProTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val navController = rememberNavController()
                        LavanderiaNavGraph(navController = navController)
                    }
                }
            }
        }
    }
}
