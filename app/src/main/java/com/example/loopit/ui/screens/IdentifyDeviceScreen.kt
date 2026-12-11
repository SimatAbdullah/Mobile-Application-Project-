
package com.example.loopit.ui.screens

import com.example.loopit.R
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val identifyPurple = Color(0xFF504DCC)
private val identifyBackground = Color(0xFFF8FAFD)
private val identifySoftPurple = Color(0xFFF0EFFF)
private val identifyText = Color(0xFF20202A)
private val identifyMuted = Color(0xFF747584)
private val identifyBorder = Color(0xFFE8E8F0)

private val deviceCategories = listOf(
    "Smartphone", "Charger", "Tablet", "Laptop",
    "Accessories", "Other Devices"
)

@Composable
fun IdentifyDeviceRoute(
    onBackClick: () -> Unit = {},
    onContinueToDisposalGuidance: (String) -> Unit = {},
    onTakePhotoClick: (() -> Unit)? = null
) {
    var selectedDevice by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var otherDeviceName by rememberSaveable {
        mutableStateOf("")
    }

    var capturedPhoto by remember {
        mutableStateOf<Bitmap?>(null)
    }

    var suggestedDevice by remember {
        mutableStateOf<String?>(null)
    }

    var suggestionConfidence by remember {
        mutableFloatStateOf(0f)
    }

    var photoMessage by remember {
        mutableStateOf<String?>(null)
    }

    var imageLabels by remember {
        mutableStateOf<List<String>>(emptyList())
    }

    var showLabelDetails by remember {
        mutableStateOf(false)
    }

    var isAnalyzing by remember {
        mutableStateOf(false)
    }

    var analysisRequestId by remember {
        mutableIntStateOf(0)
    }

    val context = LocalContext.current
    val resource_qn_identify_analyzing = stringResource(R.string.qn_identify_analyzing)
    val resource_qn_identify_ai_verify = stringResource(R.string.qn_identify_ai_verify)
    val resource_qn_identify_low_confidence = stringResource(R.string.qn_identify_low_confidence)
    val resource_qn_identify_analysis_error = stringResource(R.string.qn_identify_analysis_error)
    val resource_qn_identify_no_photo = stringResource(R.string.qn_identify_no_photo)
    val resource_qn_identify_gallery_error = stringResource(R.string.qn_identify_gallery_error)
    val analysisScope = rememberCoroutineScope()

    fun clearPhotoState() {
        analysisRequestId += 1
        capturedPhoto = null
        suggestedDevice = null
        suggestionConfidence = 0f
        photoMessage = null
        imageLabels = emptyList()
        showLabelDetails = false
        isAnalyzing = false
    }

    fun analyzeImage(bitmap: Bitmap) {
        analysisRequestId += 1
        val requestId = analysisRequestId

        isAnalyzing = true
        suggestedDevice = null
        suggestionConfidence = 0f
        imageLabels = emptyList()
        showLabelDetails = false
        photoMessage = resource_qn_identify_analyzing

        analysisScope.launch {
            try {
                val predictions = withContext(Dispatchers.Default) {
                    TeachableMachineClassifier(
                        context.applicationContext
                    ).use { classifier ->
                        classifier.classify(bitmap)
                    }
                }

                if (requestId == analysisRequestId) {
                    imageLabels = predictions.map { prediction ->
                        "${prediction.label}: ${(prediction.score * 100).toInt()}%"
                    }

                    val candidate = predictions.firstOrNull()

                    if (
                        candidate != null &&
                        candidate.score >= 0.70f
                    ) {
                        suggestedDevice = candidate.label
                        suggestionConfidence = candidate.score

                        photoMessage = resource_qn_identify_ai_verify
                    } else {
                        photoMessage = resource_qn_identify_low_confidence
                    }
                }
            } catch (error: Exception) {
                if (requestId == analysisRequestId) {
                    photoMessage = resource_qn_identify_analysis_error
                }

                android.util.Log.e(
                    "LoopitIdentify",
                    "Teachable Machine error",
                    error
                )
            } finally {
                if (requestId == analysisRequestId) {
                    isAnalyzing = false
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { photo ->
        if (photo == null) {
            photoMessage = resource_qn_identify_no_photo
        } else {
            clearPhotoState()
            capturedPhoto = photo
            analyzeImage(photo)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            clearPhotoState()

            try {
                val photo = decodeGalleryPreview(context, uri)
                    ?: throw IllegalArgumentException(
                        "Could not decode image"
                    )

                capturedPhoto = photo
                analyzeImage(photo)
            } catch (_: Exception) {
                photoMessage = resource_qn_identify_gallery_error
            }
        }
    }

    IdentifyDeviceScreen(
        selectedDevice = selectedDevice,
        otherDeviceName = otherDeviceName,
        capturedPhoto = capturedPhoto,
        suggestedDevice = suggestedDevice,
        suggestionConfidence = suggestionConfidence,
        photoMessage = photoMessage,
        imageLabels = imageLabels,
        showLabelDetails = showLabelDetails,
        isAnalyzing = isAnalyzing,
        onBackClick = {
            if (selectedDevice != null) {
                selectedDevice = null
                clearPhotoState()
            } else {
                clearPhotoState()
                onBackClick()
            }
        },
        onTakePhotoClick = {
            if (onTakePhotoClick != null) {
                onTakePhotoClick()
            } else {
                cameraLauncher.launch(null)
            }
        },
        onGalleryClick = {
            galleryLauncher.launch("image/*")
        },
        onConfirmSuggestion = { suggestion ->
            selectedDevice = suggestion
            suggestedDevice = null
        },
        onToggleLabelDetails = {
            showLabelDetails = !showLabelDetails
        },
        onDeviceSelected = { device ->
            selectedDevice = device
            otherDeviceName = ""
            suggestedDevice = null
            photoMessage = null
            imageLabels = emptyList()
        },
        onOtherDeviceNameChange = {
            otherDeviceName = it.take(80)
        },
        onContinueToDisposalGuidance = onContinueToDisposalGuidance,
        onResetSelection = {
            selectedDevice = null
            clearPhotoState()
        }
    )
}

@Composable
fun IdentifyDeviceScreen(
    selectedDevice: String? = null,
    otherDeviceName: String = "",
    capturedPhoto: Bitmap? = null,
    suggestedDevice: String? = null,
    suggestionConfidence: Float = 0f,
    photoMessage: String? = null,
    imageLabels: List<String> = emptyList(),
    showLabelDetails: Boolean = false,
    isAnalyzing: Boolean = false,
    onBackClick: () -> Unit = {},
    onTakePhotoClick: () -> Unit = {},
    onGalleryClick: () -> Unit = {},
    onConfirmSuggestion: (String) -> Unit = {},
    onToggleLabelDetails: () -> Unit = {},
    onDeviceSelected: (String) -> Unit = {},
    onOtherDeviceNameChange: (String) -> Unit = {},
    onContinueToDisposalGuidance: (String) -> Unit = {},
    onResetSelection: () -> Unit = {}
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(identifyBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.offset(x = (-12).dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.qn_back),
                    tint = identifyText
                )
            }

            Text(
                text = if (selectedDevice == null) {
                    stringResource(R.string.qn_identify_title)
                } else {
                    stringResource(R.string.qn_identify_result_title)
                },
                modifier = Modifier.semantics { heading() },
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = identifyText
            )
        }

        Spacer(Modifier.height(20.dp))

        if (selectedDevice == null) {
            Text(
                text = stringResource(R.string.qn_identify_heading),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = identifyText
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.qn_identify_intro),
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = identifyMuted
            )

            Spacer(Modifier.height(24.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        enabled = !isAnalyzing,
                        role = Role.Button,
                        onClick = onTakePhotoClick
                    ),
                shape = RoundedCornerShape(18.dp),
                color = identifySoftPurple,
                border = BorderStroke(
                    1.dp,
                    Color(0xFFDCD9FC)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 20.dp,
                            vertical = 26.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .background(
                                Color.White,
                                RoundedCornerShape(18.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        DeviceSymbol(
                            device = "Camera",
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = stringResource(R.string.qn_identify_take_photo),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = identifyPurple
                    )

                    Spacer(Modifier.height(5.dp))

                    Text(
                        text = stringResource(R.string.qn_identify_take_photo_desc),
                        fontSize = 12.sp,
                        color = identifyMuted
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = onGalleryClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                enabled = !isAnalyzing,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    identifyPurple
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = identifyPurple
                )
            ) {
                Text(
                    text = stringResource(R.string.qn_identify_gallery),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            capturedPhoto?.let { photo ->
                Spacer(Modifier.height(12.dp))

                Image(
                    bitmap = photo.asImageBitmap(),
                    contentDescription = stringResource(R.string.qn_identify_photo_selected),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentScale = ContentScale.Fit
                )
            }

            if (isAnalyzing) {
                Spacer(Modifier.height(12.dp))

                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }

            photoMessage?.let { message ->
                Spacer(Modifier.height(10.dp))

                Text(
                    text = message,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = identifyMuted
                )
            }

            suggestedDevice?.let { suggestion ->
                Spacer(Modifier.height(12.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = identifySoftPurple,
                    border = BorderStroke(
                        1.dp,
                        Color(0xFFDCD9FC)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.qn_identify_ai_suggestion),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = identifyPurple
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = identifyDisplayName(suggestion),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = identifyText
                        )

                        Text(
                            text = stringResource(
                                R.string.qn_identify_model_score,
                                (suggestionConfidence * 100).toInt()
                            ),
                            fontSize = 12.sp,
                            color = identifyMuted
                        )

                        Spacer(Modifier.height(12.dp))

                        Button(
                            onClick = { onConfirmSuggestion(suggestion) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = identifyPurple
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.qn_identify_confirm, identifyDisplayName(suggestion))
                            )
                        }

                        Text(
                            text = stringResource(R.string.qn_identify_wrong_suggestion),
                            fontSize = 12.sp,
                            color = identifyMuted
                        )
                    }
                }
            }

            if (imageLabels.isNotEmpty()) {
                TextButton(
                    onClick = onToggleLabelDetails
                ) {
                    Text(
                        text = if (showLabelDetails) {
                            stringResource(R.string.qn_identify_hide_analysis)
                        } else {
                            stringResource(R.string.qn_identify_view_analysis)
                        },
                        color = identifyPurple,
                        fontSize = 12.sp
                    )
                }

                if (showLabelDetails) {
                    Text(
                        text = stringResource(R.string.qn_identify_model_labels, imageLabels.joinToString("\n")),
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = identifyMuted
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = identifyBorder
                )

                Text(
                    text = stringResource(R.string.qn_identify_or),
                    modifier = Modifier.padding(
                        horizontal = 12.dp
                    ),
                    fontSize = 14.sp,
                    color = identifyMuted
                )

                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = identifyBorder
                )
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.qn_identify_select_manually),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                color = identifyMuted
            )

            Spacer(Modifier.height(12.dp))

            deviceCategories.forEach { device ->
                IdentifyDeviceOption(
                    device = device,
                    enabled = !isAnalyzing,
                    onClick = { onDeviceSelected(device) }
                )

                Spacer(Modifier.height(10.dp))
            }

            Spacer(Modifier.height(20.dp))
        } else {
            val device = selectedDevice!!

            Spacer(Modifier.height(18.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 20.dp,
                            vertical = 30.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .background(
                                identifySoftPurple,
                                RoundedCornerShape(26.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        DeviceSymbol(
                            device = device,
                            modifier = Modifier.size(58.dp)
                        )
                    }

                    capturedPhoto?.let { photo ->
                        Spacer(Modifier.height(14.dp))

                        Image(
                            bitmap = photo.asImageBitmap(),
                            contentDescription = stringResource(R.string.qn_identify_photo_used),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            contentScale = ContentScale.Fit
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    Text(
                        text = stringResource(R.string.qn_identify_device_selected),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = identifyPurple
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = identifyDisplayName(device),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = identifyText
                    )

                    if (device == "Other Devices") {
                        Spacer(Modifier.height(18.dp))

                        OutlinedTextField(
                            value = otherDeviceName,
                            onValueChange = onOtherDeviceNameChange,
                            label = {
                                Text(stringResource(R.string.qn_identify_device_name))
                            },
                            placeholder = {
                                Text(stringResource(R.string.qn_identify_other_example))
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = stringResource(R.string.qn_identify_other_instruction),
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = identifyMuted,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = if (device == "Other Devices") {
                            stringResource(R.string.qn_identify_general_guidance)
                        } else {
                            stringResource(R.string.qn_identify_next_step)
                        },
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = identifyMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            Button(
                onClick = {
                    onContinueToDisposalGuidance(device)
                },
                enabled = device != "Other Devices" ||
                        otherDeviceName.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = identifyPurple,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = stringResource(R.string.qn_identify_continue),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(12.dp))

            TextButton(
                onClick = onResetSelection,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.qn_identify_not_your_device),
                    fontSize = 13.sp,
                    color = identifyPurple
                )
            }
        }
    }
}

private fun decodeGalleryPreview(
    context: Context,
    uri: Uri
): Bitmap? {
    val bounds = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }

    context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(
            it,
            null,
            bounds
        )
    }

    if (
        bounds.outWidth <= 0 ||
        bounds.outHeight <= 0
    ) {
        return null
    }

    var sampleSize = 1

    while (
        bounds.outWidth / sampleSize > 1024 ||
        bounds.outHeight / sampleSize > 1024
    ) {
        sampleSize *= 2
    }

    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
    }

    return context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(
            it,
            null,
            options
        )
    }
}

@Composable
private fun identifyDisplayName(device: String): String = when (device) {
    "Smartphone" -> stringResource(R.string.qn_device_smartphone)
    "Charger" -> stringResource(R.string.qn_device_charger)
    "Tablet" -> stringResource(R.string.qn_device_tablet)
    "Laptop" -> stringResource(R.string.qn_device_laptop)
    "Accessories" -> stringResource(R.string.qn_device_accessories)
    "Other Devices" -> stringResource(R.string.qn_device_other)
    else -> device
}

@Composable
private fun IdentifyDeviceOption(
    device: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(
            1.dp,
            identifyBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .heightIn(min = 42.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        identifySoftPurple,
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                DeviceSymbol(
                    device = device,
                    modifier = Modifier.size(27.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Text(
                text = identifyDisplayName(device),
                modifier = Modifier.weight(1f),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = identifyText
            )

            Text(
                text = "›",
                modifier = Modifier.clearAndSetSemantics { },
                fontSize = 25.sp,
                color = identifyPurple
            )
        }
    }
}

@Composable
private fun DeviceSymbol(
    device: String,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 2.dp.toPx()
        val corner = CornerRadius(4.dp.toPx())

        when (device) {
            "Smartphone", "Tablet" -> {
                val left = if (device == "Tablet") {
                    0.20f
                } else {
                    0.30f
                }

                val width = if (device == "Tablet") {
                    0.60f
                } else {
                    0.40f
                }

                drawRoundRect(
                    color = identifyPurple,
                    topLeft = Offset(
                        w * left,
                        h * 0.10f
                    ),
                    size = Size(
                        w * width,
                        h * 0.80f
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = stroke)
                )

                drawCircle(
                    color = identifyPurple,
                    radius = w * 0.025f,
                    center = Offset(
                        w * 0.50f,
                        h * 0.81f
                    )
                )
            }

            "Laptop" -> {
                drawRoundRect(
                    color = identifyPurple,
                    topLeft = Offset(
                        w * 0.16f,
                        h * 0.18f
                    ),
                    size = Size(
                        w * 0.68f,
                        h * 0.52f
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = stroke)
                )

                drawLine(
                    color = identifyPurple,
                    start = Offset(
                        w * 0.08f,
                        h * 0.79f
                    ),
                    end = Offset(
                        w * 0.92f,
                        h * 0.79f
                    ),
                    strokeWidth = stroke
                )
            }

            "Charger" -> {
                drawRoundRect(
                    color = identifyPurple,
                    topLeft = Offset(
                        w * 0.31f,
                        h * 0.28f
                    ),
                    size = Size(
                        w * 0.38f,
                        h * 0.36f
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = stroke)
                )

                drawLine(
                    color = identifyPurple,
                    start = Offset(
                        w * 0.41f,
                        h * 0.15f
                    ),
                    end = Offset(
                        w * 0.41f,
                        h * 0.28f
                    ),
                    strokeWidth = stroke
                )

                drawLine(
                    color = identifyPurple,
                    start = Offset(
                        w * 0.59f,
                        h * 0.15f
                    ),
                    end = Offset(
                        w * 0.59f,
                        h * 0.28f
                    ),
                    strokeWidth = stroke
                )

                drawLine(
                    color = identifyPurple,
                    start = Offset(
                        w * 0.50f,
                        h * 0.64f
                    ),
                    end = Offset(
                        w * 0.50f,
                        h * 0.88f
                    ),
                    strokeWidth = stroke
                )
            }

            "Accessories" -> {
                drawArc(
                    color = identifyPurple,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(
                        w * 0.22f,
                        h * 0.16f
                    ),
                    size = Size(
                        w * 0.56f,
                        h * 0.60f
                    ),
                    style = Stroke(width = stroke)
                )

                drawRoundRect(
                    color = identifyPurple,
                    topLeft = Offset(
                        w * 0.18f,
                        h * 0.55f
                    ),
                    size = Size(
                        w * 0.16f,
                        h * 0.28f
                    ),
                    cornerRadius = corner
                )

                drawRoundRect(
                    color = identifyPurple,
                    topLeft = Offset(
                        w * 0.66f,
                        h * 0.55f
                    ),
                    size = Size(
                        w * 0.16f,
                        h * 0.28f
                    ),
                    cornerRadius = corner
                )
            }

            "Other Devices" -> {
                drawRoundRect(
                    color = identifyPurple,
                    topLeft = Offset(
                        w * 0.13f,
                        h * 0.17f
                    ),
                    size = Size(
                        w * 0.74f,
                        h * 0.55f
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = stroke)
                )

                drawLine(
                    color = identifyPurple,
                    start = Offset(
                        w * 0.50f,
                        h * 0.72f
                    ),
                    end = Offset(
                        w * 0.50f,
                        h * 0.86f
                    ),
                    strokeWidth = stroke
                )

                drawLine(
                    color = identifyPurple,
                    start = Offset(
                        w * 0.31f,
                        h * 0.86f
                    ),
                    end = Offset(
                        w * 0.69f,
                        h * 0.86f
                    ),
                    strokeWidth = stroke
                )
            }

            "Camera" -> {
                drawRoundRect(
                    color = identifyPurple,
                    topLeft = Offset(
                        w * 0.12f,
                        h * 0.25f
                    ),
                    size = Size(
                        w * 0.76f,
                        h * 0.58f
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = stroke)
                )

                drawCircle(
                    color = identifyPurple,
                    radius = w * 0.15f,
                    center = Offset(
                        w * 0.50f,
                        h * 0.54f
                    ),
                    style = Stroke(width = stroke)
                )

                drawLine(
                    color = identifyPurple,
                    start = Offset(
                        w * 0.31f,
                        h * 0.25f
                    ),
                    end = Offset(
                        w * 0.39f,
                        h * 0.15f
                    ),
                    strokeWidth = stroke
                )
            }
        }
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    name = "Identify Device"
)
@Composable
private fun IdentifyDevicePreview() {
    MaterialTheme {
        IdentifyDeviceScreen()
    }
}
