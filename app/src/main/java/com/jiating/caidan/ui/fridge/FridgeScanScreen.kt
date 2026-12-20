package com.jiating.caidan.ui.fridge

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jiating.caidan.R
import com.jiating.caidan.data.vision.FridgeVisionClient
import com.jiating.caidan.data.vision.FridgeVisionConfig
import com.jiating.caidan.data.vision.FridgeVisionException
import com.jiating.caidan.data.vision.JpegCompressor
import com.jiating.caidan.domain.FridgeItem
import com.jiating.caidan.domain.SaveFridgeResult
import com.jiating.caidan.ui.common.PageFrame
import com.jiating.caidan.ui.layout.rememberMenuLayout
import com.jiating.caidan.ui.mealViewModel
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

data class ScanCandidate(
    val name: String,
    val unit: String,
    val defaultAmount: Double?,
    val confidence: Float,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FridgeScanScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val viewModel = mealViewModel { FridgeViewModel(it.repository) }
    val layout = rememberMenuLayout()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val visionClient = remember { FridgeVisionClient() }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    var candidates by remember { mutableStateOf<List<ScanCandidate>>(emptyList()) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var recognizing by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    val captureExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { captureExecutor.shutdown() }
    }

    fun takePhoto() {
        val capture = imageCapture
        if (capture == null || recognizing || saving) return
        if (!FridgeVisionConfig.isConfigured) {
            scope.launch {
                snackbar.showSnackbar(context.getString(R.string.fridge_scan_need_api_key))
            }
            return
        }
        recognizing = true
        statusText = context.getString(R.string.fridge_scan_searching)
        capture.takePicture(
            captureExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    scope.launch {
                        try {
                            val jpeg = withContext(Dispatchers.Default) {
                                image.use { proxy ->
                                    val bitmap = proxy.toBitmap()
                                    try {
                                        JpegCompressor.fromBitmap(bitmap)
                                    } finally {
                                        if (!bitmap.isRecycled) bitmap.recycle()
                                    }
                                }
                            }
                            val foods = visionClient.recognize(jpeg)
                            candidates = foods.map {
                                ScanCandidate(
                                    name = it.name,
                                    unit = it.unit,
                                    defaultAmount = it.defaultAmount,
                                    confidence = it.confidence,
                                )
                            }
                            selected = emptySet()
                            statusText = context.getString(R.string.fridge_scan_found, candidates.size)
                        } catch (error: Exception) {
                            Log.w("FridgeScan", "recognize failed", error)
                            val message = when (error) {
                                is FridgeVisionException.NotConfigured ->
                                    context.getString(R.string.fridge_scan_need_api_key)
                                is FridgeVisionException.Empty ->
                                    context.getString(R.string.fridge_scan_empty_result)
                                is FridgeVisionException.Network ->
                                    context.getString(R.string.fridge_scan_network_error)
                                is FridgeVisionException.Api ->
                                    error.message ?: context.getString(R.string.fridge_scan_api_error)
                                else -> context.getString(R.string.fridge_scan_api_error)
                            }
                            snackbar.showSnackbar(message)
                            statusText = context.getString(R.string.fridge_scan_idle)
                        } finally {
                            recognizing = false
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e("FridgeScan", "capture failed", exception)
                    scope.launch {
                        recognizing = false
                        statusText = context.getString(R.string.fridge_scan_idle)
                        snackbar.showSnackbar(context.getString(R.string.fridge_scan_camera_error))
                    }
                }
            },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.fridge_scan_title),
                        modifier = Modifier.semantics { heading() },
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                CameraSelector.LENS_FACING_FRONT
                            } else {
                                CameraSelector.LENS_FACING_BACK
                            }
                        },
                    ) {
                        Icon(
                            Icons.Filled.Cameraswitch,
                            contentDescription = stringResource(R.string.fridge_scan_switch_camera),
                        )
                    }
                    TextButton(
                        enabled = selected.isNotEmpty() && !saving && !recognizing,
                        onClick = {
                            saving = true
                            scope.launch {
                                var added = 0
                                var dup = 0
                                selected.forEach { name ->
                                    val hit = candidates.firstOrNull { it.name == name } ?: return@forEach
                                    when (
                                        viewModel.saveNow(
                                            FridgeItem(
                                                name = hit.name,
                                                amount = hit.defaultAmount,
                                                unit = hit.unit,
                                            ),
                                        )
                                    ) {
                                        is SaveFridgeResult.Saved -> added++
                                        SaveFridgeResult.DuplicateName -> dup++
                                        SaveFridgeResult.BlankName -> Unit
                                    }
                                }
                                saving = false
                                selected = emptySet()
                                val msg = buildString {
                                    if (added > 0) append(context.getString(R.string.fridge_scan_added, added))
                                    if (dup > 0) {
                                        if (isNotEmpty()) append(" · ")
                                        append(context.getString(R.string.fridge_scan_duplicate, dup))
                                    }
                                    if (isEmpty()) append(context.getString(R.string.fridge_scan_nothing))
                                }
                                snackbar.showSnackbar(msg)
                            }
                        },
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Text(stringResource(R.string.fridge_scan_add_selected))
                    }
                },
            )
        },
    ) { padding ->
        PageFrame(Modifier.padding(padding), fillWidth = true) {
            if (!hasCameraPermission) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(layout.pagePadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.fridge_scan_need_permission))
                    TextButton(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text(stringResource(R.string.fridge_scan_grant_permission))
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        CameraCapturePreview(
                            lensFacing = lensFacing,
                            onImageCaptureReady = { imageCapture = it },
                            onError = { message ->
                                scope.launch { snackbar.showSnackbar(message) }
                            },
                        )
                        FloatingActionButton(
                            onClick = { takePhoto() },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 20.dp),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Icon(
                                Icons.Filled.PhotoCamera,
                                contentDescription = stringResource(R.string.fridge_scan_shutter),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        if (recognizing || saving) {
                            CircularProgressIndicator(Modifier.align(Alignment.Center))
                        }
                    }
                    Surface(
                        tonalElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = if (layout.isPad) 200.dp else 160.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    horizontal = layout.pagePadding,
                                    vertical = 12.dp,
                                ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (!FridgeVisionConfig.isConfigured) {
                                Text(
                                    stringResource(R.string.fridge_scan_need_api_key),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            Text(
                                stringResource(R.string.fridge_scan_help),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                statusText.ifBlank { stringResource(R.string.fridge_scan_idle) },
                                style = MaterialTheme.typography.labelLarge,
                            )
                            if (candidates.isEmpty()) {
                                Text(
                                    stringResource(R.string.fridge_scan_empty_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    candidates.forEach { item ->
                                        val checked = item.name in selected
                                        FilterChip(
                                            selected = checked,
                                            onClick = {
                                                selected = if (checked) {
                                                    selected - item.name
                                                } else {
                                                    selected + item.name
                                                }
                                            },
                                            label = {
                                                Text(
                                                    "${item.name} · ${(item.confidence * 100).toInt()}%",
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraCapturePreview(
    lensFacing: Int,
    onImageCaptureReady: (ImageCapture?) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var previewView by remember { mutableStateOf<PreviewView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            onImageCaptureReady(null)
            runCatching {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            }
        }
    }

    LaunchedEffect(previewView, lensFacing, lifecycleOwner) {
        val view = previewView ?: return@LaunchedEffect
        try {
            val cameraProvider = ProcessCameraProvider.getInstance(context).await()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = view.surfaceProvider
            }
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
            val selector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
            onImageCaptureReady(capture)
        } catch (error: Exception) {
            Log.e("FridgeScan", "camera bind failed", error)
            onImageCaptureReady(null)
            onError(context.getString(R.string.fridge_scan_camera_error))
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            }.also { previewView = it }
        },
    )
}

private suspend fun <T> com.google.common.util.concurrent.ListenableFuture<T>.await(): T =
    suspendCancellableCoroutine { cont ->
        addListener(
            {
                try {
                    cont.resume(get())
                } catch (error: Exception) {
                    cont.resumeWithException(error)
                }
            },
            Runnable::run,
        )
    }
