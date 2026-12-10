package com.priorizedev.brizza.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.priorizedev.brizza.data.api.SupabaseSyncClient
import java.io.File

private sealed class PhotoPickTarget {
    data object AddNext : PhotoPickTarget()
    data class ReplaceSlot(val slotIndex: Int) : PhotoPickTarget()
}

private const val MAX_EQUIPAMENTO_FOTOS = 4

@Composable
fun EtiquetasEquipamentoFormCard(
    fotos: List<String>,
    onFotosChanged: (List<String>) -> Unit,
    isPremium: Boolean = true,
    onPremiumRequired: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDarkTheme = false
    val inputBorderColor = if (isDarkTheme) Color(0xFF243249) else Color(0xFFE2E8F0)
    val inputBorderWidth = if (isDarkTheme) 0.75.dp else 1.dp

    val attachedCount = remember(fotos) {
        fotos.count { it.isNotBlank() }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            inputBorderWidth,
            if (isDarkTheme) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "FOTOS DO EQUIPAMENTO",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "Anexa as fotos do equipamento e das suas etiquetas para consulta técnica",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp
            )

            if (attachedCount > 0) {
                Text(
                    text = "$attachedCount foto(s) anexada(s)",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            EtiquetasEquipamentoSlotsRow(
                fotos = fotos,
                onFotosChanged = onFotosChanged,
                isPremium = isPremium,
                onPremiumRequired = onPremiumRequired
            )
        }
    }
}

@Composable
fun EtiquetasEquipamentoSlotsRow(
    fotos: List<String>,
    onFotosChanged: (List<String>) -> Unit,
    isPremium: Boolean = true,
    onPremiumRequired: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingTarget by remember { mutableStateOf<PhotoPickTarget?>(null) }
    var showSourceDialogFor by remember { mutableStateOf<PhotoPickTarget?>(null) }
    var cameraTempUri by remember { mutableStateOf<Uri?>(null) }
    var viewerState by remember { mutableStateOf<Pair<Int, String>?>(null) }

    fun requestPhotoPick(target: PhotoPickTarget) {
        if (!isPremium) {
            onPremiumRequired()
        } else {
            showSourceDialogFor = target
        }
    }

    val orderedPhotos = remember(fotos) {
        fotos.filter { it.isNotBlank() }.take(MAX_EQUIPAMENTO_FOTOS)
    }
    val currentOrderedPhotos by rememberUpdatedState(orderedPhotos)
    val currentOnFotosChanged by rememberUpdatedState(onFotosChanged)

    fun handleSelectedUris(target: PhotoPickTarget, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val current = currentOrderedPhotos
        val updated = when (target) {
            is PhotoPickTarget.AddNext -> {
                val remaining = (MAX_EQUIPAMENTO_FOTOS - current.size).coerceAtLeast(0)
                if (remaining <= 0) {
                    current
                } else {
                    val selected = uris.take(remaining)
                    val newPaths = selected.map { uri ->
                        SupabaseSyncClient.copyUriToLocalCache(context, uri.toString())
                    }
                    (current + newPaths).take(MAX_EQUIPAMENTO_FOTOS)
                }
            }
            is PhotoPickTarget.ReplaceSlot -> {
                val localPath = SupabaseSyncClient.copyUriToLocalCache(context, uris.first().toString())
                current.mapIndexed { idx, existing ->
                    if (idx == target.slotIndex) localPath else existing
                }
            }
        }
        currentOnFotosChanged(updated)
    }

    fun removeSlot(slotIndex: Int) {
        currentOnFotosChanged(currentOrderedPhotos.filterIndexed { idx, _ -> idx != slotIndex })
    }

    val singleGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val target = pendingTarget
        pendingTarget = null
        if (uri != null && target != null) {
            handleSelectedUris(target, listOf(uri))
        }
    }

    val multiGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MAX_EQUIPAMENTO_FOTOS)
    ) { uris: List<Uri> ->
        val target = pendingTarget
        pendingTarget = null
        if (uris.isNotEmpty() && target != null) {
            handleSelectedUris(target, uris)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val target = pendingTarget
        val uri = cameraTempUri
        pendingTarget = null
        if (success && uri != null && target != null) {
            handleSelectedUris(target, listOf(uri))
        }
    }

    fun startCameraForTarget(target: PhotoPickTarget) {
        try {
            val file = File(
                context.cacheDir,
                "equipamento_foto_${System.currentTimeMillis()}.jpg"
            )
            if (file.exists()) file.delete()
            file.createNewFile()
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            cameraTempUri = uri
            pendingTarget = target
            takePictureLauncher.launch(uri)
        } catch (t: Throwable) {
            pendingTarget = null
            Toast.makeText(context, "Erro ao abrir câmera: ${t.message}", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingTarget
        if (granted && target != null) {
            startCameraForTarget(target)
        } else {
            pendingTarget = null
            Toast.makeText(
                context,
                "Permissão da câmera necessária para fotografar o equipamento.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun launchCamera(target: PhotoPickTarget) {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            startCameraForTarget(target)
        } else {
            pendingTarget = target
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchGallery(target: PhotoPickTarget) {
        when (target) {
            is PhotoPickTarget.ReplaceSlot -> {
                pendingTarget = target
                singleGalleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
            is PhotoPickTarget.AddNext -> {
                val remaining = (MAX_EQUIPAMENTO_FOTOS - currentOrderedPhotos.size).coerceAtLeast(0)
                if (remaining <= 0) return
                pendingTarget = target
                if (remaining == 1) {
                    singleGalleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                } else {
                    multiGalleryLauncher.launch(
                        PickVisualMediaRequest(
                            mediaType = ActivityResultContracts.PickVisualMedia.ImageOnly,
                            maxItems = remaining
                        )
                    )
                }
            }
        }
    }

    showSourceDialogFor?.let { target ->
        AlertDialog(
            onDismissRequest = { showSourceDialogFor = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.AddPhotoAlternate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Foto do Equipamento",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Escolha como deseja anexar a foto:",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            showSourceDialogFor = null
                            launchCamera(target)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("etiqueta_source_camera_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tirar Foto com a Câmera", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            showSourceDialogFor = null
                            launchGallery(target)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("etiqueta_source_gallery_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Escolher da Galeria", fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showSourceDialogFor = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancelar")
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    viewerState?.let { (slotIndex, path) ->
        EtiquetaFullscreenViewerDialog(
            title = "Foto ${slotIndex + 1}",
            imageModel = path,
            onDismiss = { viewerState = null },
            onReplace = {
                viewerState = null
                requestPhotoPick(PhotoPickTarget.ReplaceSlot(slotIndex))
            },
            onRemove = {
                viewerState = null
                removeSlot(slotIndex)
            }
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        orderedPhotos.forEachIndexed { displayIndex, uri ->
            CompactEquipamentoPhotoFormCard(
                label = "${displayIndex + 1}",
                uri = uri,
                modifier = Modifier.testTag("equipamento_foto_slot_$displayIndex"),
                removeTestTag = "remove_equipamento_foto_button_$displayIndex",
                onAdd = { requestPhotoPick(PhotoPickTarget.ReplaceSlot(displayIndex)) },
                onClick = { viewerState = displayIndex to uri },
                onRemove = { removeSlot(displayIndex) }
            )
        }

        if (orderedPhotos.size < MAX_EQUIPAMENTO_FOTOS) {
            CompactEquipamentoPhotoFormCard(
                label = "+ Foto",
                uri = "",
                modifier = Modifier.testTag("equipamento_add_foto_slot"),
                removeTestTag = "",
                onAdd = { requestPhotoPick(PhotoPickTarget.AddNext) },
                onClick = { requestPhotoPick(PhotoPickTarget.AddNext) },
                onRemove = {}
            )
        }
    }
}

@Composable
private fun CompactEquipamentoPhotoFormCard(
    label: String,
    uri: String,
    removeTestTag: String,
    onAdd: () -> Unit,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val model: Any = remember(uri) {
        if (uri.startsWith("/")) File(uri) else uri
    }

    Card(
        modifier = modifier
            .width(72.dp)
            .height(94.dp)
            .border(
                width = 1.dp,
                color = if (uri.isNotEmpty()) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(10.dp)
            )
            .clip(RoundedCornerShape(10.dp))
            .clickable {
                if (uri.isNotEmpty()) onClick() else onAdd()
            },
        colors = CardDefaults.cardColors(
            containerColor = if (uri.isNotEmpty()) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (uri.isNotEmpty()) {
                AsyncImage(
                    model = model,
                    contentDescription = "Foto $label",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 10.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            lineHeightStyle = LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.Both
                            )
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.7f))
                        .clickable { onRemove() }
                        .let { if (removeTestTag.isNotEmpty()) it.testTag(removeTestTag) else it },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remover Foto $label",
                        tint = Color.White,
                        modifier = Modifier.size(9.dp)
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddAPhoto,
                        contentDescription = "Adicionar foto do equipamento",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = label,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun EquipamentoDetalhesSectionCard(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onToggle() }
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Recolher" else "Expandir",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun EquipamentoDetalhesFotosCard(
    fotos: List<String>,
    onViewPhoto: (label: String, uri: String) -> Unit,
    onAddFotosClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var fotosExpanded by remember { mutableStateOf(false) }
    val attachedFotos = remember(fotos) {
        fotos.filter { it.isNotBlank() }
            .take(MAX_EQUIPAMENTO_FOTOS)
            .mapIndexed { index, uri -> "Foto ${index + 1}" to uri }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { fotosExpanded = !fotosExpanded }
                    .padding(horizontal = 2.dp)
                    .testTag("equipamento_fotos_header"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "FOTOS DO EQUIPAMENTO",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (attachedFotos.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${attachedFotos.size}/$MAX_EQUIPAMENTO_FOTOS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (fotosExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (fotosExpanded) "Recolher" else "Expandir",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = fotosExpanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (attachedFotos.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Adicione fotos do equipamento e de suas etiquetas.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (onAddFotosClick != null) {
                            FilledTonalButton(
                                onClick = onAddFotosClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("add_equipamento_fotos_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Adicionar fotos",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            attachedFotos.forEachIndexed { index, (label, uri) ->
                                EquipamentoDetailPhotoThumb(
                                    badgeNumber = "${index + 1}",
                                    contentLabel = label,
                                    uri = uri,
                                    onClick = { onViewPhoto(label, uri) },
                                    onAddClick = { onAddFotosClick?.invoke() }
                                )
                            }

                            if (onAddFotosClick != null && attachedFotos.size < MAX_EQUIPAMENTO_FOTOS) {
                                EquipamentoDetailPhotoThumb(
                                    badgeNumber = "+ Foto",
                                    contentLabel = "Adicionar foto",
                                    uri = "",
                                    onClick = {},
                                    onAddClick = onAddFotosClick
                                )
                            }
                        }

                        if (onAddFotosClick != null && attachedFotos.size < MAX_EQUIPAMENTO_FOTOS) {
                            FilledTonalButton(
                                onClick = onAddFotosClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("add_more_equipamento_fotos_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Adicionar mais fotos",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EquipamentoDetailPhotoThumb(
    badgeNumber: String,
    contentLabel: String,
    uri: String,
    onClick: () -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dataModel: Any = remember(uri) {
        if (uri.startsWith("/")) File(uri) else uri
    }

    Card(
        modifier = modifier
            .width(72.dp)
            .height(94.dp)
            .border(
                1.dp,
                if (uri.isNotEmpty()) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                RoundedCornerShape(10.dp)
            )
            .clip(RoundedCornerShape(10.dp))
            .clickable {
                if (uri.isNotEmpty()) onClick() else onAddClick()
            },
        colors = CardDefaults.cardColors(
            containerColor = if (uri.isNotEmpty()) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (uri.isNotEmpty()) {
                if (uri.startsWith("sim_")) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF0189FB), Color(0xFF003D70))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(2.dp)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Text(badgeNumber, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("Simulada", color = Color.White.copy(alpha = 0.8f), fontSize = 8.sp)
                        }
                    }
                } else {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(dataModel)
                            .size(200, 200)
                            .crossfade(true)
                            .build(),
                        contentDescription = contentLabel,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        loading = {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeNumber,
                        color = Color.White,
                        fontSize = 10.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            lineHeightStyle = LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.Both
                            )
                        )
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = contentLabel,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = badgeNumber,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        lineHeight = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
fun EtiquetaFullscreenViewerDialog(
    title: String,
    imageModel: String,
    onDismiss: () -> Unit,
    onReplace: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null
) {
    val model: Any = remember(imageModel) {
        if (imageModel.startsWith("/")) File(imageModel) else imageModel
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AsyncImage(
                model = model,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 64.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .testTag("close_etiqueta_viewer_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fechar visualização",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (onReplace != null || onRemove != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                        .align(Alignment.BottomCenter),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (onReplace != null) {
                        Button(
                            onClick = onReplace,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Trocar Foto", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (onRemove != null) {
                        OutlinedButton(
                            onClick = onRemove,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFEF4444)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFFFCA5A5),
                                containerColor = Color.Black.copy(alpha = 0.55f)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Remover", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
