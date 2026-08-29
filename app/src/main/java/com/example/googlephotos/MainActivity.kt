package com.example.googlephotos

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.googlephotos.data.repository.PhotoRepository
import com.example.googlephotos.ui.GooglePhotosApp
import com.example.googlephotos.ui.theme.GooglePhotosTheme

class MainActivity : ComponentActivity() {

    private lateinit var photoRepository: PhotoRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        photoRepository = PhotoRepository(applicationContext)

        val imageLoader = coil.ImageLoader.Builder(this)
            .components {
                add(coil.decode.VideoFrameDecoder.Factory())
            }
            .build()

        setContent {
            androidx.compose.runtime.CompositionLocalProvider(coil.compose.LocalImageLoader provides imageLoader) {
                GooglePhotosTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        GooglePhotosApp(
                            repository = photoRepository,
                            onCloseApp = { moveTaskToBack(true) }
                        )
                    }
                }
            }
        }
    }
}