package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ocr.OcrDocumentSnapshot
import com.example.domain.ocr.OcrDraftClass
import com.example.domain.ocr.OcrDraftWarning
import com.example.domain.ocr.OcrGridConfig
import com.example.domain.ocr.OcrGridParser
import com.example.domain.ocr.OcrParseResult
import com.example.domain.ocr.OcrParseStatus
import com.example.domain.ocr.WeekParityTokenMode
import com.example.ocr.ImageDecodeResult
import com.example.ocr.OcrReadResult
import com.example.ocr.OnDeviceOcrEngine
import com.example.ui.components.OcrConfirmOverlapDialog
import com.example.ui.components.OcrDraftEditorDialog
import com.example.ui.components.OcrPeriodTableDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.WarningBanner
import com.example.ui.components.isDarkSurfaceActive
import com.example.ui.model.Weekday
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WarningBgDark
import com.example.ui.theme.WarningBgLight
import com.example.ui.theme.WarningFgDark
import com.example.ui.theme.WarningFgLight
import com.example.ui.viewmodel.ClassWakeUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OcrImportScreen(
    uiState: ClassWakeUiState,
    onBack: () -> Unit,
    onConfirmImport: (List<OcrDraftClass>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var extraRotation by remember { mutableIntStateOf(0) }
    var appliedRotation by remember { mutableIntStateOf(0) }
    var isProcessing by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var errorNotice by remember { mutableStateOf<String?>(null) }

    var lastSnapshot by remember { mutableStateOf<OcrDocumentSnapshot?>(null) }
    var gridConfig by remember(uiState.campuses) {
        mutableStateOf(
            OcrGridConfig(
                defaultCampusId = uiState.campuses.firstOrNull()?.id,
            ),
        )
    }
    var parseResult by remember { mutableStateOf<OcrParseResult?>(null) }
    var drafts by remember { mutableStateOf<List<OcrDraftClass>>(emptyList()) }

    var showConfigExpanded by remember { mutableStateOf(false) }
    var showPeriodDialog by remember { mutableStateOf(false) }
    var showDraftDialog by remember { mutableStateOf(false) }
    var editingDraft by remember { mutableStateOf<OcrDraftClass?>(null) }
    var showOverlapConfirmDialog by remember { mutableStateOf(false) }

    // Text states for editable grid bounds
    var leftText by remember(gridConfig.gridLeftFraction) { mutableStateOf(gridConfig.gridLeftFraction.toString()) }
    var rightText by remember(gridConfig.gridRightFraction) { mutableStateOf(gridConfig.gridRightFraction.toString()) }
    var topText by remember(gridConfig.gridTopFraction) { mutableStateOf(gridConfig.gridTopFraction.toString()) }
    var bottomText by remember(gridConfig.gridBottomFraction) { mutableStateOf(gridConfig.gridBottomFraction.toString()) }

    // Recycle in-memory preview bitmap when leaving screen (zero persistence).
    DisposableEffect(Unit) {
        onDispose {
            previewBitmap?.takeIf { !it.isRecycled }?.recycle()
        }
    }

    val campusMap = remember(uiState.campuses) { uiState.campuses.associateBy { it.id } }

    val applyValidatedDrafts: (List<OcrDraftClass>) -> Unit = { updated ->
        drafts = OcrGridParser.validateDrafts(updated, uiState.classes)
    }

    val runParser: (OcrDocumentSnapshot, OcrGridConfig) -> Unit = { snapshot, cfg ->
        val result = OcrGridParser.parse(
            snapshot = snapshot,
            config = cfg,
            campuses = uiState.campuses,
            existingClasses = uiState.classes,
        )
        parseResult = result
        drafts = result.drafts
        errorNotice = if (result.status == OcrParseStatus.ERROR ||
            result.status == OcrParseStatus.NO_TEXT ||
            result.status == OcrParseStatus.UNSUITABLE_LAYOUT
        ) {
            result.message
        } else {
            null
        }
        statusNotice = if (result.status == OcrParseStatus.SUCCESS) result.message else null
    }

    val loadAndScanImage: (Uri, Int, Boolean) -> Unit = { uri, rotation, runOcrAfter ->
        scope.launch {
            isProcessing = true
            errorNotice = null
            statusNotice = null
            when (val decoded = OnDeviceOcrEngine.loadBitmapInMemory(context, uri, rotation)) {
                is ImageDecodeResult.Error -> {
                    isProcessing = false
                    errorNotice = decoded.message
                    previewBitmap?.takeIf { !it.isRecycled }?.recycle()
                    previewBitmap = null
                    lastSnapshot = null
                    parseResult = OcrParseResult(OcrParseStatus.ERROR, message = decoded.message)
                    drafts = emptyList()
                }
                is ImageDecodeResult.Success -> {
                    previewBitmap?.takeIf { !it.isRecycled && it != decoded.bitmap }?.recycle()
                    previewBitmap = decoded.bitmap
                    appliedRotation = decoded.appliedRotationDegrees

                    if (!runOcrAfter) {
                        isProcessing = false
                    } else {
                        when (val ocr = OnDeviceOcrEngine.recognizeTextOnDevice(decoded.bitmap, decoded.appliedRotationDegrees)) {
                            is OcrReadResult.NoText -> {
                                isProcessing = false
                                lastSnapshot = null
                                drafts = emptyList()
                                val msg = "Không phát hiện chữ trong ảnh. Hãy thử xoay đúng chiều, chọn ảnh rõ hơn hoặc nhập tay."
                                parseResult = OcrParseResult(OcrParseStatus.NO_TEXT, message = msg)
                                errorNotice = msg
                            }
                            is OcrReadResult.Error -> {
                                isProcessing = false
                                lastSnapshot = null
                                drafts = emptyList()
                                parseResult = OcrParseResult(OcrParseStatus.ERROR, message = ocr.message)
                                errorNotice = ocr.message
                            }
                            is OcrReadResult.Success -> {
                                isProcessing = false
                                lastSnapshot = ocr.snapshot
                                runParser(ocr.snapshot, gridConfig)
                            }
                        }
                    }
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) {
            statusNotice = context.getString(R.string.ocr_pick_cancelled)
        } else {
            selectedUri = uri
            extraRotation = 0
            lastSnapshot = null
            drafts = emptyList()
            parseResult = null
            loadAndScanImage(uri, 0, true)
        }
    }

    val selectedDrafts = drafts.filter { it.selected }
    val blockingErrorCount = selectedDrafts.count { it.hasBlockingErrors }
    val overlapCount = selectedDrafts.count {
        OcrDraftWarning.OVERLAPS_EXISTING in it.warnings || OcrDraftWarning.OVERLAPS_IN_DRAFT in it.warnings
    }
    val canConfirm = selectedDrafts.isNotEmpty() && blockingErrorCount == 0

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ocr_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ocr_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (blockingErrorCount > 0) {
                        Text(
                            text = stringResource(R.string.ocr_confirm_blocked_hint, blockingErrorCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else if (selectedDrafts.isEmpty()) {
                        Text(
                            text = stringResource(R.string.ocr_confirm_empty_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = {
                            if (overlapCount > 0) {
                                showOverlapConfirmDialog = true
                            } else {
                                onConfirmImport(selectedDrafts)
                            }
                        },
                        enabled = canConfirm && !isProcessing,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("ocr_confirm_import_button"),
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ocr_confirm_button, selectedDrafts.size))
                    }
                }
            }
        },
        modifier = modifier,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .testTag("ocr_import_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Privacy & local processing banner
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.ocr_privacy_banner),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }

                // Unverified school template warning
                item {
                    WarningBanner(text = stringResource(R.string.ocr_template_unverified_banner))
                }

                // Photo picker & preview card
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val bmp = previewBitmap
                            if (bmp != null && !bmp.isRecycled) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 160.dp, max = 260.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = stringResource(R.string.cd_ocr_preview),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    if (isProcessing) {
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary)
                                                Text(
                                                    text = stringResource(R.string.ocr_scanning),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.ocr_rotation_label, appliedRotation),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Image,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.ocr_no_image_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = stringResource(R.string.ocr_no_image_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    enabled = !isProcessing,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("ocr_pick_image_button"),
                                ) {
                                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        stringResource(
                                            if (selectedUri == null) R.string.ocr_pick_image else R.string.ocr_pick_another,
                                        ),
                                    )
                                }

                                if (selectedUri != null) {
                                    FilledTonalButton(
                                        onClick = {
                                            val uri = selectedUri ?: return@FilledTonalButton
                                            val nextRot = (extraRotation + 90) % 360
                                            extraRotation = nextRot
                                            loadAndScanImage(uri, nextRot, true)
                                        },
                                        enabled = !isProcessing,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("ocr_rotate_button"),
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Outlined.RotateRight,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.ocr_rotate_90))
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val uri = selectedUri ?: return@OutlinedButton
                                            loadAndScanImage(uri, extraRotation, true)
                                        },
                                        enabled = !isProcessing,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("ocr_rescan_button"),
                                    ) {
                                        Icon(Icons.Outlined.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.ocr_run_scan))
                                    }

                                    TextButton(
                                        onClick = {
                                            selectedUri = null
                                            previewBitmap?.takeIf { !it.isRecycled }?.recycle()
                                            previewBitmap = null
                                            extraRotation = 0
                                            appliedRotation = 0
                                            lastSnapshot = null
                                            parseResult = null
                                            drafts = emptyList()
                                            statusNotice = null
                                            errorNotice = null
                                        },
                                        enabled = !isProcessing,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.ocr_clear_image))
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            val demo = OcrGridParser.buildDemoSnapshotForTesting()
                                            lastSnapshot = demo
                                            runParser(demo, gridConfig)
                                        },
                                        enabled = !isProcessing,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("ocr_load_demo_button"),
                                    ) {
                                        Icon(Icons.Outlined.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.ocr_load_demo))
                                    }
                                }
                            }
                        }
                    }
                }

                // Status / error banners
                errorNotice?.let { err ->
                    item {
                        WarningBanner(text = err)
                    }
                }
                statusNotice?.let { info ->
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = info,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                }

                // Collapsible Grid & Period Config
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable { showConfigExpanded = !showConfigExpanded }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .testTag("ocr_config_toggle"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = stringResource(R.string.ocr_config_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = if (showConfigExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = null,
                                )
                            }

                            AnimatedVisibility(visible = showConfigExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.ocr_config_auto_headers),
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Switch(
                                            checked = gridConfig.autoDetectHeaders,
                                            onCheckedChange = { gridConfig = gridConfig.copy(autoDetectHeaders = it) },
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.ocr_config_include_sunday),
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Switch(
                                            checked = gridConfig.includeSunday,
                                            onCheckedChange = { gridConfig = gridConfig.copy(includeSunday = it) },
                                        )
                                    }

                                    if (uiState.campuses.isNotEmpty()) {
                                        Text(
                                            text = stringResource(R.string.ocr_config_default_campus),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            uiState.campuses.forEach { campus ->
                                                FilterChip(
                                                    selected = gridConfig.defaultCampusId == campus.id,
                                                    onClick = { gridConfig = gridConfig.copy(defaultCampusId = campus.id) },
                                                    label = { Text(campus.name) },
                                                    modifier = Modifier.heightIn(min = 48.dp),
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = stringResource(R.string.ocr_config_parity_mode),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        val modes = listOf(
                                            WeekParityTokenMode.AUTO_LABELS to R.string.ocr_parity_mode_auto,
                                            WeekParityTokenMode.SYMBOL_BASED to R.string.ocr_parity_mode_symbol,
                                            WeekParityTokenMode.ALL_WEEKLY to R.string.ocr_parity_mode_weekly,
                                        )
                                        modes.forEach { (mode, labelRes) ->
                                            FilterChip(
                                                selected = gridConfig.weekParityMode == mode,
                                                onClick = { gridConfig = gridConfig.copy(weekParityMode = mode) },
                                                label = { Text(stringResource(labelRes)) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            )
                                        }
                                    }

                                    if (gridConfig.weekParityMode != WeekParityTokenMode.ALL_WEEKLY) {
                                        OutlinedTextField(
                                            value = gridConfig.oddTokenPattern,
                                            onValueChange = { gridConfig = gridConfig.copy(oddTokenPattern = it) },
                                            label = { Text(stringResource(R.string.ocr_config_odd_pattern)) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        OutlinedTextField(
                                            value = gridConfig.evenTokenPattern,
                                            onValueChange = { gridConfig = gridConfig.copy(evenTokenPattern = it) },
                                            label = { Text(stringResource(R.string.ocr_config_even_pattern)) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }

                                    Text(
                                        text = stringResource(R.string.ocr_config_grid_bounds),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = leftText,
                                            onValueChange = {
                                                leftText = it
                                                it.toFloatOrNull()?.let { v ->
                                                    gridConfig = gridConfig.copy(gridLeftFraction = v.coerceIn(0f, 0.8f))
                                                }
                                            },
                                            label = { Text(stringResource(R.string.ocr_config_left)) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                        OutlinedTextField(
                                            value = rightText,
                                            onValueChange = {
                                                rightText = it
                                                it.toFloatOrNull()?.let { v ->
                                                    gridConfig = gridConfig.copy(gridRightFraction = v.coerceIn(0.2f, 1f))
                                                }
                                            },
                                            label = { Text(stringResource(R.string.ocr_config_right)) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = topText,
                                            onValueChange = {
                                                topText = it
                                                it.toFloatOrNull()?.let { v ->
                                                    gridConfig = gridConfig.copy(gridTopFraction = v.coerceIn(0f, 0.8f))
                                                }
                                            },
                                            label = { Text(stringResource(R.string.ocr_config_top)) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                        OutlinedTextField(
                                            value = bottomText,
                                            onValueChange = {
                                                bottomText = it
                                                it.toFloatOrNull()?.let { v ->
                                                    gridConfig = gridConfig.copy(gridBottomFraction = v.coerceIn(0.2f, 1f))
                                                }
                                            },
                                            label = { Text(stringResource(R.string.ocr_config_bottom)) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { showPeriodDialog = true },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("ocr_period_table_button"),
                                        ) {
                                            Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringResource(R.string.ocr_config_period_table_btn, gridConfig.periodSlots.size), maxLines = 1)
                                        }
                                        if (lastSnapshot != null) {
                                            FilledTonalButton(
                                                onClick = { lastSnapshot?.let { runParser(it, gridConfig) } },
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("ocr_reparse_button"),
                                            ) {
                                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(stringResource(R.string.ocr_rescan_grid))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Demo badge when viewing illustrative snapshot
                if (lastSnapshot?.isIllustrativeDemo == true) {
                    item {
                        StatusPill(
                            label = stringResource(R.string.ocr_demo_badge),
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }

                // Draft section header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.ocr_draft_section_title, selectedDrafts.size, drafts.size),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        FilledTonalButton(
                            onClick = {
                                editingDraft = null
                                showDraftDialog = true
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("ocr_add_manual_draft_button"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.ocr_add_manual_draft))
                        }
                    }
                }

                if (drafts.isEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.ocr_manual_fallback_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.ocr_manual_fallback_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(drafts, key = { it.id }) { draft ->
                        OcrDraftCard(
                            draft = draft,
                            campusName = draft.campusId?.let { campusMap[it]?.name },
                            onToggleSelected = { checked ->
                                applyValidatedDrafts(drafts.map { if (it.id == draft.id) it.copy(selected = checked) else it })
                            },
                            onEdit = {
                                editingDraft = draft
                                showDraftDialog = true
                            },
                            onDelete = {
                                applyValidatedDrafts(drafts.filterNot { it.id == draft.id })
                            },
                        )
                    }
                }

                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }

    if (showPeriodDialog) {
        OcrPeriodTableDialog(
            initialSlots = gridConfig.periodSlots,
            onDismiss = { showPeriodDialog = false },
            onApply = { updatedSlots ->
                gridConfig = gridConfig.copy(periodSlots = updatedSlots)
                showPeriodDialog = false
                lastSnapshot?.let { runParser(it, gridConfig) }
            },
        )
    }

    if (showDraftDialog) {
        OcrDraftEditorDialog(
            existing = editingDraft,
            campuses = uiState.campuses,
            gridConfig = gridConfig,
            onDismiss = { showDraftDialog = false },
            onSave = { saved ->
                val updatedList = if (editingDraft == null) {
                    drafts + saved
                } else {
                    drafts.map { if (it.id == saved.id) saved else it }
                }
                applyValidatedDrafts(updatedList)
                showDraftDialog = false
            },
        )
    }

    if (showOverlapConfirmDialog) {
        OcrConfirmOverlapDialog(
            overlapCount = overlapCount,
            onDismiss = { showOverlapConfirmDialog = false },
            onConfirmSave = {
                showOverlapConfirmDialog = false
                onConfirmImport(selectedDrafts)
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OcrDraftCard(
    draft: OcrDraftClass,
    campusName: String?,
    onToggleSelected: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val isDark = isDarkSurfaceActive()
    var showRaw by remember { mutableStateOf(false) }

    val dayLabel = draft.weekdayOrder?.let { stringResource(Weekday.fromOrder(it).fullLabelRes) } ?: "Chưa rõ thứ"
    val timeLabel = if (draft.startTime.isNotBlank() && draft.endTime.isNotBlank()) {
        "${draft.startTime}–${draft.endTime}"
    } else {
        "Chưa rõ giờ"
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = if (draft.selected) 2.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ocr_draft_card_${draft.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Checkbox(
                    checked = draft.selected,
                    onCheckedChange = onToggleSelected,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = draft.subject.ifBlank { "(Thiếu tên môn)" },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (draft.subject.isBlank()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$dayLabel • $timeLabel",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "${draft.room.ifBlank { "Thiếu phòng" }} • ${campusName ?: "Chưa chọn cơ sở"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.cd_edit_item))
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_item),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StatusPill(
                    label = stringResource(draft.weekRule.labelRes),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                if (draft.periodStart != null) {
                    val periodLabel = if (draft.periodEnd != null && draft.periodEnd != draft.periodStart) {
                        stringResource(R.string.ocr_period_badge, draft.periodStart, draft.periodEnd)
                    } else {
                        stringResource(R.string.ocr_period_single_badge, draft.periodStart)
                    }
                    StatusPill(
                        label = periodLabel,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                draft.warnings.forEach { warning ->
                    val labelRes = warning.toStringRes()
                    val container = if (warning.isBlocking) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        if (isDark) WarningBgDark else WarningBgLight
                    }
                    val content = if (warning.isBlocking) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        if (isDark) WarningFgDark else WarningFgLight
                    }
                    Surface(
                        shape = CircleShape,
                        color = container,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = content,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = content,
                            )
                        }
                    }
                }
            }

            if (draft.rawText.isNotBlank()) {
                TextButton(
                    onClick = { showRaw = !showRaw },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.ocr_raw_text_toggle),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                AnimatedVisibility(visible = showRaw) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = draft.rawText,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun OcrDraftWarning.toStringRes(): Int = when (this) {
    OcrDraftWarning.MISSING_SUBJECT -> R.string.ocr_warn_missing_subject
    OcrDraftWarning.MISSING_WEEKDAY -> R.string.ocr_warn_missing_weekday
    OcrDraftWarning.MISSING_TIME -> R.string.ocr_warn_missing_time
    OcrDraftWarning.INVALID_TIME_ORDER -> R.string.ocr_warn_invalid_time
    OcrDraftWarning.MISSING_CAMPUS -> R.string.ocr_warn_missing_campus
    OcrDraftWarning.MISSING_ROOM -> R.string.ocr_warn_missing_room
    OcrDraftWarning.UNCERTAIN_WEEKDAY -> R.string.ocr_warn_uncertain_weekday
    OcrDraftWarning.UNCERTAIN_WEEK_RULE -> R.string.ocr_warn_uncertain_week_rule
    OcrDraftWarning.UNVERIFIED_PERIOD_TABLE -> R.string.ocr_warn_unverified_period
    OcrDraftWarning.OVERLAPS_EXISTING -> R.string.ocr_warn_overlap_existing
    OcrDraftWarning.OVERLAPS_IN_DRAFT -> R.string.ocr_warn_overlap_draft
}
