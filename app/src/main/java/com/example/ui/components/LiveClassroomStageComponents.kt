package com.example.ui.components

import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.BroadcastOnPersonal
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.LiveSlideStagePayload
import com.example.model.PresentationDeck
import com.example.model.StudySession
import com.example.model.WhiteboardPoint
import com.example.model.WhiteboardStroke
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StarAmber
import com.example.ui.theme.TextSecondaryDark

private fun strokeColorForKey(key: String): Color = when (key.uppercase()) {
    "CRIMSON" -> NeonCrimson
    "GOLD" -> StarAmber
    "WHITE" -> Color.White
    "EMERALD" -> EmeraldAccent
    else -> NeonCyan
}

@Composable
fun HostLiveCameraPreview(
    useFrontCamera: Boolean,
    onFlipCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cameraError by remember { mutableStateOf<String?>(null) }
    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, useFrontCamera, previewView) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var boundProvider: ProcessCameraProvider? = null

        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                boundProvider = provider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = if (useFrontCamera) {
                    if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                } else {
                    if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    }
                }
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, preview)
                cameraError = null
            } catch (e: Exception) {
                cameraError = e.localizedMessage ?: "Camera lens unavailable on this device."
            }
        }, executor)

        onDispose {
            runCatching { boundProvider?.unbindAll() }
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF050A14))
            .border(1.2.dp, EmeraldAccent.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
    ) {
        if (cameraError == null) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideocamOff,
                    contentDescription = null,
                    tint = NeonCrimson,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Camera unavailable: $cameraError",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )
                Text(
                    text = "Use Whiteboard, Live Slides, or Mic Broadcast seamlessly.",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(color = NeonCrimson, shape = CircleShape) {
                Text(
                    text = "CAM ON AIR",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }

        IconButton(
            onClick = onFlipCamera,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .background(CyberObsidian.copy(alpha = 0.7f), CircleShape)
                .testTag("live_room_flip_cam_overlay")
        ) {
            Icon(
                imageVector = Icons.Rounded.FlipCameraAndroid,
                contentDescription = "Flip camera",
                tint = Color.White
            )
        }
    }
}

@Composable
fun LivePresenterStageCard(
    session: StudySession,
    onlineCount: Int,
    canManage: Boolean,
    hasCameraPermission: Boolean,
    useFrontCamera: Boolean,
    onFlipCamera: () -> Unit,
    onRequestEnableCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (canManage && session.cameraLive && hasCameraPermission) {
        HostLiveCameraPreview(
            useFrontCamera = useFrontCamera,
            onFlipCamera = onFlipCamera,
            modifier = modifier
        )
        return
    }

    val pulse = rememberInfiniteTransition(label = "stage_pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF071124), Color(0xFF0E1B36), Color(0xFF061626))
                )
            )
            .border(1.2.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = EmeraldAccent.copy(alpha = 0.18f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "● IN-APP LIVE STAGE • $onlineCount ONLINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldAccent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = if (session.micLive) EmeraldAccent.copy(alpha = 0.2f) else CyberCard,
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = if (session.micLive) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = null,
                            tint = if (session.micLive) EmeraldAccent else TextSecondaryDark,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(14.dp)
                        )
                    }
                    Surface(
                        color = if (session.cameraLive) NeonCyan.copy(alpha = 0.2f) else CyberCard,
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = if (session.cameraLive) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                            contentDescription = null,
                            tint = if (session.cameraLive) NeonCyan else TextSecondaryDark,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(14.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .scale(if (session.micLive || session.cameraLive) ringScale else 1f)
                            .clip(CircleShape)
                            .background(NeonCyan.copy(alpha = 0.15f))
                            .border(1.5.dp, NeonCyan.copy(alpha = 0.65f), CircleShape)
                    )
                    Surface(
                        color = Color(0xFF102447),
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.BroadcastOnPersonal,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "${session.instructorName} • Live Inside AYZENIX",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = if (session.blackboardNotes.isNotBlank()) {
                        session.blackboardNotes
                    } else {
                        "No external meeting app needed — Live Whiteboard, Slides, Voice & Q&A synced in real time."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (canManage && !session.cameraLive) {
                OutlinedButton(
                    onClick = onRequestEnableCamera,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("live_stage_enable_camera_button")
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Turn On Host Camera In-App", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}

@Composable
fun LiveInteractiveWhiteboardStage(
    whiteboardJson: String,
    canDraw: Boolean,
    onSyncWhiteboard: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strokes = remember { mutableStateListOf<WhiteboardStroke>() }
    var activeStrokePoints by remember { mutableStateOf<List<WhiteboardPoint>>(emptyList()) }
    var selectedColorKey by remember { mutableStateOf("CYAN") }

    LaunchedEffect(whiteboardJson) {
        val decoded = WhiteboardStroke.decodeList(whiteboardJson)
        strokes.clear()
        strokes.addAll(decoded)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF040812))
            .border(1.2.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (canDraw) "LIVE WHITEBOARD (DRAW TO SYNC)" else "HOST LIVE WHITEBOARD",
                style = MaterialTheme.typography.labelSmall,
                color = NeonCyan,
                fontWeight = FontWeight.Bold
            )

            if (canDraw) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("CYAN", "CRIMSON", "GOLD", "WHITE").forEach { key ->
                        val color = strokeColorForKey(key)
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selectedColorKey == key) 2.5.dp else 1.dp,
                                    color = if (selectedColorKey == key) EmeraldAccent else CyberBorder,
                                    shape = CircleShape
                                )
                                .clickable { selectedColorKey = key }
                                .testTag("wb_color_$key")
                        )
                    }
                    IconButton(
                        onClick = {
                            if (strokes.isNotEmpty()) {
                                strokes.removeAt(strokes.lastIndex)
                                onSyncWhiteboard(WhiteboardStroke.encodeList(strokes))
                            }
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            strokes.clear()
                            activeStrokePoints = emptyList()
                            onSyncWhiteboard("")
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = "Clear whiteboard", tint = NeonCrimson, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF080F1E))
                .then(
                    if (canDraw) {
                        Modifier.pointerInput(selectedColorKey) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val w = size.width.coerceAtLeast(1).toFloat()
                                    val h = size.height.coerceAtLeast(1).toFloat()
                                    activeStrokePoints = listOf(
                                        WhiteboardPoint((offset.x / w).coerceIn(0f, 1f), (offset.y / h).coerceIn(0f, 1f))
                                    )
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val w = size.width.coerceAtLeast(1).toFloat()
                                    val h = size.height.coerceAtLeast(1).toFloat()
                                    val pt = WhiteboardPoint(
                                        (change.position.x / w).coerceIn(0f, 1f),
                                        (change.position.y / h).coerceIn(0f, 1f)
                                    )
                                    activeStrokePoints = activeStrokePoints + pt
                                },
                                onDragEnd = {
                                    if (activeStrokePoints.size >= 2) {
                                        strokes.add(
                                            WhiteboardStroke(
                                                colorKey = selectedColorKey,
                                                points = activeStrokePoints
                                            )
                                        )
                                        onSyncWhiteboard(WhiteboardStroke.encodeList(strokes))
                                    }
                                    activeStrokePoints = emptyList()
                                },
                                onDragCancel = {
                                    activeStrokePoints = emptyList()
                                }
                            )
                        }
                    } else Modifier
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 2f || size.height <= 2f) return@Canvas
                val allStrokes = if (activeStrokePoints.size >= 2) {
                    strokes + WhiteboardStroke(colorKey = selectedColorKey, points = activeStrokePoints)
                } else {
                    strokes.toList()
                }
                allStrokes.forEach { stroke ->
                    if (stroke.points.size >= 2) {
                        val path = Path().apply {
                            val first = stroke.points.first()
                            moveTo(first.x * size.width, first.y * size.height)
                            stroke.points.drop(1).forEach { pt ->
                                lineTo(pt.x * size.width, pt.y * size.height)
                            }
                        }
                        drawPath(
                            path = path,
                            color = strokeColorForKey(stroke.colorKey),
                            style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
                // Faint reference dot grid
                val stepX = size.width / 8f
                val stepY = size.height / 6f
                for (gx in 1..7) {
                    for (gy in 1..5) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            radius = 2.2f,
                            center = Offset(gx * stepX, gy * stepY)
                        )
                    }
                }
            }
            if (strokes.isEmpty() && activeStrokePoints.isEmpty()) {
                Text(
                    text = if (canDraw) "Finger se yahan draw karein — students ko live dikhega" else "Waiting for instructor to draw on live board...",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
fun LiveSlidesProjectorStage(
    liveSlidePayloadJson: String,
    canManage: Boolean,
    myDecks: List<PresentationDeck>,
    onPushDeckSlide: (PresentationDeck, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val payload = remember(liveSlidePayloadJson) {
        LiveSlideStagePayload.decode(liveSlidePayloadJson)
    }
    var selectedDeckId by remember(payload?.deckTitle) {
        mutableStateOf(
            myDecks.firstOrNull { it.topic == payload?.deckTitle }?.id
                ?: myDecks.firstOrNull()?.id
                ?: ""
        )
    }
    val selectedDeck = remember(myDecks, selectedDeckId) {
        myDecks.firstOrNull { it.id == selectedDeckId } ?: myDecks.firstOrNull()
    }

    Surface(
        color = Color(0xFF071124),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.2.dp, NeonCyan.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (canManage && myDecks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    myDecks.take(6).forEach { deck ->
                        FilterChip(
                            selected = selectedDeck?.id == deck.id,
                            onClick = {
                                selectedDeckId = deck.id
                                onPushDeckSlide(deck, 0)
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Slideshow, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                            label = {
                                Text(deck.topic.take(22), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan,
                                selectedLabelColor = CyberObsidian,
                                selectedLeadingIconColor = CyberObsidian
                            )
                        )
                    }
                }
            }

            if (payload != null) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = payload.deckTitle.ifBlank { "LIVE PRESENTATION" },
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldAccent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Slide ${payload.slideIndex + 1}/${payload.slideCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = payload.slideTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    if (payload.slideSubtitle.isNotBlank()) {
                        Text(
                            text = payload.slideSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonCyan
                        )
                    }
                    if (payload.highlightMetric.isNotBlank()) {
                        Surface(
                            color = NeonCyan.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "${payload.highlightMetric}  ${payload.highlightLabel}".trim(),
                                style = MaterialTheme.typography.labelMedium,
                                color = StarAmber,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    payload.bullets.forEach { b ->
                        Text(
                            text = "• $b",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                }

                if (canManage && selectedDeck != null && selectedDeck.slides.isNotEmpty()) {
                    val curIdx = payload.slideIndex.coerceIn(0, selectedDeck.slides.lastIndex)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onPushDeckSlide(selectedDeck, (curIdx - 1).coerceAtLeast(0)) },
                            enabled = curIdx > 0,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = null)
                            Text("Prev")
                        }
                        Button(
                            onClick = {
                                onPushDeckSlide(
                                    selectedDeck,
                                    (curIdx + 1).coerceAtMost(selectedDeck.slides.lastIndex)
                                )
                            },
                            enabled = curIdx < selectedDeck.slides.lastIndex,
                            colors = AyzenixDefaults.primaryCtaColors(),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Next Slide", fontWeight = FontWeight.Bold)
                            Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = null)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Slideshow, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(34.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (canManage) {
                            if (myDecks.isEmpty()) "Create a PPT deck first to broadcast slides live!"
                            else "Tap any deck chip above to project slides live to students."
                        } else {
                            "Instructor has not projected slides yet."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )
                    if (canManage && selectedDeck != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { onPushDeckSlide(selectedDeck, 0) },
                            colors = AyzenixDefaults.primaryCtaColors(),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Project '${selectedDeck.topic.take(18)}'", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiveCodeLabStage(
    codeSnippet: String,
    onCopyCode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF050810),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.2.dp, EmeraldAccent.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LIVE CODE / CYBER LAB TERMINAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldAccent,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = onCopyCode,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy", color = NeonCyan, style = MaterialTheme.typography.labelSmall)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = codeSnippet.ifBlank { "// Host has not posted code on the live lab terminal yet." },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = Color(0xFFA7F3D0)
                )
            }
        }
    }
}
