package com.example.googlephotos.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.googlephotos.data.model.PhotoItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed class GridRowItem {
    data class Header(val title: String, val subtitle: String?, val photoIds: List<String>) : GridRowItem()
    data class Photo(val photo: PhotoItem) : GridRowItem()
}

@Composable
fun DateGroupedGrid(
    photos: List<PhotoItem>,
    selectedPhotoIds: Set<String>,
    isSelectionMode: Boolean,
    onPhotoClick: (PhotoItem) -> Unit,
    onPhotoLongClick: (PhotoItem) -> Unit,
    onHeaderSelectToggle: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val items = remember(photos) {
        buildGridRowItems(photos)
    }

    var columns by remember { mutableIntStateOf(3) }
    var scale by remember { mutableFloatStateOf(1f) }
    val gridState = rememberLazyGridState()
    
    val firstVisibleItemIndex by remember { derivedStateOf { gridState.firstVisibleItemIndex } }
    val isScrolling by remember { derivedStateOf { gridState.isScrollInProgress } }

    val currentFloatingDate = remember(firstVisibleItemIndex, items) {
        if (items.isNotEmpty() && firstVisibleItemIndex < items.size) {
            when (val item = items[firstVisibleItemIndex]) {
                is GridRowItem.Header -> item.title
                is GridRowItem.Photo -> {
                    // Find preceding header
                    items.subList(0, firstVisibleItemIndex).findLast { it is GridRowItem.Header }
                        ?.let { (it as GridRowItem.Header).title } ?: "Photos"
                }
            }
        } else ""
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, _, zoom, _ ->
                    scale *= zoom
                    if (scale > 1.2f && columns > 2) {
                        columns--
                        scale = 1f
                    } else if (scale < 0.8f && columns < 5) {
                        columns++
                        scale = 1f
                    }
                }
            }
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
        items(
            items = items,
            key = { item ->
                when (item) {
                    is GridRowItem.Header -> "header_${item.title}"
                    is GridRowItem.Photo -> item.photo.id
                }
            },
            span = { item ->
                when (item) {
                    is GridRowItem.Header -> GridItemSpan(columns)
                    is GridRowItem.Photo -> GridItemSpan(1)
                }
            }
        ) { item ->
            when (item) {
                is GridRowItem.Header -> {
                    DateHeaderItem(
                        header = item,
                        isSelectionMode = isSelectionMode,
                        isAllSelected = item.photoIds.all { it in selectedPhotoIds },
                        onToggleSelect = { onHeaderSelectToggle(item.photoIds) }
                    )
                }
                is GridRowItem.Photo -> {
                    val isSelected = item.photo.id in selectedPhotoIds
                    PhotoGridCell(
                        photo = item.photo,
                        isSelected = isSelected,
                        isSelectionMode = isSelectionMode,
                        onClick = { onPhotoClick(item.photo) },
                        onLongClick = { onPhotoLongClick(item.photo) }
                    )
                }
            }
        }
    }

    // Floating Date Indicator
    AnimatedVisibility(
        visible = isScrolling && currentFloatingDate.isNotEmpty(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = currentFloatingDate,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}
}

@Composable
private fun DateHeaderItem(
    header: GridRowItem.Header,
    isSelectionMode: Boolean,
    isAllSelected: Boolean,
    onToggleSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 12.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = header.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    letterSpacing = (-0.2).sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (header.subtitle != null) {
                Text(
                    text = header.subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Google Photos select-all checkmark button on the right
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .combinedClickable(onClick = onToggleSelect),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (isAllSelected) Color(0xFF1A73E8) else Color.Transparent)
                    .border(
                        width = 1.5.dp,
                        color = if (isAllSelected) Color(0xFF1A73E8) else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isAllSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoGridCell(
    photo: PhotoItem,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(if (isSelected) 8.dp else 0.dp))
            .border(
                width = if (isSelected) 3.dp else 0.dp,
                color = if (isSelected) Color(0xFF4285F4) else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        val imageModel = remember(photo.uri) {
            if (photo.uri.scheme == "file" && photo.uri.path != null) {
                java.io.File(photo.uri.path!!)
            } else {
                photo.uri
            }
        }

        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(imageModel)
                .crossfade(true)
                .build(),
            contentDescription = photo.filename,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        )

        // Selection Checkmark Overlay
        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color(0xFF4285F4) else Color.Black.copy(alpha = 0.4f))
                    .border(
                        width = 2.dp,
                        color = if (isSelected) Color(0xFF4285F4) else Color.White,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                AnimatedVisibility(
                    visible = isSelected,
                    enter = scaleIn() + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Favorite Badge
        if (photo.isFavorite) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "Favorite",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        // Stack Badge (Mock for specific items, e.g., simulating burst/stack)
        if (photo.id.hashCode() % 10 == 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoLibrary,
                    contentDescription = "Photo Stack",
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        // Video Badge
        if (photo.isVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Video",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun buildGridRowItems(photos: List<PhotoItem>): List<GridRowItem> {
    if (photos.isEmpty()) return emptyList()

    val result = mutableListOf<GridRowItem>()
    val calNow = Calendar.getInstance()
    val calPhoto = Calendar.getInstance()

    val dayFormat = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
    val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    // Group photos by calendar date
    val grouped = photos.groupBy { photo ->
        calPhoto.timeInMillis = photo.dateTaken
        
        // Reset time fields to safely compare dates independent of exact time-of-day
        val getStartOfDay = { cal: Calendar ->
            val clone = cal.clone() as Calendar
            clone.set(Calendar.HOUR_OF_DAY, 0)
            clone.set(Calendar.MINUTE, 0)
            clone.set(Calendar.SECOND, 0)
            clone.set(Calendar.MILLISECOND, 0)
            clone
        }
        
        val today = getStartOfDay(calNow)
        val photoDay = getStartOfDay(calPhoto)
        
        val yesterday = today.clone() as Calendar
        yesterday.add(Calendar.DAY_OF_YEAR, -1)
        
        val isToday = photoDay.timeInMillis == today.timeInMillis
        val isYesterday = photoDay.timeInMillis == yesterday.timeInMillis
        val isSameYear = calNow.get(Calendar.YEAR) == calPhoto.get(Calendar.YEAR)

        when {
            isToday -> "Today"
            isYesterday -> "Yesterday"
            isSameYear -> dayFormat.format(Date(photo.dateTaken))
            else -> monthFormat.format(Date(photo.dateTaken))
        }
    }

    for ((headerTitle, groupPhotos) in grouped) {
        val subtitle = if (groupPhotos.size > 1) "${groupPhotos.size} photos" else null
        result.add(
            GridRowItem.Header(
                title = headerTitle,
                subtitle = subtitle,
                photoIds = groupPhotos.map { it.id }
            )
        )
        for (photo in groupPhotos) {
            result.add(GridRowItem.Photo(photo))
        }
    }

    return result
}
