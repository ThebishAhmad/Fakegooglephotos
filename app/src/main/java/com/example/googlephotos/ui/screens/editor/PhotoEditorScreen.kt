package com.example.googlephotos.ui.screens.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.Filter
import androidx.compose.material.icons.outlined.Rotate90DegreesCcw
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.googlephotos.data.model.PhotoItem

enum class EditorTab(val label: String, val icon: ImageVector) {
    SUGGESTIONS("Enhance", Icons.Outlined.AutoAwesome),
    TOOLS("Tools", Icons.Outlined.Build),
    CROP("Crop", Icons.Outlined.Crop),
    ADJUST("Adjust", Icons.Outlined.Tune),
    FILTERS("Filters", Icons.Outlined.Filter),
    MARKUP("Markup", Icons.Outlined.Brush)
}

enum class AdjustParam(val label: String, val minVal: Float, val maxVal: Float, val defaultVal: Float) {
    BRIGHTNESS("Brightness", -100f, 100f, 0f),
    CONTRAST("Contrast", 0.5f, 2.0f, 1.0f),
    SATURATION("Saturation", 0f, 2.0f, 1.0f),
    WARMTH("Warmth", -50f, 50f, 0f),
    HIGHLIGHTS("Highlights", -50f, 50f, 0f),
    SHADOWS("Shadows", -50f, 50f, 0f),
    VIGNETTE("Vignette", 0f, 100f, 0f)
}

@Composable
fun PhotoEditorScreen(
    photo: PhotoItem,
    onCancel: () -> Unit,
    onSaveCopy: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(EditorTab.ADJUST) }
    var selectedAdjustParam by remember { mutableStateOf(AdjustParam.BRIGHTNESS) }

    // Adjust state values
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var warmth by remember { mutableFloatStateOf(0f) }
    var rotationAngle by remember { mutableFloatStateOf(0f) }
    var selectedFilter by remember { mutableStateOf("Original") }

    val filterList = listOf("Original", "Vivid", "West", "Palma", "Metro", "Eiffel", "Blush", "Modena", "Reel", "Ollie")

    // Live ColorMatrix for realistic real-time Compose shader filtering
    val colorMatrix = remember(brightness, contrast, saturation, warmth, selectedFilter) {
        val cm = ColorMatrix()

        // 1. Contrast
        val scale = contrast
        val translate = (-0.5f * scale + 0.5f) * 255f + brightness
        cm.setToScale(scale, scale, scale, 1f)

        // Apply brightness translate
        val array = cm.values
        array[4] += brightness
        array[9] += brightness
        array[14] += brightness

        // 2. Warmth / Tint
        array[0] += warmth * 0.003f // Red boost
        array[12] -= warmth * 0.003f // Blue reduce

        // 3. Filter presets
        when (selectedFilter) {
            "Vivid" -> {
                array[0] *= 1.15f
                array[6] *= 1.1f
                array[12] *= 1.05f
            }
            "West" -> {
                array[0] *= 1.2f
                array[6] *= 1.05f
                array[12] *= 0.85f
            }
            "Palma" -> {
                array[0] *= 0.95f
                array[6] *= 1.1f
                array[12] *= 1.2f
            }
            "Metro" -> {
                // High contrast cool
                array[0] *= 1.1f
                array[6] *= 1.05f
                array[12] *= 1.25f
            }
            "Eiffel" -> {
                // Black and white
                val grayMatrix = ColorMatrix().apply { setToSaturation(0f) }
                return@remember grayMatrix
            }
            "Blush" -> {
                array[0] *= 1.2f
                array[6] *= 0.95f
                array[12] *= 1.05f
            }
            "Modena" -> {
                array[0] *= 1.05f
                array[6] *= 1.05f
                array[12] *= 0.9f
            }
        }

        // 4. Saturation
        val satMatrix = ColorMatrix().apply { setToSaturation(saturation) }
        cm.timesAssign(satMatrix)
        cm
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF131314))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCancel) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancel",
                        tint = Color.White
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "Edit",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )

                Spacer(modifier = Modifier.weight(1f))

                TextButton(
                    onClick = {
                        brightness = 0f
                        contrast = 1f
                        saturation = 1f
                        warmth = 0f
                        rotationAngle = 0f
                        selectedFilter = "Original"
                    }
                ) {
                    Text("Reset", color = Color.White.copy(alpha = 0.8f))
                }

                Button(
                    onClick = onSaveCopy,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4)),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text("Save copy", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }

            // Image Preview Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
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
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.colorMatrix(colorMatrix),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(rotationZ = rotationAngle)
                )
            }

            // Editor Controls Area
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF1E1F20),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 12.dp)
                        .navigationBarsPadding()
                ) {
                    // Sub-controls based on selected tab
                    when (selectedTab) {
                        EditorTab.ADJUST -> {
                            AdjustControls(
                                selectedParam = selectedAdjustParam,
                                onSelectParam = { selectedAdjustParam = it },
                                currentValue = when (selectedAdjustParam) {
                                    AdjustParam.BRIGHTNESS -> brightness
                                    AdjustParam.CONTRAST -> contrast
                                    AdjustParam.SATURATION -> saturation
                                    AdjustParam.WARMTH -> warmth
                                    else -> 0f
                                },
                                onValueChange = { newVal ->
                                    when (selectedAdjustParam) {
                                        AdjustParam.BRIGHTNESS -> brightness = newVal
                                        AdjustParam.CONTRAST -> contrast = newVal
                                        AdjustParam.SATURATION -> saturation = newVal
                                        AdjustParam.WARMTH -> warmth = newVal
                                        else -> {}
                                    }
                                }
                            )
                        }
                        EditorTab.FILTERS -> {
                            FilterPresetsRow(
                                filters = filterList,
                                selectedFilter = selectedFilter,
                                onSelectFilter = { selectedFilter = it }
                            )
                        }
                        EditorTab.CROP -> {
                            CropRotateControls(
                                onRotate = { rotationAngle = (rotationAngle + 90f) % 360f }
                            )
                        }
                        EditorTab.SUGGESTIONS -> {
                            SuggestionsRow(
                                onApplySuggestion = { name ->
                                    when (name) {
                                        "Enhance" -> {
                                            brightness = 15f
                                            contrast = 1.15f
                                            saturation = 1.2f
                                        }
                                        "Warm" -> warmth = 25f
                                        "Cool" -> warmth = -25f
                                        "B&W" -> selectedFilter = "Eiffel"
                                        else -> {
                                            brightness = 0f
                                            contrast = 1f
                                            saturation = 1f
                                            warmth = 0f
                                            selectedFilter = "Original"
                                        }
                                    }
                                }
                            )
                        }
                        EditorTab.TOOLS -> {
                            ToolsDummyRow()
                        }
                        EditorTab.MARKUP -> {
                            MarkupDummyRow()
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Bottom Editor Mode Tabs
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        items(EditorTab.entries.toTypedArray()) { tab ->
                            EditorTabItem(
                                tab = tab,
                                isSelected = tab == selectedTab,
                                onClick = { selectedTab = tab }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdjustControls(
    selectedParam: AdjustParam,
    onSelectParam: (AdjustParam) -> Unit,
    currentValue: Float,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // Slider
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${currentValue.toInt()}",
                color = Color.White,
                fontSize = 13.sp,
                modifier = Modifier.width(36.dp)
            )
            Slider(
                value = currentValue,
                onValueChange = onValueChange,
                valueRange = selectedParam.minVal..selectedParam.maxVal,
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF4285F4),
                    activeTrackColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                )
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Parameter Pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AdjustParam.entries.toTypedArray()) { param ->
                val isSelected = param == selectedParam
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onSelectParam(param) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) Color(0xFF4285F4) else Color(0xFF2B2C2E)
                ) {
                    Text(
                        text = param.label,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterPresetsRow(
    filters: List<String>,
    selectedFilter: String,
    onSelectFilter: (String) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(filters) { filterName ->
            val isSelected = filterName == selectedFilter
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectFilter(filterName) }
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when (filterName) {
                                "Vivid" -> Color(0xFFE8710A)
                                "West" -> Color(0xFFF9AB00)
                                "Palma" -> Color(0xFF1A73E8)
                                "Metro" -> Color(0xFF129EAF)
                                "Eiffel" -> Color(0xFF5F6368)
                                "Blush" -> Color(0xFFEA4335)
                                else -> Color(0xFF3C4043)
                            }
                        )
                        .border(
                            width = if (isSelected) 3.dp else 0.dp,
                            color = if (isSelected) Color(0xFF4285F4) else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filterName.take(1),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = filterName,
                    color = if (isSelected) Color(0xFF4285F4) else Color.White,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun CropRotateControls(
    onRotate: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onRotate) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Outlined.Rotate90DegreesCcw,
                    contentDescription = "Rotate",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
                Text("Rotate", color = Color.White, fontSize = 11.sp)
            }
        }

        val ratios = listOf("Free", "Original", "Square", "16:9")
        for (r in ratios) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF2B2C2E),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { /* aspect ratio toggle */ }
            ) {
                Text(
                    text = r,
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun SuggestionsRow(
    onApplySuggestion: (String) -> Unit
) {
    val suggestions = listOf("Original", "Enhance", "Warm", "Cool", "B&W")
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(suggestions) { s ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF2B2C2E),
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onApplySuggestion(s) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFF4285F4),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = s, color = Color.White, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun MarkupDummyRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        val tools = listOf("Pen", "Highlighter", "Text", "Eraser")
        for (t in tools) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF2B2C2E),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { /* markup tool */ }
            ) {
                Text(
                    text = t,
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun ToolsDummyRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        val tools = listOf("Magic Eraser", "Unblur", "Portrait Light")
        for (t in tools) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF2B2C2E),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { /* magic tool */ }
            ) {
                Text(
                    text = t,
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun EditorTabItem(
    tab: EditorTab,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = if (isSelected) Color(0xFF4285F4) else Color.White.copy(alpha = 0.6f),
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = tab.label,
            color = if (isSelected) Color(0xFF4285F4) else Color.White.copy(alpha = 0.6f),
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
