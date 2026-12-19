package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ImageCompressor
import com.example.model.AvatarPresets
import com.example.model.ChatThread
import com.example.model.DoodleStroke
import com.example.model.DrawPoint
import com.example.model.PendingMedia
import com.example.model.PlacedSticker
import com.example.model.SnapFilter
import com.example.model.SnapPayload
import com.example.model.shortId
import com.example.ui.components.SnapMediaCanvas
import com.example.ui.components.parseHexColor
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.SubtleBorder
import kotlinx.coroutines.launch

@Composable
fun CameraScreen(
    onCaptured: (PendingMedia) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var useFrontCamera by remember { mutableStateOf(false) }
    var selectedSceneKey by remember { mutableStateOf(AvatarPresets.cameraScenes.first().key) }
    var isProcessing by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessing = true
            scope.launch {
                val compressed = ImageCompressor.compressUriToDataUri(context, uri)
                isProcessing = false
                if (compressed != null) onCaptured(PendingMedia(sourceUri = compressed))
            }
        }
    }

    val imageCapture = remember { ImageCapture.Builder().build() }

    Box(modifier = Modifier.fillMaxSize().background(MatteBlack)) {
        if (hasCameraPermission) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
                },
                update = { previewView ->
                    val providerFuture = ProcessCameraProvider.getInstance(context)
                    providerFuture.addListener({
                        try {
                            val provider = providerFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
                            else CameraSelector.DEFAULT_BACK_CAMERA
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                        } catch (_: Exception) {
                            // Gracefully fall back to scene preview on emulator without camera hardware
                        }
                    }, ContextCompat.getMainExecutor(context))
                },
                modifier = Modifier.fillMaxSize()
            )
            DisposableEffect(Unit) {
                onDispose {
                    try { ProcessCameraProvider.getInstance(context).get().unbindAll() } catch (_: Exception) {}
                }
            }
        } else {
            SnapMediaCanvas(
                sourceResKey = selectedSceneKey,
                sourceUri = null,
                filter = SnapFilter.NONE,
                caption = "",
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = if (hasCameraPermission) "Live Camera" else "Scene Studio",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasCameraPermission) {
                    IconButton(
                        onClick = { useFrontCamera = !useFrontCamera },
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.55f), CircleShape)
                    ) {
                        Icon(Icons.Filled.Cameraswitch, "Flip camera", tint = InkPrimary)
                    }
                } else {
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Black.copy(alpha = 0.65f), contentColor = CyberBlue),
                        modifier = Modifier.testTag("enable_camera_button")
                    ) {
                        Icon(Icons.Filled.CameraAlt, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Camera", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Bottom controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!hasCameraPermission) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(AvatarPresets.cameraScenes) { preset ->
                        val selected = preset.key == selectedSceneKey
                        Surface(
                            color = if (selected) CyberBlue else Color.Black.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .border(1.dp, if (selected) CyberBlue else SubtleBorder, RoundedCornerShape(999.dp))
                                .clickable { selectedSceneKey = preset.key }
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MatteBlack else InkPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        .testTag("photo_picker_button")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, "Pick photo", tint = InkPrimary)
                }

                // Shutter button
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .border(4.dp, InkPrimary, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(CyberBlue.copy(alpha = 0.25f))
                        .clickable(enabled = !isProcessing) {
                            if (hasCameraPermission) {
                                isProcessing = true
                                imageCapture.takePicture(
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val buffer = image.planes[0].buffer
                                            val bytes = ByteArray(buffer.remaining())
                                            buffer.get(bytes)
                                            image.close()
                                            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                            scope.launch {
                                                val uri = bmp?.let { ImageCompressor.compressBitmapToDataUri(it) }
                                                bmp?.recycle()
                                                isProcessing = false
                                                if (uri != null) onCaptured(PendingMedia(sourceUri = uri))
                                                else onCaptured(PendingMedia(sourceResKey = selectedSceneKey))
                                            }
                                        }
                                        override fun onError(exception: ImageCaptureException) {
                                            isProcessing = false
                                            onCaptured(PendingMedia(sourceResKey = selectedSceneKey))
                                        }
                                    }
                                )
                            } else {
                                onCaptured(PendingMedia(sourceResKey = selectedSceneKey))
                            }
                        }
                        .testTag("camera_shutter_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isProcessing) CircularProgressIndicator(Modifier.size(28.dp), InkPrimary, strokeWidth = 3.dp)
                }

                Spacer(Modifier.size(52.dp))
            }
        }
    }
}

@Composable
fun SnapEditorScreen(
    media: PendingMedia,
    threads: List<ChatThread>,
    isSending: Boolean,
    onDiscard: () -> Unit,
    onSend: (payload: SnapPayload, targetThreadIds: List<String>, postToStory: Boolean) -> Unit
) {
    BackHandler(onBack = onDiscard)

    var filter by remember { mutableStateOf(SnapFilter.NONE) }
    var caption by remember { mutableStateOf("") }
    var showCaptionInput by remember { mutableStateOf(false) }
    var drawMode by remember { mutableStateOf(false) }
    var activeColor by remember { mutableStateOf(AvatarPresets.doodleColors.first()) }
    var timerSeconds by remember { mutableStateOf(5L) }
    var showSendSheet by remember { mutableStateOf(false) }

    val doodles = remember { mutableStateListOf<DoodleStroke>() }
    val stickers = remember { mutableStateListOf<PlacedSticker>() }
    var currentStroke by remember { mutableStateOf<List<DrawPoint>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    val selectedThreadIds = remember { mutableStateListOf<String>() }
    var postToStory by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
            .navigationBarsPadding()
    ) {
        SnapMediaCanvas(
            sourceResKey = media.sourceResKey,
            sourceUri = media.sourceUri,
            filter = filter,
            caption = caption,
            doodles = doodles,
            stickers = stickers,
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                .pointerInput(drawMode, activeColor) {
                    if (drawMode) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val nx = (offset.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (offset.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                currentStroke = listOf(DrawPoint(nx, ny))
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val nx = (change.position.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (change.position.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                currentStroke = currentStroke + DrawPoint(nx, ny)
                            },
                            onDragEnd = {
                                if (currentStroke.size >= 2) {
                                    doodles.add(DoodleStroke(currentStroke.toList(), activeColor, 5f))
                                }
                                currentStroke = emptyList()
                            }
                        )
                    }
                }
        )

        if (currentStroke.size >= 2) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = Path().apply {
                    moveTo(currentStroke.first().x * size.width, currentStroke.first().y * size.height)
                    currentStroke.drop(1).forEach { lineTo(it.x * size.width, it.y * size.height) }
                }
                drawPath(p, parseHexColor(activeColor), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }

        // Top toolbar
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onDiscard,
                modifier = Modifier.background(Color.Black.copy(alpha = 0.55f), CircleShape)
            ) {
                Icon(Icons.Filled.Close, "Discard", tint = InkPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (doodles.isNotEmpty()) {
                    IconButton(
                        onClick = { doodles.removeAt(doodles.lastIndex) },
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.55f), CircleShape)
                    ) { Icon(Icons.Filled.Undo, "Undo", tint = InkPrimary) }
                }
                IconButton(
                    onClick = { showCaptionInput = !showCaptionInput },
                    modifier = Modifier.background(if (showCaptionInput) CyberBlue else Color.Black.copy(alpha = 0.55f), CircleShape)
                ) { Icon(Icons.Filled.TextFields, "Caption", tint = if (showCaptionInput) MatteBlack else InkPrimary) }
                IconButton(
                    onClick = { drawMode = !drawMode },
                    modifier = Modifier.background(if (drawMode) CyberBlue else Color.Black.copy(alpha = 0.55f), CircleShape)
                ) { Icon(Icons.Filled.Brush, "Draw", tint = if (drawMode) MatteBlack else InkPrimary) }
                IconButton(
                    onClick = {
                        val nextIdx = (SnapFilter.entries.indexOf(filter) + 1) % SnapFilter.entries.size
                        filter = SnapFilter.entries[nextIdx]
                    },
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.55f), CircleShape)
                ) { Icon(Icons.Filled.FilterVintage, "Filter", tint = InkPrimary) }
            }
        }

        // Optional caption editor
        if (showCaptionInput) {
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(200) },
                placeholder = { Text("Add a caption...", color = InkSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.Black.copy(alpha = 0.72f),
                    unfocusedContainerColor = Color.Black.copy(alpha = 0.72f),
                    focusedBorderColor = CyberBlue,
                    unfocusedBorderColor = SubtleBorder,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary
                ),
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )
        }

        // Bottom tools + send button
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (drawMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AvatarPresets.doodleColors.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(parseHexColor(hex), CircleShape)
                                .border(2.5.dp, if (activeColor == hex) InkPrimary else Color.Transparent, CircleShape)
                                .clickable { activeColor = hex }
                        )
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AvatarPresets.quickStickerEmojis) { emoji ->
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = CircleShape,
                            modifier = Modifier.clickable {
                                if (stickers.size < 20) {
                                    stickers.add(
                                        PlacedSticker(
                                            id = shortId("st", 6),
                                            emoji = emoji,
                                            xFraction = 0.25f + (stickers.size * 0.12f) % 0.55f,
                                            yFraction = 0.28f + (stickers.size * 0.09f) % 0.4f
                                        )
                                    )
                                }
                            }
                        ) {
                            Text(emoji, fontSize = 20.sp, modifier = Modifier.padding(8.dp))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.clickable {
                        val idx = (AvatarPresets.timerOptions.indexOf(timerSeconds) + 1) % AvatarPresets.timerOptions.size
                        timerSeconds = AvatarPresets.timerOptions[idx]
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Timer, null, tint = CyberBlue, modifier = Modifier.size(16.dp))
                        Text(if (timerSeconds == 0L) "∞" else "${timerSeconds}s", color = InkPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                }

                Text(filter.label, style = MaterialTheme.typography.labelMedium, color = InkSecondary)

                Button(
                    onClick = { showSendSheet = true },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberBlue, contentColor = MatteBlack),
                    modifier = Modifier.testTag("snap_send_to_button")
                ) {
                    Text("Send To", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.Send, null, Modifier.size(16.dp))
                }
            }
        }

        // Send destination sheet
        if (showSendSheet) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable { showSendSheet = false },
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    color = DeepObsidian,
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                        .border(1.dp, SubtleBorder, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Send Snap", style = MaterialTheme.typography.titleLarge, color = InkPrimary)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ElevatedCard, RoundedCornerShape(14.dp))
                                .clickable { postToStory = !postToStory }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = postToStory,
                                onCheckedChange = { postToStory = it },
                                colors = CheckboxDefaults.colors(checkedColor = CyberBlue, checkmarkColor = MatteBlack)
                            )
                            Column {
                                Text("My Story", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                Text("Visible for 24 hours to friends", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                            }
                        }

                        if (threads.isNotEmpty()) {
                            LazyColumn(modifier = Modifier.height(180.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(threads, key = { it.id }) { thread ->
                                    val selected = selectedThreadIds.contains(thread.id)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(CharcoalSurface, RoundedCornerShape(12.dp))
                                            .clickable {
                                                if (selected) selectedThreadIds.remove(thread.id)
                                                else selectedThreadIds.add(thread.id)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(thread.title, color = InkPrimary, style = MaterialTheme.typography.bodyMedium)
                                        if (selected) Icon(Icons.Filled.Check, null, tint = CyberBlue)
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val payload = SnapPayload(
                                    id = shortId("p", 10),
                                    sourceResKey = media.sourceResKey,
                                    sourceUri = media.sourceUri,
                                    filter = filter,
                                    caption = caption.trim(),
                                    doodles = doodles.toList(),
                                    stickers = stickers.toList(),
                                    timerSeconds = timerSeconds
                                )
                                onSend(payload, selectedThreadIds.toList(), postToStory)
                            },
                            enabled = !isSending && (postToStory || selectedThreadIds.isNotEmpty()),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberBlue, contentColor = MatteBlack),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("snap_confirm_send_button")
                        ) {
                            if (isSending) CircularProgressIndicator(Modifier.size(20.dp), MatteBlack, strokeWidth = 2.dp)
                            else Text("Send Snap", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
