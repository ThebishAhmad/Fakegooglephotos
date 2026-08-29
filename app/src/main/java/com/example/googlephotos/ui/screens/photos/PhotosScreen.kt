package com.example.googlephotos.ui.screens.photos

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.googlephotos.data.model.MemoryItem
import com.example.googlephotos.data.model.PhotoItem
import com.example.googlephotos.data.repository.PhotoRepository
import com.example.googlephotos.ui.components.AccountModal
import com.example.googlephotos.ui.components.DateGroupedGrid
import com.example.googlephotos.ui.components.GooglePhotosTopBar
import com.example.googlephotos.ui.components.MemoriesRow
import com.example.googlephotos.ui.components.MemoryViewerModal
import com.example.googlephotos.ui.components.SelectionTopBar
import kotlinx.coroutines.launch

import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton

@Composable
fun PhotosScreen(
    repository: PhotoRepository,
    onPhotoClick: (PhotoItem) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onTriggerSecretSequence: () -> Unit,
    onAddPhotos: () -> Unit,
    modifier: Modifier = Modifier
) {
    val photos by repository.photos.collectAsState()
    val memories by repository.memories.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var selectedPhotoIds by remember { mutableStateOf(setOf<String>()) }
    val isSelectionMode = selectedPhotoIds.isNotEmpty()

    var showAccountModal by remember { mutableStateOf(false) }
    var activeMemoryForViewer by remember { mutableStateOf<MemoryItem?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Bar
            if (isSelectionMode) {
                SelectionTopBar(
                    selectedCount = selectedPhotoIds.size,
                    onClearSelection = { selectedPhotoIds = emptySet() },
                    onShareSelected = {
                        val selectedPhotos = photos.filter { it.id in selectedPhotoIds }
                        if (selectedPhotos.isNotEmpty()) {
                            val shareIntent = Intent().apply {
                                action = if (selectedPhotos.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE
                                type = "image/*"
                                if (selectedPhotos.size == 1) {
                                    putExtra(Intent.EXTRA_STREAM, selectedPhotos.first().uri)
                                } else {
                                    putParcelableArrayListExtra(
                                        Intent.EXTRA_STREAM,
                                        ArrayList(selectedPhotos.map { it.uri })
                                    )
                                }
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share photos"))
                        }
                    },
                    onAddToAlbum = { /* Add to album sheet */ },
                    onDeleteSelected = {
                        scope.launch {
                            for (id in selectedPhotoIds) {
                                repository.removePhotoFromApp(id)
                            }
                            selectedPhotoIds = emptySet()
                        }
                    },
                    onSelectAll = {
                        selectedPhotoIds = photos.map { it.id }.toSet()
                    }
                )
            } else {
                GooglePhotosTopBar(
                    onAddPhotosClick = onAddPhotos,
                    onSearchClick = onNavigateToSearch,
                    onAccountClick = { showAccountModal = true },
                    onSecretLongPress = onTriggerSecretSequence
                )
            }

            if (photos.isEmpty()) {
                // Authentic Google Photos Empty State
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            modifier = Modifier.size(100.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoLibrary,
                                    contentDescription = null,
                                    tint = Color(0xFF4285F4),
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = "No photos yet",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "No photos or videos yet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        TextButton(
                            onClick = {
                                scope.launch {
                                    repository.addSamplePhotos()
                                }
                            }
                        ) {
                            Text("Add sample photos for demo", color = Color(0xFF1A73E8), fontSize = 14.sp)
                        }
                    }
                }
            } else {
                // Memories Row (if any)
                if (!isSelectionMode && memories.isNotEmpty()) {
                    MemoriesRow(
                        memories = memories,
                        onMemoryClick = { activeMemoryForViewer = it }
                    )
                }

                // Date Grouped Photo Grid
                DateGroupedGrid(
                    photos = photos,
                    selectedPhotoIds = selectedPhotoIds,
                    isSelectionMode = isSelectionMode,
                    onPhotoClick = { photo ->
                        if (isSelectionMode) {
                            selectedPhotoIds = if (photo.id in selectedPhotoIds) {
                                selectedPhotoIds - photo.id
                            } else {
                                selectedPhotoIds + photo.id
                            }
                        } else {
                            onPhotoClick(photo)
                        }
                    },
                    onPhotoLongClick = { photo ->
                        selectedPhotoIds = selectedPhotoIds + photo.id
                    },
                    onHeaderSelectToggle = { groupPhotoIds ->
                        val allInGroupSelected = groupPhotoIds.all { it in selectedPhotoIds }
                        selectedPhotoIds = if (allInGroupSelected) {
                            selectedPhotoIds - groupPhotoIds.toSet()
                        } else {
                            selectedPhotoIds + groupPhotoIds.toSet()
                        }
                    }
                )
            }
        }

        // Account Modal
        if (showAccountModal) {
            AccountModal(
                onDismiss = { showAccountModal = false },
                onNavigateToSettings = {
                    showAccountModal = false
                    onNavigateToSettings()
                },
                onSecretSequenceTriggered = {
                    showAccountModal = false
                    onTriggerSecretSequence()
                },
                photoCount = photos.size
            )
        }

        // Fullscreen Memory Story Viewer
        if (activeMemoryForViewer != null) {
            MemoryViewerModal(
                memory = activeMemoryForViewer!!,
                allPhotos = photos,
                onDismiss = { activeMemoryForViewer = null },
                onToggleFavorite = { id ->
                    scope.launch { repository.toggleFavorite(id) }
                }
            )
        }
    }
}
