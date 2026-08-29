package com.example.googlephotos.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.googlephotos.data.model.PhotoItem
import com.example.googlephotos.data.repository.PhotoRepository
import com.example.googlephotos.ui.components.PinAuthDialog
import com.example.googlephotos.ui.screens.create.CreateScreen
import com.example.googlephotos.ui.screens.create.FeatureNotAvailableScreen
import com.example.googlephotos.ui.screens.editor.PhotoEditorScreen
import com.example.googlephotos.ui.screens.favorites.FavoritesScreen
import com.example.googlephotos.ui.screens.library.LibraryScreen
import com.example.googlephotos.ui.screens.photos.PhotosScreen
import com.example.googlephotos.ui.screens.search.SearchScreen
import com.example.googlephotos.ui.screens.settings.DiagnosticsScreen
import com.example.googlephotos.ui.screens.settings.SettingsScreen
import com.example.googlephotos.ui.screens.sharing.SharingScreen
import com.example.googlephotos.ui.screens.viewer.PhotoViewerScreen
import kotlinx.coroutines.launch

enum class MainTab(val label: String) {
    PHOTOS("Photos"),
    COLLECTIONS("Collections"),
    CREATE("Create"),
    SEARCH("Search")
}

sealed class AppDestination {
    data class Main(val tab: MainTab = MainTab.PHOTOS) : AppDestination()
    data class Viewer(val photoId: String, val photosContext: List<PhotoItem>? = null) : AppDestination()
    data class Editor(val photo: PhotoItem) : AppDestination()
    data object Settings : AppDestination()
    data object Diagnostics : AppDestination()
    data object Favorites : AppDestination()
    data object FeatureNotAvailable : AppDestination()
}

@Composable
fun GooglePhotosApp(
    repository: PhotoRepository,
    onCloseApp: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentDestination by remember { mutableStateOf<AppDestination>(AppDestination.Main(MainTab.PHOTOS)) }
    var currentTab by remember { mutableStateOf(MainTab.PHOTOS) }
    var selectedAlbumIdForDetail by remember { mutableStateOf<String?>(null) }

    var showPinDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    
    val tabHistory = remember { androidx.compose.runtime.mutableStateListOf<MainTab>() }
    val secretPattern = listOf(
        MainTab.PHOTOS, MainTab.COLLECTIONS, MainTab.CREATE,
        MainTab.COLLECTIONS, MainTab.PHOTOS, MainTab.CREATE, MainTab.PHOTOS
    )

    fun onTabClicked(tab: MainTab) {
        if (currentTab == tab && tab == MainTab.COLLECTIONS) {
            selectedAlbumIdForDetail = null
        }
        currentTab = tab
        currentDestination = AppDestination.Main(tab)
        
        tabHistory.add(tab)
        if (tabHistory.size > 7) {
            tabHistory.removeAt(0)
        }
        if (tabHistory.toList() == secretPattern) {
            showPinDialog = true
            tabHistory.clear()
        }
    }

    val allPhotos by repository.photos.collectAsState()

    // System Photo Picker launcher for explicit user photo authorization
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val importedCount = repository.importPhotos(uris, context.contentResolver)
                Toast.makeText(context, "Added $importedCount photo(s)", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Back button handling
    BackHandler(enabled = true) {
        when (val dest = currentDestination) {
            is AppDestination.Viewer,
            is AppDestination.Editor,
            is AppDestination.Settings,
            is AppDestination.Favorites,
            is AppDestination.FeatureNotAvailable -> {
                currentDestination = AppDestination.Main(currentTab)
            }
            is AppDestination.Diagnostics -> {
                currentDestination = AppDestination.Settings
            }
            is AppDestination.Main -> {
                if (dest.tab != MainTab.PHOTOS) {
                    onTabClicked(MainTab.PHOTOS)
                } else {
                    onCloseApp()
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (currentDestination is AppDestination.Main) {
                // Detached Two-Piece Floating Bottom Navigation Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 16.dp) // 16dp hover above bottom screen margin
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Primary Floating Capsule (Left/Center Pill)
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            tonalElevation = 3.dp,
                            shadowElevation = 4.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Photos Tab
                                FloatingTabItem(
                                    selected = currentTab == MainTab.PHOTOS,
                                    onClick = { onTabClicked(MainTab.PHOTOS) },
                                    icon = if (currentTab == MainTab.PHOTOS) Icons.Filled.Photo else Icons.Outlined.Photo,
                                    label = "Photos"
                                )
                                // Collections Tab
                                FloatingTabItem(
                                    selected = currentTab == MainTab.COLLECTIONS,
                                    onClick = { onTabClicked(MainTab.COLLECTIONS) },
                                    icon = Icons.Outlined.PhotoLibrary,
                                    label = "Collections"
                                )
                                // Create Tab
                                FloatingTabItem(
                                    selected = currentTab == MainTab.CREATE,
                                    onClick = { onTabClicked(MainTab.CREATE) },
                                    icon = Icons.Filled.Add, // Plus/Sparkle substitute
                                    label = "Create"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        // Secondary Circular Button (Gemini/Ask Photos)
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            tonalElevation = 3.dp,
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(56.dp),
                            onClick = { onTabClicked(MainTab.SEARCH) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "Ask Photos",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    bottom = if (currentDestination is AppDestination.Main) padding.calculateBottomPadding() else 0.dp
                )
        ) {
            when (val destination = currentDestination) {
                is AppDestination.Main -> {
                    when (destination.tab) {
                        MainTab.PHOTOS -> {
                            PhotosScreen(
                                repository = repository,
                                onPhotoClick = { photo ->
                                    currentDestination = AppDestination.Viewer(photo.id)
                                },
                                onNavigateToSearch = { onTabClicked(MainTab.SEARCH) },
                                onNavigateToSettings = {
                                    currentDestination = AppDestination.Settings
                                },
                                onTriggerSecretSequence = { /* Removed old trigger */ },
                                onAddPhotos = { /* Removed old trigger */ }
                            )
                        }
                        MainTab.CREATE -> {
                            CreateScreen(
                                onFeatureClick = {
                                    currentDestination = AppDestination.FeatureNotAvailable
                                }
                            )
                        }
                        MainTab.COLLECTIONS -> {
                            LibraryScreen(
                                repository = repository,
                                selectedAlbumId = selectedAlbumIdForDetail,
                                onAlbumSelected = { selectedAlbumIdForDetail = it },
                                onPhotoClick = { photo, contextPhotos ->
                                    currentDestination = AppDestination.Viewer(photo.id, contextPhotos)
                                },
                                onOpenFavorites = {
                                    currentDestination = AppDestination.Favorites
                                }
                            )
                        }
                        MainTab.SEARCH -> {
                            SearchScreen(
                                repository = repository,
                                onPhotoClick = { photo ->
                                    currentDestination = AppDestination.Viewer(photo.id)
                                }
                            )
                        }
                    }
                }

                is AppDestination.Viewer -> {
                    val viewerPhotos = destination.photosContext ?: allPhotos
                    PhotoViewerScreen(
                        photos = viewerPhotos,
                        albums = repository.albums.collectAsState().value,
                        initialPhotoId = destination.photoId,
                        onBack = { currentDestination = AppDestination.Main(currentTab) },
                        onToggleFavorite = { id ->
                            scope.launch { repository.toggleFavorite(id) }
                        },
                        onEditPhoto = { photo ->
                            currentDestination = AppDestination.Editor(photo)
                        },
                        onDeletePhotoFromApp = { id ->
                            scope.launch {
                                val photo = viewerPhotos.find { it.id == id }
                                val wasTrash = photo?.isTrash == true
                                repository.removePhotoFromApp(id)
                                if (!wasTrash) {
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Moved to trash",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        repository.restorePhotoFromTrash(id)
                                    }
                                }
                            }
                        },
                        onRestorePhoto = { id ->
                            scope.launch {
                                repository.restorePhotoFromTrash(id)
                            }
                        },
                        onAddToAlbum = { photoId, albumId ->
                            scope.launch { repository.addPhotosToAlbum(albumId, listOf(photoId)) }
                        }
                    )
                }

                is AppDestination.Editor -> {
                    PhotoEditorScreen(
                        photo = destination.photo,
                        onCancel = { currentDestination = AppDestination.Viewer(destination.photo.id) },
                        onSaveCopy = {
                            Toast.makeText(context, "Edited copy saved to gallery", Toast.LENGTH_SHORT).show()
                            currentDestination = AppDestination.Viewer(destination.photo.id)
                        }
                    )
                }

                is AppDestination.Settings -> {
                    SettingsScreen(
                        onBack = { currentDestination = AppDestination.Main(currentTab) },
                        onNavigateToDiagnostics = {
                            currentDestination = AppDestination.Diagnostics
                        }
                    )
                }

                is AppDestination.Diagnostics -> {
                    DiagnosticsScreen(
                        onBack = { currentDestination = AppDestination.Settings },
                        onSecretTriggered = { /* Removed old trigger */ }
                    )
                }
                is AppDestination.FeatureNotAvailable -> {
                    FeatureNotAvailableScreen(
                        onBack = { currentDestination = AppDestination.Main(currentTab) }
                    )
                }

                is AppDestination.Favorites -> {
                    FavoritesScreen(
                        repository = repository,
                        onBack = { currentDestination = AppDestination.Main(currentTab) },
                        onPhotoClick = { photo ->
                            currentDestination = AppDestination.Viewer(photo.id)
                        }
                    )
                }
            }
        }

        // Secret PIN Auth Dialog
        if (showPinDialog) {
            PinAuthDialog(
                onDismiss = { showPinDialog = false },
                onPinSuccess = {
                    showPinDialog = false
                    // Launch Android Photo Picker
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    )
                },
                verifyPin = { pin -> pin == "1231" }
            )
        }
    }
}

@Composable
private fun FloatingTabItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .height(32.dp)
                .width(56.dp)
                .background(
                    if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                    shape = RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
