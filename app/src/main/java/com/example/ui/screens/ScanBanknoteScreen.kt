package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.AppLanguage
import com.example.data.model.CurrencyReference
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MistText
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyCardElevated
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SuspiciousCrimson
import com.example.ui.theme.SuspiciousCrimsonContainer
import com.example.ui.viewmodel.ScanAnalysisState
import java.util.concurrent.Executors

private enum class CaptureSide { FRONT, BACK }

@Composable
fun ScanBanknoteScreen(
    frontBitmap: Bitmap?,
    backBitmap: Bitmap?,
    currencies: List<CurrencyReference>,
    selectedCurrencyHint: CurrencyReference?,
    analysisState: ScanAnalysisState,
    language: AppLanguage,
    saveHistoryEnabled: Boolean,
    onFrontCaptured: (Bitmap?) -> Unit,
    onBackCaptured: (Bitmap?) -> Unit,
    onSelectCurrencyHint: (CurrencyReference?) -> Unit,
    onAnalyzeClick: (AppLanguage, Boolean) -> Unit,
    onAnalysisSuccessNavigate: () -> Unit,
    onResetAnalysisState: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var activeCameraSide by remember { mutableStateOf<CaptureSide?>(null) }
    var pendingPermissionSide by remember { mutableStateOf<CaptureSide?>(null) }
    var permissionDeniedBanner by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedBanner = false
            activeCameraSide = pendingPermissionSide
        } else {
            permissionDeniedBanner = true
        }
        pendingPermissionSide = null
    }

    val frontPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            loadBitmapFromUri(context, uri)?.let(onFrontCaptured)
        }
    }

    val backPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            loadBitmapFromUri(context, uri)?.let(onBackCaptured)
        }
    }

    LaunchedEffect(analysisState) {
        if (analysisState is ScanAnalysisState.Success) {
            onResetAnalysisState()
            onAnalysisSuccessNavigate()
        }
    }

    fun requestCameraFor(side: CaptureSide) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            permissionDeniedBanner = false
            activeCameraSide = side
        } else {
            pendingPermissionSide = side
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.scanTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = PureWhite
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavyCardElevated,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Scan guidance",
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Place the banknote flat under bright, even light without glare. Capture both Front & Back for best optical accuracy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MistText
                    )
                }
            }

            if (permissionDeniedBanner) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SuspiciousCrimsonContainer,
                    border = BorderStroke(1.dp, SuspiciousCrimson.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "Camera permission is required to capture photos directly. You can still upload images via the Photo Picker.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Front Capture Card
            BanknoteSideCaptureCard(
                sideLabel = strings.frontSide,
                bitmap = frontBitmap,
                cameraButtonText = strings.captureCamera,
                uploadButtonText = strings.uploadGallery,
                cameraTag = "scan_front_camera_button",
                uploadTag = "scan_front_upload_button",
                onCameraClick = { requestCameraFor(CaptureSide.FRONT) },
                onUploadClick = {
                    frontPhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onClearClick = { onFrontCaptured(null) }
            )

            // Back Capture Card
            BanknoteSideCaptureCard(
                sideLabel = strings.backSide,
                bitmap = backBitmap,
                cameraButtonText = strings.captureCamera,
                uploadButtonText = strings.uploadGallery,
                cameraTag = "scan_back_camera_button",
                uploadTag = "scan_back_upload_button",
                onCameraClick = { requestCameraFor(CaptureSide.BACK) },
                onUploadClick = {
                    backPhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onClearClick = { onBackCaptured(null) }
            )

            // Currency Hint Selector
            Column {
                Text(
                    text = strings.currencyHintOptional,
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedCurrencyHint == null,
                            onClick = { onSelectCurrencyHint(null) },
                            label = { Text(strings.autoDetectCurrency) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = NavyVoid,
                                containerColor = NavyCard,
                                labelColor = MistText
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedCurrencyHint == null,
                                borderColor = NavyBorder
                            )
                        )
                    }
                    items(currencies, key = { it.code }) { currency ->
                        FilterChip(
                            selected = selectedCurrencyHint?.code == currency.code,
                            onClick = { onSelectCurrencyHint(currency) },
                            label = { Text("${currency.code} • ${currency.name}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = NavyVoid,
                                containerColor = NavyCard,
                                labelColor = MistText
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedCurrencyHint?.code == currency.code,
                                borderColor = NavyBorder
                            )
                        )
                    }
                }
            }

            if (analysisState is ScanAnalysisState.Error) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SuspiciousCrimsonContainer,
                    border = BorderStroke(1.dp, SuspiciousCrimson.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = analysisState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    )
                }
            }

            if (analysisState is ScanAnalysisState.Analyzing) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyCardElevated),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = ElectricCyan,
                            modifier = Modifier.size(32.dp),
                            strokeWidth = 3.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = strings.analyzingTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.analyzingSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MistText
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onAnalyzeClick(language, saveHistoryEnabled) },
                enabled = (frontBitmap != null || backBitmap != null) && analysisState !is ScanAnalysisState.Analyzing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("analyze_banknote_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = NavyVoid,
                    disabledContainerColor = NavyCardElevated,
                    disabledContentColor = MutedSlateText
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.DocumentScanner,
                    contentDescription = strings.analyzeBanknote,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.analyzeBanknote,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    activeCameraSide?.let { side ->
        BanknoteCameraDialog(
            sideLabel = if (side == CaptureSide.FRONT) strings.frontSide else strings.backSide,
            onDismiss = { activeCameraSide = null },
            onBitmapCaptured = { captured ->
                if (side == CaptureSide.FRONT) onFrontCaptured(captured)
                else onBackCaptured(captured)
                activeCameraSide = null
            }
        )
    }
}

@Composable
private fun BanknoteSideCaptureCard(
    sideLabel: String,
    bitmap: Bitmap?,
    cameraButtonText: String,
    uploadButtonText: String,
    cameraTag: String,
    uploadTag: String,
    onCameraClick: () -> Unit,
    onUploadClick: () -> Unit,
    onClearClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = BorderStroke(1.dp, if (bitmap != null) ElectricCyan.copy(alpha = 0.6f) else NavyBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sideLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
                if (bitmap != null) {
                    IconButton(onClick = onClearClick) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Remove $sideLabel",
                            tint = MutedSlateText
                        )
                    }
                }
            }

            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "$sideLabel preview",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Resolution: ${bitmap.width} × ${bitmap.height} px",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(NavyVoid.copy(alpha = 0.65f))
                        .border(1.dp, NavyBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No image captured yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlateText
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCameraClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag(cameraTag),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = cameraButtonText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(cameraButtonText, style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = onUploadClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag(uploadTag),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MistText)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = uploadButtonText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(uploadButtonText, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun BanknoteCameraDialog(
    sideLabel: String,
    onDismiss: () -> Unit,
    onBitmapCaptured: (Bitmap) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .build()
    }
    var cameraError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { cameraExecutor.shutdown() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NavyVoid)
        ) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageCapture
                            )
                        } catch (e: Exception) {
                            Log.e("BanknoteCamera", "Camera binding failed", e)
                            cameraError = e.localizedMessage ?: "Camera unavailable on this device."
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )

            // Alignment guide frame
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.88f)
                    .height(210.dp)
                    .border(2.dp, ElectricCyan, RoundedCornerShape(16.dp))
            )

            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyVoid.copy(alpha = 0.8f)
                ) {
                    Text(
                        text = sideLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(NavyVoid.copy(alpha = 0.8f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close camera",
                        tint = PureWhite
                    )
                }
            }

            cameraError?.let { err ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = SuspiciousCrimsonContainer
                ) {
                    Text(
                        text = err,
                        color = PureWhite,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            // Capture Shutter Button
            Button(
                onClick = {
                    imageCapture.takePicture(
                        cameraExecutor,
                        object : ImageCapture.OnImageCapturedCallback() {
                            override fun onCaptureSuccess(image: ImageProxy) {
                                val bmp = imageProxyToBitmap(image)
                                image.close()
                                if (bmp != null) {
                                    ContextCompat.getMainExecutor(context).execute {
                                        onBitmapCaptured(bmp)
                                    }
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                Log.e("BanknoteCamera", "Capture failed", exception)
                                ContextCompat.getMainExecutor(context).execute {
                                    cameraError = exception.localizedMessage ?: "Capture failed."
                                }
                            }
                        }
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 36.dp)
                    .height(56.dp)
                    .testTag("camera_shutter_button"),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = NavyVoid
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = "Capture photo"
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Capture", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    val buffer = image.planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val rotation = image.imageInfo.rotationDegrees
    if (rotation == 0) return raw
    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
    return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
}

private fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    } catch (e: Exception) {
        Log.e("ScanBanknote", "Failed reading image from URI", e)
        null
    }
}
