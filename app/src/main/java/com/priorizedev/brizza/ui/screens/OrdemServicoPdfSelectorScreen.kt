package com.priorizedev.brizza.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.OrdemServico
import com.priorizedev.brizza.data.model.Tecnico
import com.priorizedev.brizza.util.OrdemServicoPdfGenerator
import com.priorizedev.brizza.util.OrdemServicoPdfTemplate
import com.priorizedev.brizza.util.ReportUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.absoluteValue

private const val PREF_LAST_OS_PDF_TEMPLATE = "last_os_pdf_template"
private const val PREF_OS_PDF_INCLUDE_SIGNATURES = "os_pdf_include_signatures"
private const val PREF_OS_PDF_INCLUDE_LOGO = "os_pdf_include_logo"

@Composable
fun OrdemServicoPdfDesignScreen(
    os: OrdemServico,
    cliente: Cliente,
    tecnico: Tecnico?,
    equipamento: Equipamento?,
    ambiente: Ambiente?,
    companyName: String,
    companyCnpj: String,
    companyPhone: String,
    companyEmail: String,
    companySlogan: String,
    companyLogoUrl: String = "",
    companyLogoLocalPath: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val prefs = remember(context) {
        context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
    }

    val templates = remember { OrdemServicoPdfTemplate.entries }
    val initialIndex = remember {
        val saved = OrdemServicoPdfTemplate.fromId(prefs.getString(PREF_LAST_OS_PDF_TEMPLATE, null))
        templates.indexOf(saved).coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { templates.size })
    val selectedTemplate = templates[pagerState.currentPage]

    val hasCompanyLogo = remember(companyLogoUrl, companyLogoLocalPath) {
        val localOk = companyLogoLocalPath.isNotBlank() &&
            File(companyLogoLocalPath).let { it.exists() && it.length() > 0L }
        localOk || companyLogoUrl.isNotBlank()
    }

    var includeSignatures by remember {
        mutableStateOf(prefs.getBoolean(PREF_OS_PDF_INCLUDE_SIGNATURES, true))
    }
    var includeLogo by remember {
        mutableStateOf(prefs.getBoolean(PREF_OS_PDF_INCLUDE_LOGO, true))
    }
    val effectiveIncludeLogo = includeLogo && hasCompanyLogo

    var isGenerating by remember { mutableStateOf(false) }
    var zoomedTemplate by remember { mutableStateOf<OrdemServicoPdfTemplate?>(null) }
    var zoomedBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var isLoadingZoom by remember { mutableStateOf(false) }

    val previewBitmaps = remember(
        os.id,
        os.status,
        os.prioridade,
        os.diagnosticoTecnico,
        os.pecasTrocadas,
        os.valorServico,
        os.assinaturaDigital,
        os.assinaturaClienteNome,
        companyName,
        includeSignatures,
        effectiveIncludeLogo,
        companyLogoUrl,
        companyLogoLocalPath
    ) {
        mutableStateMapOf<OrdemServicoPdfTemplate, ImageBitmap>()
    }

    LaunchedEffect(
        pagerState.currentPage,
        os.id,
        os.status,
        os.diagnosticoTecnico,
        os.pecasTrocadas,
        os.valorServico,
        os.assinaturaDigital,
        companyName,
        includeSignatures,
        effectiveIncludeLogo,
        companyLogoUrl,
        companyLogoLocalPath
    ) {
        val currentIdx = pagerState.currentPage
        val prioritized = buildList {
            add(templates[currentIdx])
            if (currentIdx + 1 < templates.size) add(templates[currentIdx + 1])
            if (currentIdx - 1 >= 0) add(templates[currentIdx - 1])
            templates.forEach { if (!contains(it)) add(it) }
        }
        for (tpl in prioritized) {
            if (previewBitmaps.containsKey(tpl)) continue
            val bmp = withContext(Dispatchers.IO) {
                OrdemServicoPdfGenerator.renderPreviewBitmap(
                    context = context,
                    os = os,
                    cliente = cliente,
                    tecnico = tecnico,
                    equipamento = equipamento,
                    ambiente = ambiente,
                    template = tpl,
                    includeSignatures = includeSignatures,
                    includeLogo = effectiveIncludeLogo,
                    companyNameOverride = companyName,
                    companyCnpjOverride = companyCnpj,
                    companyPhoneOverride = companyPhone,
                    companyEmailOverride = companyEmail,
                    companySloganOverride = companySlogan,
                    companyLogoUrlOverride = companyLogoUrl,
                    companyLogoLocalPathOverride = companyLogoLocalPath,
                    targetWidthPx = 680
                )?.asImageBitmap()
            }
            if (bmp != null) {
                previewBitmaps[tpl] = bmp
            }
        }
    }

    LaunchedEffect(zoomedTemplate, includeSignatures, effectiveIncludeLogo) {
        val tpl = zoomedTemplate ?: return@LaunchedEffect
        isLoadingZoom = true
        zoomedBitmap = previewBitmaps[tpl]
        val hiRes = withContext(Dispatchers.IO) {
            OrdemServicoPdfGenerator.renderPreviewBitmap(
                context = context,
                os = os,
                cliente = cliente,
                tecnico = tecnico,
                equipamento = equipamento,
                ambiente = ambiente,
                template = tpl,
                includeSignatures = includeSignatures,
                includeLogo = effectiveIncludeLogo,
                companyNameOverride = companyName,
                companyCnpjOverride = companyCnpj,
                companyPhoneOverride = companyPhone,
                companyEmailOverride = companyEmail,
                companySloganOverride = companySlogan,
                companyLogoUrlOverride = companyLogoUrl,
                companyLogoLocalPathOverride = companyLogoLocalPath,
                targetWidthPx = 1190
            )?.asImageBitmap()
        }
        if (hiRes != null) zoomedBitmap = hiRes
        isLoadingZoom = false
    }

    BackHandler(enabled = !isGenerating) {
        if (zoomedTemplate != null) {
            zoomedTemplate = null
        } else {
            onDismiss()
        }
    }

    val screenBg = if (isDark) Color(0xFF0B0F19) else Color(0xFFF3F6FA)
    val surfaceBg = if (isDark) Color(0xFF131B2C) else Color.White
    val borderCol = if (isDark) Color(0xFF23304A) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = MaterialTheme.colorScheme.primary

    Scaffold(
        containerColor = screenBg,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Gerar PDF",
                subtitle = "Escolha do modelo da O.S.",
                applyStatusBarPadding = true,
                backButtonTestTag = "os_pdf_design_back_button",
                onBackClick = { if (!isGenerating) onDismiss() }
            )
        },
        bottomBar = {
            Surface(
                color = surfaceBg,
                shadowElevation = 0.dp,
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = {
                            if (isGenerating) return@Button
                            isGenerating = true
                            prefs.edit()
                                .putString(PREF_LAST_OS_PDF_TEMPLATE, selectedTemplate.id)
                                .putBoolean(PREF_OS_PDF_INCLUDE_SIGNATURES, includeSignatures)
                                .putBoolean(PREF_OS_PDF_INCLUDE_LOGO, includeLogo)
                                .apply()
                            coroutineScope.launch {
                                val file = withContext(Dispatchers.IO) {
                                    OrdemServicoPdfGenerator.generate(
                                        context = context,
                                        os = os,
                                        cliente = cliente,
                                        tecnico = tecnico,
                                        equipamento = equipamento,
                                        ambiente = ambiente,
                                        template = selectedTemplate,
                                        includeSignatures = includeSignatures,
                                        includeLogo = effectiveIncludeLogo,
                                        companyNameOverride = companyName,
                                        companyCnpjOverride = companyCnpj,
                                        companyPhoneOverride = companyPhone,
                                        companyEmailOverride = companyEmail,
                                        companySloganOverride = companySlogan,
                                        companyLogoUrlOverride = companyLogoUrl,
                                        companyLogoLocalPathOverride = companyLogoLocalPath
                                    )
                                }
                                isGenerating = false
                                if (file != null) {
                                    ReportUtils.sharePdf(context, file)
                                    onDismiss()
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Não foi possível gerar o PDF da O.S. Tente novamente.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        enabled = !isGenerating,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("os_pdf_design_generate_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentBlue,
                            contentColor = Color.White
                        )
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.4.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Gerando PDF...",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Gerar e Compartilhar PDF",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // Coverflow Carousel of OS PDF Templates
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(352.dp),
                contentAlignment = Alignment.Center
            ) {
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 70.dp),
                    pageSpacing = 12.dp,
                    beyondViewportPageCount = 2,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val tpl = templates[page]
                    val pageOffset = (
                        (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        ).absoluteValue.coerceIn(0f, 1f)
                    val scale = lerp(0.84f, 1f, 1f - pageOffset)
                    val alpha = lerp(0.68f, 1f, 1f - pageOffset)
                    val isSelected = page == pagerState.currentPage
                    val bitmap = previewBitmaps[tpl]

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                this.alpha = alpha
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight(0.95f)
                                .aspectRatio(595f / 842f)
                                .shadow(
                                    elevation = if (isSelected) 16.dp else 6.dp,
                                    shape = RoundedCornerShape(14.dp),
                                    ambientColor = Color.Black.copy(alpha = 0.22f),
                                    spotColor = if (isSelected) accentBlue.copy(alpha = 0.30f) else Color.Black.copy(alpha = 0.2f)
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .border(
                                    width = if (isSelected) 2.2.dp else 1.dp,
                                    color = if (isSelected) accentBlue else Color(0xFFCBD5E1),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    if (isSelected) {
                                        zoomedTemplate = tpl
                                    } else {
                                        coroutineScope.launch { pagerState.animateScrollToPage(page) }
                                    }
                                }
                                .testTag("os_pdf_template_card_${tpl.id}")
                        ) {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = "Prévia do modelo ${tpl.title}",
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0xFFF8FAFC)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(26.dp),
                                            color = accentBlue,
                                            strokeWidth = 2.6.dp
                                        )
                                        Text(
                                            text = "Renderizando...",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFF64748B)
                                        )
                                    }
                                }
                            }

                            if (isSelected && bitmap != null) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp),
                                    shape = CircleShape,
                                    color = Color(0xFF0F172A).copy(alpha = 0.78f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ZoomIn,
                                            contentDescription = "Ampliar prévia",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Ampliar",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Left Arrow
                if (pagerState.currentPage > 0) {
                    Surface(
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 10.dp)
                            .size(40.dp)
                            .testTag("os_pdf_prev_model_button"),
                        shape = CircleShape,
                        color = surfaceBg.copy(alpha = 0.94f),
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, borderCol)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Modelo anterior",
                                tint = textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Right Arrow
                if (pagerState.currentPage < templates.lastIndex) {
                    Surface(
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(
                                    (pagerState.currentPage + 1).coerceAtMost(templates.lastIndex)
                                )
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 10.dp)
                            .size(40.dp)
                            .testTag("os_pdf_next_model_button"),
                        shape = CircleShape,
                        color = surfaceBg.copy(alpha = 0.94f),
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, borderCol)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Próximo modelo",
                                tint = textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Page indicator pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                templates.forEachIndexed { idx, _ ->
                    val isCur = idx == pagerState.currentPage
                    val pillW by animateDpAsState(
                        targetValue = if (isCur) 22.dp else 7.dp,
                        animationSpec = tween(220),
                        label = "osPdfDotWidth"
                    )
                    val pillCol by animateColorAsState(
                        targetValue = if (isCur) accentBlue else textSecondary.copy(alpha = 0.35f),
                        animationSpec = tween(220),
                        label = "osPdfDotColor"
                    )
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(pillW)
                            .clip(CircleShape)
                            .background(pillCol)
                            .clickable {
                                coroutineScope.launch { pagerState.animateScrollToPage(idx) }
                            }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Selected template title, badge & description
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = selectedTemplate.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = textPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentBlue.copy(alpha = if (isDark) 0.22f else 0.12f)
                    ) {
                        Text(
                            text = selectedTemplate.badge,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentBlue,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = selectedTemplate.description,
                    fontSize = 12.5.sp,
                    color = textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Toggle options: Signatures + Company Logo
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OsPdfOptionToggleCard(
                    title = "Incluir assinaturas",
                    subtitle = if (includeSignatures) {
                        "Exibe assinatura digital e campos de aceite no rodapé do PDF"
                    } else {
                        "Sem área de assinaturas para um documento mais compacto"
                    },
                    checked = includeSignatures,
                    enabled = true,
                    surfaceBg = surfaceBg,
                    borderCol = borderCol,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    accentColor = accentBlue,
                    testTag = "os_pdf_toggle_signatures",
                    onCheckedChange = { checked ->
                        includeSignatures = checked
                        prefs.edit().putBoolean(PREF_OS_PDF_INCLUDE_SIGNATURES, checked).apply()
                    }
                )

                OsPdfOptionToggleCard(
                    title = "Inserir logo da empresa",
                    subtitle = when {
                        !hasCompanyLogo -> "Cadastre a logo em Dados da Empresa para exibir no cabeçalho"
                        includeLogo -> "Exibe a logo da sua empresa no topo do documento"
                        else -> "Cabeçalho sem logo (apenas nome e dados da empresa)"
                    },
                    checked = effectiveIncludeLogo,
                    enabled = hasCompanyLogo,
                    surfaceBg = surfaceBg,
                    borderCol = borderCol,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    accentColor = accentBlue,
                    testTag = "os_pdf_toggle_logo",
                    onCheckedChange = { checked ->
                        includeLogo = checked
                        prefs.edit().putBoolean(PREF_OS_PDF_INCLUDE_LOGO, checked).apply()
                    }
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
        }
    }

    // Full-screen Hi-Res Zoom Preview Dialog
    if (zoomedTemplate != null) {
        Dialog(
            onDismissRequest = { zoomedTemplate = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xE6080D18))
                    .clickable { zoomedTemplate = null },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = zoomedTemplate?.title.orEmpty(),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Prévia fiel em formato A4",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                        IconButton(
                            onClick = { zoomedTemplate = null },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Fechar prévia",
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = zoomedBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = "Prévia ampliada do PDF",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                        if (isLoadingZoom) {
                            CircularProgressIndicator(color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OsPdfOptionToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    surfaceBg: Color,
    borderCol: Color,
    textPrimary: Color,
    textSecondary: Color,
    accentColor: Color,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = surfaceBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (checked && enabled) accentColor.copy(alpha = 0.42f) else borderCol
        ),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.65f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = textSecondary,
                    lineHeight = 16.sp
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = if (enabled) onCheckedChange else null,
                enabled = enabled
            )
        }
    }
}
