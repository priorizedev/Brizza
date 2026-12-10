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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.KeyboardArrowDown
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
import com.priorizedev.brizza.data.model.DEFAULT_ORCAMENTO_DOCUMENT_TITLE
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.ORCAMENTO_DOCUMENT_TITLE_OPTIONS
import com.priorizedev.brizza.data.model.Orcamento
import com.priorizedev.brizza.util.OrcamentoPdfGenerator
import com.priorizedev.brizza.util.OrcamentoPdfTemplate
import com.priorizedev.brizza.util.ReportUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.absoluteValue

private const val PREF_LAST_ORC_PDF_TEMPLATE = "last_orcamento_pdf_template"
private const val PREF_ORC_PDF_INCLUDE_SIGNATURES = "orcamento_pdf_include_signatures"
private const val PREF_ORC_PDF_INCLUDE_LOGO = "orcamento_pdf_include_logo"

/**
 * Tela inteira de seleção de modelo visual de Proposta Comercial (PDF) seguindo o design
 * padrão do aplicativo (HeaderModel8ElegantBlueGradient), sem container de fundo no seletor
 * e com opções ativas de incluir assinaturas e logo da empresa.
 */
@Composable
fun OrcamentoPdfDesignScreen(
    orcamento: Orcamento,
    cliente: Cliente,
    equipamento: Equipamento?,
    ambiente: Ambiente?,
    companyName: String,
    companyCnpj: String,
    companyPhone: String,
    companyEmail: String,
    companySlogan: String,
    companyLogoUrl: String = "",
    companyLogoLocalPath: String = "",
    companyBudgetTitle: String = DEFAULT_ORCAMENTO_DOCUMENT_TITLE,
    onBudgetTitleChange: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val prefs = remember(context) {
        context.getSharedPreferences("climagest_prefs", Context.MODE_PRIVATE)
    }

    val templates = remember { OrcamentoPdfTemplate.entries }
    val initialIndex = remember {
        val saved = OrcamentoPdfTemplate.fromId(prefs.getString(PREF_LAST_ORC_PDF_TEMPLATE, null))
        templates.indexOf(saved).coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { templates.size })
    val selectedTemplate = templates[pagerState.currentPage]

    val hasCompanyLogo = remember(companyLogoUrl, companyLogoLocalPath) {
        val localOk = companyLogoLocalPath.isNotBlank() && java.io.File(companyLogoLocalPath).let { it.exists() && it.length() > 0L }
        localOk || companyLogoUrl.isNotBlank()
    }
    var selectedBudgetTitle by remember(companyBudgetTitle) {
        mutableStateOf(companyBudgetTitle.trim().ifBlank { DEFAULT_ORCAMENTO_DOCUMENT_TITLE })
    }
    var showTitleMenu by remember { mutableStateOf(false) }
    var includeSignatures by remember {
        mutableStateOf(prefs.getBoolean(PREF_ORC_PDF_INCLUDE_SIGNATURES, true))
    }
    var includeLogo by remember {
        mutableStateOf(prefs.getBoolean(PREF_ORC_PDF_INCLUDE_LOGO, true))
    }
    val effectiveIncludeLogo = includeLogo && hasCompanyLogo
    var isGenerating by remember { mutableStateOf(false) }
    var zoomedTemplate by remember { mutableStateOf<OrcamentoPdfTemplate?>(null) }
    var zoomedBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var isLoadingZoom by remember { mutableStateOf(false) }

    // Cache das prévias reais (atualiza automaticamente ao alternar assinaturas, logo ou título)
    val previewBitmaps = remember(
        orcamento.id,
        orcamento.itensSerialized,
        orcamento.valorTotal,
        companyName,
        includeSignatures,
        effectiveIncludeLogo,
        companyLogoUrl,
        companyLogoLocalPath,
        selectedBudgetTitle
    ) {
        mutableStateMapOf<OrcamentoPdfTemplate, ImageBitmap>()
    }

    // Pré-renderiza o modelo atual primeiro e depois os vizinhos/restantes em background
    LaunchedEffect(
        pagerState.currentPage,
        orcamento.id,
        orcamento.itensSerialized,
        orcamento.valorTotal,
        companyName,
        includeSignatures,
        effectiveIncludeLogo,
        companyLogoUrl,
        companyLogoLocalPath,
        selectedBudgetTitle
    ) {
        val currentIdx = pagerState.currentPage
        val ordered = buildList {
            add(templates[currentIdx])
            if (currentIdx + 1 < templates.size) add(templates[currentIdx + 1])
            if (currentIdx - 1 >= 0) add(templates[currentIdx - 1])
            templates.forEach { if (!contains(it)) add(it) }
        }
        ordered.forEach { tpl ->
            if (!previewBitmaps.containsKey(tpl)) {
                val bmp = withContext(Dispatchers.IO) {
                    OrcamentoPdfGenerator.renderPreviewBitmap(
                        context = context,
                        orcamento = orcamento,
                        cliente = cliente,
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
                        documentTitleOverride = selectedBudgetTitle,
                        targetWidthPx = 680
                    )?.asImageBitmap()
                }
                if (bmp != null) {
                    previewBitmaps[tpl] = bmp
                }
            }
        }
    }

    // Renderização em alta resolução ao tocar para ampliar
    LaunchedEffect(zoomedTemplate, includeSignatures, effectiveIncludeLogo, selectedBudgetTitle) {
        val tpl = zoomedTemplate
        if (tpl == null) {
            zoomedBitmap = null
            isLoadingZoom = false
        } else {
            zoomedBitmap = previewBitmaps[tpl]
            isLoadingZoom = true
            val hiRes = withContext(Dispatchers.IO) {
                OrcamentoPdfGenerator.renderPreviewBitmap(
                    context = context,
                    orcamento = orcamento,
                    cliente = cliente,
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
                    documentTitleOverride = selectedBudgetTitle,
                    targetWidthPx = 1190
                )?.asImageBitmap()
            }
            if (hiRes != null) zoomedBitmap = hiRes
            isLoadingZoom = false
        }
    }

    BackHandler(enabled = !isGenerating) {
        if (zoomedTemplate != null) {
            zoomedTemplate = null
        } else {
            onDismiss()
        }
    }

    val pageBg = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF8FAFC)
    val cardBg = if (isDark) MaterialTheme.colorScheme.surface else Color.White
    val cardBorder = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
    val titleColor = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val mutedColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val primary = MaterialTheme.colorScheme.primary

    fun generateAndShare(tpl: OrcamentoPdfTemplate) {
        if (isGenerating) return
        isGenerating = true
        val normalizedTitle = selectedBudgetTitle.trim().ifBlank { DEFAULT_ORCAMENTO_DOCUMENT_TITLE }
        prefs.edit()
            .putString(PREF_LAST_ORC_PDF_TEMPLATE, tpl.id)
            .putBoolean(PREF_ORC_PDF_INCLUDE_SIGNATURES, includeSignatures)
            .putBoolean(PREF_ORC_PDF_INCLUDE_LOGO, includeLogo)
            .putString("company_budget_title", normalizedTitle)
            .apply()
        coroutineScope.launch {
            val file = withContext(Dispatchers.IO) {
                OrcamentoPdfGenerator.generate(
                    context = context,
                    orcamento = orcamento,
                    cliente = cliente,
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
                    documentTitleOverride = normalizedTitle
                )
            }
            isGenerating = false
            if (file != null) {
                zoomedTemplate = null
                onDismiss()
                ReportUtils.sharePdf(context, file)
            } else {
                Toast.makeText(
                    context,
                    "Falha ao gerar PDF.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("orcamento_pdf_selector_screen"),
        containerColor = pageBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Gerar PDF",
                subtitle = "Escolha do modelo",
                applyStatusBarPadding = true,
                onBackClick = { if (!isGenerating) onDismiss() }
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = cardBg,
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(color = cardBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { generateAndShare(selectedTemplate) },
                            enabled = !isGenerating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("orcamento_pdf_selector_confirm"),
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primary,
                                contentColor = Color.White
                            )
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(19.dp),
                                    strokeWidth = 2.3.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Gerando PDF...",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Gerar e Compartilhar PDF",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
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
                .verticalScroll(rememberScrollState())
                .padding(top = 16.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Carrossel Coverflow diretamente sobre o fundo da página (sem container)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(332.dp),
                contentAlignment = Alignment.Center
            ) {
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 70.dp),
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxSize()
                ) { pageIndex ->
                    val template = templates[pageIndex]
                    val pageOffset = (
                        (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
                        ).absoluteValue.coerceIn(0f, 1f)
                    val scale = lerp(0.84f, 1f, 1f - pageOffset)
                    val cardAlpha = lerp(0.68f, 1f, 1f - pageOffset)
                    val isSelectedPage = pageIndex == pagerState.currentPage
                    val bmp = previewBitmaps[template]

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                alpha = cardAlpha
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(595f / 842f)
                                .shadow(
                                    elevation = if (isSelectedPage) 10.dp else 3.dp,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !isGenerating) {
                                    if (isSelectedPage) {
                                        zoomedTemplate = template
                                    } else {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(pageIndex)
                                        }
                                    }
                                }
                                .testTag("orcamento_pdf_model_${template.id}"),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(
                                width = if (isSelectedPage) 2.2.dp else 1.dp,
                                color = if (isSelectedPage) primary else if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
                            )
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = "Prévia do modelo ${template.title}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 2.4.dp,
                                            color = primary
                                        )
                                        Text(
                                            text = "Carregando...",
                                            fontSize = 11.sp,
                                            color = Color(0xFF64748B)
                                        )
                                    }
                                }

                                if (isSelectedPage && bmp != null) {
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp),
                                        shape = CircleShape,
                                        color = Color(0xFF0F172A).copy(alpha = 0.65f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ZoomIn,
                                            contentDescription = "Ampliar prévia",
                                            tint = Color.White,
                                            modifier = Modifier
                                                .padding(6.dp)
                                                .size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Botão seta esquerda (<)
                val canGoPrev = pagerState.currentPage > 0
                Surface(
                    onClick = {
                        if (canGoPrev) {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        }
                    },
                    enabled = canGoPrev && !isGenerating,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 14.dp)
                        .size(44.dp)
                        .alpha(if (canGoPrev) 1f else 0.35f)
                        .testTag("orcamento_pdf_prev_model"),
                    shape = CircleShape,
                    color = cardBg,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, cardBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Modelo anterior",
                            tint = primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Botão seta direita (>)
                val canGoNext = pagerState.currentPage < templates.lastIndex
                Surface(
                    onClick = {
                        if (canGoNext) {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    enabled = canGoNext && !isGenerating,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 14.dp)
                        .size(44.dp)
                        .alpha(if (canGoNext) 1f else 0.35f)
                        .testTag("orcamento_pdf_next_model"),
                    shape = CircleShape,
                    color = cardBg,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, cardBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Próximo modelo",
                            tint = primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Nome do modelo selecionado + badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 18.dp)
            ) {
                Text(
                    text = selectedTemplate.title,
                    fontSize = 18.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = titleColor
                )
                Surface(
                    color = primary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = selectedTemplate.badge,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = selectedTemplate.description,
                fontSize = 12.sp,
                color = mutedColor,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Indicadores de paginação em formato de pílula
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                templates.forEachIndexed { idx, _ ->
                    val isActive = idx == pagerState.currentPage
                    val dotWidth by animateDpAsState(
                        targetValue = if (isActive) 24.dp else 7.dp,
                        animationSpec = tween(220),
                        label = "pdf_dot_width"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (isActive) primary else if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1),
                        animationSpec = tween(220),
                        label = "pdf_dot_color"
                    )
                    Box(
                        modifier = Modifier
                            .width(dotWidth)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(dotColor)
                            .clickable {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(idx)
                                }
                            }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Toque no modelo selecionado para ampliar",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = mutedColor
            )

            Spacer(modifier = Modifier.height(18.dp))

            // ==================== OPÇÕES EXTRAS ABAIXO DO SELETOR ====================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Seletor do título do documento (salvo na empresa no Supabase)
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !isGenerating) { showTitleMenu = true }
                            .testTag("orcamento_pdf_title_selector"),
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Título do documento",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = mutedColor
                                )
                                Text(
                                    text = selectedBudgetTitle,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Escolher título do documento",
                                tint = mutedColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showTitleMenu,
                        onDismissRequest = { showTitleMenu = false },
                        containerColor = cardBg
                    ) {
                        ORCAMENTO_DOCUMENT_TITLE_OPTIONS.forEach { option ->
                            val isSelected = selectedBudgetTitle.equals(option, ignoreCase = true)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) primary else titleColor
                                    )
                                },
                                trailingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    showTitleMenu = false
                                    if (!isSelected) {
                                        selectedBudgetTitle = option
                                        onBudgetTitleChange(option)
                                    }
                                },
                                modifier = Modifier.testTag("orcamento_pdf_title_option_${option.lowercase(Locale.ROOT).replace(" ", "_")}")
                            )
                        }
                    }
                }

                PdfOptionToggleCard(
                    title = "Incluir assinaturas",
                    description = "Exibir campos de assinatura no rodapé do documento em PDF.",
                    checked = includeSignatures,
                    enabled = !isGenerating,
                    statusLabel = null,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor,
                    mutedColor = mutedColor,
                    onClick = {
                        val next = !includeSignatures
                        includeSignatures = next
                        prefs.edit().putBoolean(PREF_ORC_PDF_INCLUDE_SIGNATURES, next).apply()
                    },
                    modifier = Modifier.testTag("orcamento_pdf_option_assinaturas")
                )

                PdfOptionToggleCard(
                    title = "Inserir logo da empresa",
                    description = if (hasCompanyLogo) {
                        "Exibir a logomarca personalizada da sua empresa no cabeçalho do PDF."
                    } else {
                        "Nenhuma logo cadastrada. Adicione sua logomarca em Parâmetros > Empresa."
                    },
                    checked = effectiveIncludeLogo,
                    enabled = !isGenerating,
                    statusLabel = if (hasCompanyLogo) null else "Sem logo",
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor,
                    mutedColor = mutedColor,
                    onClick = {
                        if (!hasCompanyLogo) {
                            Toast.makeText(
                                context,
                                "Cadastre sua logomarca em Parâmetros > Empresa para habilitá-la nos PDFs.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            val next = !includeLogo
                            includeLogo = next
                            prefs.edit().putBoolean(PREF_ORC_PDF_INCLUDE_LOGO, next).apply()
                        }
                    },
                    modifier = Modifier.testTag("orcamento_pdf_option_logo")
                )
            }
        }
    }

    // ==================== MODAL DE AMPLIAÇÃO DA PRÉVIA ====================
    zoomedTemplate?.let { tpl ->
        Dialog(
            onDismissRequest = { zoomedTemplate = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xE60F172A))
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tpl.title,
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Pré-visualização — $selectedBudgetTitle #${orcamento.numeroOrcamento}",
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { zoomedTemplate = null },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .testTag("orcamento_pdf_zoom_close")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Fechar visualização ampliada",
                                tint = Color.White
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(595f / 842f),
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            shadowElevation = 12.dp
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = zoomedBitmap
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = "Prévia ampliada do modelo ${tpl.title}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                if (isLoadingZoom && bmp == null) {
                                    CircularProgressIndicator(color = primary)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { generateAndShare(tpl) },
                        enabled = !isGenerating,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("orcamento_pdf_zoom_generate"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isGenerating) "Gerando PDF..." else "Usar este modelo e gerar PDF",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfOptionToggleCard(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    statusLabel: String?,
    cardBg: Color,
    cardBorder: Color,
    titleColor: Color,
    mutedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primary = MaterialTheme.colorScheme.primary
    val activeBorder by animateColorAsState(
        targetValue = if (enabled && checked) primary.copy(alpha = 0.55f) else cardBorder,
        animationSpec = tween(180),
        label = "pdf_opt_border"
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.62f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) cardBg else cardBg.copy(alpha = 0.72f),
        border = BorderStroke(if (enabled && checked) 1.3.dp else 1.dp, activeBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (checked && enabled) primary else Color.Transparent)
                    .border(
                        width = if (checked && enabled) 0.dp else 1.6.dp,
                        color = if (checked && enabled) primary else if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                        shape = RoundedCornerShape(6.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (checked && enabled) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!statusLabel.isNullOrBlank()) {
                        Surface(
                            color = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = statusLabel.uppercase(Locale.ROOT),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = description,
                    fontSize = 12.sp,
                    color = mutedColor,
                    lineHeight = 16.sp
                )
            }
        }
    }
}
