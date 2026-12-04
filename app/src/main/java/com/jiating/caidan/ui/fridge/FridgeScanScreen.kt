package com.jiating.caidan.ui.fridge

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.jiating.caidan.R
import com.jiating.caidan.domain.FridgeFoodLabels
import com.jiating.caidan.domain.FridgeItem
import com.jiating.caidan.domain.SaveFridgeResult
import com.jiating.caidan.ui.common.PageFrame
import com.jiating.caidan.ui.layout.rememberMenuLayout
import com.jiating.caidan.ui.mealViewModel
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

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
    var busy by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }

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
                        enabled = selected.isNotEmpty() && !busy,
                        onClick = {
                            busy = true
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
                                busy = false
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
                        CameraLabelPreview(
                            lensFacing = lensFacing,
                            onCandidates = { next ->
                                candidates = next
                                statusText = if (next.isEmpty()) {
                                    context.getString(R.string.fridge_scan_searching)
                                } else {
                                    context.getString(R.string.fridge_scan_found, next.size)
                                }
                            },
                            onError = { message ->
                                scope.launch { snackbar.showSnackbar(message) }
                            },
                        )
                        if (busy) {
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
                            Text(
                                stringResource(R.string.fridge_scan_help),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                statusText.ifBlank { stringResource(R.string.fridge_scan_searching) },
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
private fun CameraLabelPreview(
    lensFacing: Int,
    onCandidates: (List<ScanCandidate>) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val labeler = remember {
        ImageLabeling.getClient(
            ImageLabelerOptions.Builder().setConfidenceThreshold(0.5f).build(),
        )
    }
    val analyzing = remember { AtomicBoolean(false) }
    val lastRunMs = remember { AtomicLong(0L) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
            labeler.close()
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
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                .build()
            analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                val now = System.currentTimeMillis()
                if (now - lastRunMs.get() < 700L || !analyzing.compareAndSet(false, true)) {
                    imageProxy.close()
                    return@setAnalyzer
                }
                lastRunMs.set(now)
                val mediaImage = imageProxy.image
                if (mediaImage == null) {
                    analyzing.set(false)
                    imageProxy.close()
                    return@setAnalyzer
                }
                val image = InputImage.fromMediaImage(
                    mediaImage,
                    imageProxy.imageInfo.rotationDegrees,
                )
                labeler.process(image)
                    .addOnSuccessListener { labels ->
                        val mapped = labels.mapNotNull { label ->
                            val food = FridgeFoodLabels.mapLabel(label.text, label.confidence)
                                ?: return@mapNotNull null
                            ScanCandidate(
                                name = food.name,
                                unit = food.unit,
                                defaultAmount = food.defaultAmount,
                                confidence = label.confidence,
                            )
                        }
                            .groupBy { it.name }
                            .map { (_, list) -> list.maxBy { it.confidence } }
                            .sortedByDescending { it.confidence }
                            .take(8)
                            .filter { it.name !in setOf("食材", "蔬菜", "水果") }
                        view.post { onCandidates(mapped) }
                    }
                    .addOnFailureListener { error ->
                        Log.w("FridgeScan", "label failed", error)
                    }
                    .addOnCompleteListener {
                        analyzing.set(false)
                        imageProxy.close()
                    }
            }
            val selector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
        } catch (error: Exception) {
            Log.e("FridgeScan", "camera bind failed", error)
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

/** Guava ListenableFuture → coroutine。 */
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
