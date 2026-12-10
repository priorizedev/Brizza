package com.priorizedev.brizza.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

private val ShowcaseCanvasBg = Color(0xFFF8FAFC)
private val ShowcaseBorder = Color(0xFFE2E8F0)
private val ShowcaseTextDark = Color(0xFF0F172A)
private val ShowcaseTextMuted = Color(0xFF64748B)
private val ShowcaseIceBlue = Color(0xFFEFF6FF)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeaderShowcaseSandboxScreen(
    isDark: Boolean = false,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var fullScreenPreviewModel by remember { mutableStateOf<Int?>(null) }

    // Interactive state for live preview inside cards
    var model2SelectedChip by remember { mutableStateOf("Todos") }
    var model3SearchQuery by remember { mutableStateOf("") }
    var model5Step by remember { mutableIntStateOf(2) }
    var model6Step by remember { mutableIntStateOf(2) }

    BackHandler {
        if (fullScreenPreviewModel != null) {
            fullScreenPreviewModel = null
        } else {
            onBack()
        }
    }

    if (fullScreenPreviewModel != null) {
        HeaderFullScreenPreviewDialog(
            modelIndex = fullScreenPreviewModel!!,
            onDismiss = { fullScreenPreviewModel = null }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Modelos de Cabeçalhos",
                applyStatusBarPadding = true,
                onBackClick = onBack,
                actions = {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = "SANDBOX",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            )
        },
        containerColor = if (isDark) Color(0xFF0B0F19) else ShowcaseCanvasBg
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = ShowcaseIceBlue,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Galeria de Cabeçalhos Modernos",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = ShowcaseTextDark
                            )
                            Text(
                                text = "8 propostas visuais isoladas no Sandbox. Toque em \"Tela cheia\" em qualquer modelo para vê-lo aplicado no topo com a barra de status combinando.",
                                fontSize = 12.sp,
                                color = ShowcaseTextMuted,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // MODELO 1
            item {
                HeaderShowcaseWrapper(
                    number = "01",
                    title = "Minimalista Clean com Pílulas",
                    subtitle = "Ideal para telas de formulário e detalhes. Fundo branco, botões arredondados sutis e eyebrow discreto.",
                    accentColor = MaterialTheme.colorScheme.primary,
                    onFullScreenClick = { fullScreenPreviewModel = 1 }
                ) {
                    HeaderModel1MinimalClean(
                        eyebrow = "GESTÃO TÉCNICA",
                        title = "Ordens de Serviço",
                        onActionClick = { label ->
                            Toast.makeText(context, "Modelo 1: $label", Toast.LENGTH_SHORT).show()
                        }
                    )
                    PreviewBodySnippet(isDarkSurface = false)
                }
            }

            // MODELO 2
            item {
                HeaderShowcaseWrapper(
                    number = "02",
                    title = "Gradiente Curvo com Chips de Filtro",
                    subtitle = "Forte identidade Brizza para telas principais (Clientes, OS). Gradiente azul, ícones translúcidos e filtros rápidos.",
                    accentColor = Color(0xFF0189FB),
                    onFullScreenClick = { fullScreenPreviewModel = 2 }
                ) {
                    HeaderModel2GradientCurved(
                        title = "Meus Clientes",
                        countBadge = "24 ativos",
                        selectedChip = model2SelectedChip,
                        onSelectChip = { model2SelectedChip = it },
                        onActionClick = { label ->
                            Toast.makeText(context, "Modelo 2: $label", Toast.LENGTH_SHORT).show()
                        }
                    )
                    PreviewBodySnippet(isDarkSurface = false)
                }
            }

            // MODELO 3
            item {
                HeaderShowcaseWrapper(
                    number = "03",
                    title = "Editorial SaaS com Busca Acoplada",
                    subtitle = "Título grande de alto impacto, subtítulo contextual e barra de pesquisa integrada ao bloco do cabeçalho.",
                    accentColor = Color(0xFF10B981),
                    onFullScreenClick = { fullScreenPreviewModel = 3 }
                ) {
                    HeaderModel3EditorialSearch(
                        title = "Equipamentos",
                        subtitle = "Controle de patrimônio e histórico técnico",
                        searchQuery = model3SearchQuery,
                        onSearchChange = { model3SearchQuery = it },
                        onAddClick = {
                            Toast.makeText(context, "Modelo 3: Novo item", Toast.LENGTH_SHORT).show()
                        }
                    )
                    PreviewBodySnippet(isDarkSurface = false)
                }
            }

            // MODELO 4
            item {
                HeaderShowcaseWrapper(
                    number = "04",
                    title = "Executivo Dark Slate",
                    subtitle = "Visual tecnológico de alto contraste com fundo grafite profundo, indicador de status ao vivo e acento azul elétrico.",
                    accentColor = Color(0xFF0F172A),
                    onFullScreenClick = { fullScreenPreviewModel = 4 }
                ) {
                    HeaderModel4DarkExecutive(
                        title = "Painel de Controle",
                        subtitle = "Ar Control Climatização",
                        statusText = "SINCRONIZADO",
                        onActionClick = { label ->
                            Toast.makeText(context, "Modelo 4: $label", Toast.LENGTH_SHORT).show()
                        }
                    )
                    PreviewBodySnippet(isDarkSurface = false)
                }
            }

            // MODELO 5
            item {
                HeaderShowcaseWrapper(
                    number = "05",
                    title = "Wizard Progressivo em Cápsulas",
                    subtitle = "Perfeito para fluxos em etapas (Orçamento, PMOC, Nova OS). Trilha segmentada em cápsulas e setas minimalistas.",
                    accentColor = Color(0xFF6366F1),
                    onFullScreenClick = { fullScreenPreviewModel = 5 }
                ) {
                    HeaderModel5SegmentedWizard(
                        title = "Novo PMOC",
                        docNumber = "PMOC-2026-4812",
                        currentStep = model5Step,
                        totalSteps = 4,
                        stepLabels = listOf("Cliente", "Rotinas", "Protocolos", "Assinatura"),
                        onPrevStep = { if (model5Step > 1) model5Step-- },
                        onNextStep = { if (model5Step < 4) model5Step++ }
                    )
                    PreviewBodySnippet(isDarkSurface = false)
                }
            }

            // MODELO 6
            item {
                HeaderShowcaseWrapper(
                    number = "06",
                    title = "Branco Light com Faixa Azul Degradê",
                    subtitle = "Cabeçalho claro com a barra azul degradê na base inferior e setas no estilo do Modelo 5. Barra de status sincronizada.",
                    accentColor = Color(0xFF0189FB),
                    onFullScreenClick = { fullScreenPreviewModel = 6 }
                ) {
                    HeaderModel6WhiteBottomGradient(
                        title = "Novo PMOC",
                        subtitle = "#PMOC-2026-4812 • Etapa $model6Step de 4",
                        canGoPrev = model6Step > 1,
                        canGoNext = model6Step < 4,
                        onPrevClick = { if (model6Step > 1) model6Step-- },
                        onNextClick = { if (model6Step < 4) model6Step++ }
                    )
                    PreviewBodySnippet(isDarkSurface = false)
                }
            }

            // MODELO 7
            item {
                HeaderShowcaseWrapper(
                    number = "07",
                    title = "Azul Claro Degradê (Sky Breeze)",
                    subtitle = "Cabeçalho leve em degradê azul glacial com botões translúcidos brancos, ótimo contraste e acabamento suave na base.",
                    accentColor = Color(0xFF0284C7),
                    onFullScreenClick = { fullScreenPreviewModel = 7 }
                ) {
                    HeaderModel7LightBlueGradient(
                        title = "Central de Atendimento",
                        subtitle = "Suporte técnico e canais Brizza",
                        badgeText = "ONLINE",
                        onActionClick = { label ->
                            Toast.makeText(context, "Modelo 7: $label", Toast.LENGTH_SHORT).show()
                        }
                    )
                    PreviewBodySnippet(isDarkSurface = false)
                }
            }

            // MODELO 8
            item {
                HeaderShowcaseWrapper(
                    number = "08",
                    title = "Azul Degradê Moderno & Elegante",
                    subtitle = "Mesmo porte compacto do Modelo 6, com degradê azul moderno, botões translúcidos e faixa azul degradê na base.",
                    accentColor = Color(0xFF0B4CC4),
                    onFullScreenClick = { fullScreenPreviewModel = 8 }
                ) {
                    HeaderModel8ElegantBlueGradient(
                        title = "Central de Documentos",
                        subtitle = "Laudos técnicos, orçamentos e histórico",
                        onActionClick = { label ->
                            Toast.makeText(context, "Modelo 8: $label", Toast.LENGTH_SHORT).show()
                        }
                    )
                    PreviewBodySnippet(isDarkSurface = false)
                }
            }
        }
    }
}

@Composable
private fun HeaderShowcaseWrapper(
    number: String,
    title: String,
    subtitle: String,
    accentColor: Color,
    onFullScreenClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = accentColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "MODELO $number",
                        color = accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = ShowcaseTextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onFullScreenClick)
                    .testTag("preview_fullscreen_model_$number"),
                color = Color.White,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ShowcaseBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Fullscreen,
                        contentDescription = "Visualizar em tela cheia",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Tela cheia",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Text(
            text = subtitle,
            fontSize = 12.sp,
            color = ShowcaseTextMuted,
            lineHeight = 16.sp
        )

        // Simulated Phone Container Frame
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFF1F5F9),
            border = BorderStroke(1.5.dp, Color(0xFFCBD5E1)),
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun PreviewBodySnippet(isDarkSurface: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(2) { idx ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = if (isDarkSurface) Color(0xFF1E293B) else Color.White,
                border = BorderStroke(1.dp, if (isDarkSurface) Color(0xFF334155) else ShowcaseBorder)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ShowcaseIceBlue)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (idx == 0) 0.58f else 0.44f)
                                .height(9.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFCBD5E1))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.32f)
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFE2E8F0))
                        )
                    }
                }
            }
        }
    }
}

/* ============================================================================
 * MODELO 1: Minimalista Clean com Pílulas
 * ============================================================================ */
@Composable
fun HeaderModel1MinimalClean(
    eyebrow: String,
    title: String,
    onBackClick: (() -> Unit)? = null,
    onActionClick: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (onBackClick != null) onBackClick() else onActionClick("Voltar")
                            },
                        color = Color(0xFFF1F5F9),
                        shape = CircleShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar",
                                tint = ShowcaseTextDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = eyebrow,
                            style = TextStyle(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = MaterialTheme.colorScheme.primary,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            )
                        )
                        Text(
                            text = title,
                            style = TextStyle(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ShowcaseTextDark,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable { onActionClick("Filtrar") },
                        color = ShowcaseCanvasBg,
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.dp, ShowcaseBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Filtrar",
                                tint = ShowcaseTextDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable { onActionClick("Adicionar") },
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(11.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Adicionar",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = ShowcaseBorder)
        }
    }
}

/* ============================================================================
 * MODELO 2: Gradiente Curvo com Chips de Filtro
 * ============================================================================ */
@Composable
fun HeaderModel2GradientCurved(
    title: String,
    countBadge: String,
    selectedChip: String,
    onSelectChip: (String) -> Unit,
    onBackClick: (() -> Unit)? = null,
    onActionClick: (String) -> Unit
) {
    val chips = listOf("Todos", "Ativos", "Pendentes", "Recentes")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0189FB),
                        Color(0xFF0263C7)
                    )
                )
            )
    ) {
        // Subtle decorative circles
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 28.dp, y = (-26).dp)
                .size(120.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-24).dp, y = 24.dp)
                .size(84.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable {
                                if (onBackClick != null) onBackClick() else onActionClick("Voltar")
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column {
                        Text(
                            text = title,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = countBadge,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable { onActionClick("Buscar") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Buscar",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                chips.forEach { chip ->
                    val isSelected = selectedChip == chip
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .clickable { onSelectChip(chip) },
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = chip,
                            color = if (isSelected) Color(0xFF0263C7) else Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

/* ============================================================================
 * MODELO 3: Editorial SaaS com Busca Acoplada
 * ============================================================================ */
@Composable
fun HeaderModel3EditorialSearch(
    title: String,
    subtitle: String,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onBackClick: (() -> Unit)? = null,
    onAddClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (onBackClick != null) {
                            IconButton(
                                onClick = onBackClick,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Voltar",
                                    tint = ShowcaseTextDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = title,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Black,
                                color = ShowcaseTextDark,
                                letterSpacing = (-0.3).sp
                            )
                            Text(
                                text = subtitle,
                                fontSize = 11.5.sp,
                                color = ShowcaseTextMuted
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onAddClick),
                        color = ShowcaseIceBlue,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Novo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Novo",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Integrated search bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ShowcaseCanvasBg)
                        .border(1.dp, ShowcaseBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = ShowcaseTextMuted,
                        modifier = Modifier.size(17.dp)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Buscar por TAG, marca ou ambiente...",
                                fontSize = 12.5.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            textStyle = TextStyle(fontSize = 13.sp, color = ShowcaseTextDark),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Limpar",
                            tint = ShowcaseTextMuted,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { onSearchChange("") }
                        )
                    }
                }
            }
            HorizontalDivider(color = ShowcaseBorder)
        }
    }
}

/* ============================================================================
 * MODELO 4: Executivo Dark Slate
 * ============================================================================ */
@Composable
fun HeaderModel4DarkExecutive(
    title: String,
    subtitle: String,
    statusText: String,
    onBackClick: (() -> Unit)? = null,
    onActionClick: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF0F172A),
                        Color(0xFF1E293B)
                    )
                )
            )
            .padding(horizontal = 16.dp, vertical = 15.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onBackClick != null) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                .clickable(onClick = onBackClick),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0189FB).copy(alpha = 0.18f))
                                .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AcUnit,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = title,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = subtitle,
                            fontSize = 11.5.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color(0xFF10B981).copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF34D399))
                            )
                            Text(
                                text = statusText,
                                color = Color(0xFF6EE7B7),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.4.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                            .clickable { onActionClick("Notificações") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsNone,
                            contentDescription = "Notificações",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/* ============================================================================
 * MODELO 5: Wizard Progressivo em Cápsulas
 * ============================================================================ */
@Composable
fun HeaderModel5SegmentedWizard(
    title: String,
    docNumber: String,
    currentStep: Int,
    totalSteps: Int,
    stepLabels: List<String>,
    onBackClick: (() -> Unit)? = null,
    onPrevStep: () -> Unit,
    onNextStep: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top thin accent bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF0189FB), Color(0xFF6366F1))
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { onBackClick?.invoke() ?: onPrevStep() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column {
                            Text(
                                text = title,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = ShowcaseTextDark
                            )
                            Text(
                                text = "#$docNumber • Etapa $currentStep de $totalSteps",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ShowcaseTextMuted
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable(enabled = currentStep > 1, onClick = onPrevStep),
                            color = if (currentStep > 1) ShowcaseIceBlue else Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(9.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Etapa anterior",
                                    tint = if (currentStep > 1) MaterialTheme.colorScheme.primary else Color(0xFF94A3B8),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable(enabled = currentStep < totalSteps, onClick = onNextStep),
                            color = if (currentStep < totalSteps) ShowcaseIceBlue else Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(9.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Próxima etapa",
                                    tint = if (currentStep < totalSteps) MaterialTheme.colorScheme.primary else Color(0xFF94A3B8),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Segmented capsules
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    stepLabels.forEachIndexed { index, label ->
                        val stepNum = index + 1
                        val isActive = stepNum <= currentStep
                        val barColor by animateColorAsState(
                            targetValue = when {
                                stepNum < currentStep -> Color(0xFF10B981)
                                stepNum == currentStep -> MaterialTheme.colorScheme.primary
                                else -> Color(0xFFE2E8F0)
                            },
                            animationSpec = tween(250),
                            label = "capsuleColor"
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(barColor)
                            )
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = if (stepNum == currentStep) FontWeight.Bold else FontWeight.Medium,
                                color = if (isActive) ShowcaseTextDark else Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = ShowcaseBorder)
        }
    }
}

/* ============================================================================
 * MODELO 6: Branco Light com Faixa Azul Degradê Inferior
 * ============================================================================ */
@Composable
fun HeaderModel6WhiteBottomGradient(
    title: String,
    subtitle: String = "",
    canGoPrev: Boolean = true,
    canGoNext: Boolean = true,
    showStepControls: Boolean = true,
    onBackClick: (() -> Unit)? = null,
    onPrevClick: () -> Unit = {},
    onNextClick: () -> Unit = {}
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { onBackClick?.invoke() ?: onPrevClick() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = title,
                            style = TextStyle(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                color = ShowcaseTextDark,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = TextStyle(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ShowcaseTextMuted,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (showStepControls) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable(enabled = canGoPrev, onClick = onPrevClick),
                            color = if (canGoPrev) ShowcaseIceBlue else Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(9.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Anterior",
                                    tint = if (canGoPrev) MaterialTheme.colorScheme.primary else Color(0xFF94A3B8),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable(enabled = canGoNext, onClick = onNextClick),
                            color = if (canGoNext) ShowcaseIceBlue else Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(9.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Próxima",
                                    tint = if (canGoNext) MaterialTheme.colorScheme.primary else Color(0xFF94A3B8),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom thin blue gradient stripe (estilo faixa do Modelo 5)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF0189FB),
                                Color(0xFF38BDF8),
                                Color(0xFF0263C7)
                            )
                        )
                    )
            )
        }
    }
}

/* ============================================================================
 * MODELO 7: Azul Claro Degradê (Sky Breeze)
 * ============================================================================ */
@Composable
fun HeaderModel7LightBlueGradient(
    title: String,
    subtitle: String = "",
    badgeText: String = "",
    onBackClick: (() -> Unit)? = null,
    onActionClick: ((String) -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFEFF8FF),
                        Color(0xFFD6EEFF),
                        Color(0xFFBAE6FD)
                    )
                )
            )
    ) {
        // Círculos decorativos suaves de ar / luminosidade
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 26.dp, y = (-24).dp)
                .size(110.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.36f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-18).dp, y = 26.dp)
                .size(72.dp)
                .clip(CircleShape)
                .background(Color(0xFF38BDF8).copy(alpha = 0.14f))
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (onBackClick != null) onBackClick() else onActionClick?.invoke("Voltar")
                            },
                        color = Color.White.copy(alpha = 0.84f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF7DD3FC).copy(alpha = 0.65f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar",
                                tint = Color(0xFF0369A1),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            style = TextStyle(
                                fontSize = 17.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0C4A6E),
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = TextStyle(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF0369A1).copy(alpha = 0.85f),
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (badgeText.isNotBlank()) {
                        Surface(
                            color = Color.White.copy(alpha = 0.82f),
                            shape = RoundedCornerShape(50.dp),
                            border = BorderStroke(1.dp, Color(0xFF7DD3FC).copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0284C7))
                                )
                                Text(
                                    text = badgeText,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.4.sp,
                                    color = Color(0xFF0369A1)
                                )
                            }
                        }
                    }

                    if (onActionClick != null) {
                        Surface(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable { onActionClick("Opções") },
                            color = Color.White.copy(alpha = 0.84f),
                            shape = RoundedCornerShape(11.dp),
                            border = BorderStroke(1.dp, Color(0xFF7DD3FC).copy(alpha = 0.65f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AcUnit,
                                    contentDescription = "Ação",
                                    tint = Color(0xFF0284C7),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Linha luminosa suave na base do degradê
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF7DD3FC),
                                Color(0xFF38BDF8),
                                Color(0xFF0284C7).copy(alpha = 0.65f)
                            )
                        )
                    )
            )
        }
    }
}

/* ============================================================================
 * MODELO 8: Azul Degradê Moderno & Elegante (Royal Glass)
 * ============================================================================ */
@Composable
fun HeaderModel8ElegantBlueGradient(
    eyebrow: String = "",
    title: String,
    subtitle: String = "",
    applyStatusBarPadding: Boolean = false,
    showBackButton: Boolean = true,
    backButtonTestTag: String? = null,
    onBackClick: (() -> Unit)? = null,
    onActionClick: ((String) -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit)? = null
) {
    if (applyStatusBarPadding) {
        val headerView = LocalView.current
        if (!headerView.isInEditMode) {
            SideEffect {
                val window = (headerView.context as? Activity)?.window
                if (window != null) {
                    window.statusBarColor = Color.Transparent.toArgb()
                    WindowCompat.getInsetsController(window, headerView).isAppearanceLightStatusBars = false
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0B4CC4),
                            Color(0xFF0189FB),
                            Color(0xFF0EA5E9)
                        )
                    )
                )
        ) {
            // Camadas atmosféricas sutis (luz e profundidade) sem expandir a altura do cabeçalho
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clipToBounds()
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 34.dp, y = (-34).dp)
                        .size(140.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.11f))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-18).dp, y = (-12).dp)
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF7DD3FC).copy(alpha = 0.16f))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = (-28).dp, y = 30.dp)
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF023E8A).copy(alpha = 0.25f))
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (showBackButton) {
                            Surface(
                                modifier = Modifier
                                    .then(if (backButtonTestTag != null) Modifier.testTag(backButtonTestTag) else Modifier)
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (onBackClick != null) onBackClick() else onActionClick?.invoke("Voltar")
                                    },
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Voltar",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            if (eyebrow.isNotBlank()) {
                                Text(
                                    text = eyebrow,
                                    style = TextStyle(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.9.sp,
                                        color = Color(0xFFBAE6FD),
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = title,
                                style = TextStyle(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    style = TextStyle(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.85f),
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (actions != null) {
                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                content = actions
                            )
                        }
                    } else if (onActionClick != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onActionClick("Pesquisar") },
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Pesquisar",
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onActionClick("Mais opções") },
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Mais opções",
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Linha do cabeçalho 6 (stripe azul degradê na base)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF0189FB),
                                    Color(0xFF38BDF8),
                                    Color(0xFF0263C7)
                                )
                            )
                        )
                )
            }
        }
    }
}

/* ============================================================================
 * PRÉVIA EM TELA CHEIA PARA AVALIAÇÃO REALISTA
 * ============================================================================ */
@Composable
private fun HeaderFullScreenPreviewDialog(
    modelIndex: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var previewChip by remember { mutableStateOf("Todos") }
    var previewQuery by remember { mutableStateOf("") }
    var previewStep by remember { mutableIntStateOf(2) }
    var previewStep6 by remember { mutableIntStateOf(2) }

    val topBg = when (modelIndex) {
        2 -> Color(0xFF0189FB)
        4 -> Color(0xFF0F172A)
        7 -> Color(0xFFEFF8FF)
        8 -> Color(0xFF0B4CC4)
        else -> Color.White
    }
    val isLightStatusContent = (modelIndex != 2 && modelIndex != 4 && modelIndex != 8)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        if (!dialogView.isInEditMode) {
            SideEffect {
                val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
                if (dialogWindow != null) {
                    dialogWindow.statusBarColor = topBg.toArgb()
                    WindowCompat.getInsetsController(dialogWindow, dialogView).isAppearanceLightStatusBars =
                        isLightStatusContent
                }
            }
        }

        Scaffold(
            containerColor = ShowcaseCanvasBg,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(topBg)
                        .statusBarsPadding()
                ) {
                    when (modelIndex) {
                        1 -> HeaderModel1MinimalClean(
                            eyebrow = "GESTÃO TÉCNICA",
                            title = "Ordens de Serviço",
                            onBackClick = onDismiss,
                            onActionClick = { label ->
                                Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
                            }
                        )
                        2 -> HeaderModel2GradientCurved(
                            title = "Meus Clientes",
                            countBadge = "24 ativos",
                            selectedChip = previewChip,
                            onSelectChip = { previewChip = it },
                            onBackClick = onDismiss,
                            onActionClick = { label ->
                                Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
                            }
                        )
                        3 -> HeaderModel3EditorialSearch(
                            title = "Equipamentos",
                            subtitle = "Controle de patrimônio e histórico técnico",
                            searchQuery = previewQuery,
                            onSearchChange = { previewQuery = it },
                            onBackClick = onDismiss,
                            onAddClick = {
                                Toast.makeText(context, "Novo item", Toast.LENGTH_SHORT).show()
                            }
                        )
                        4 -> HeaderModel4DarkExecutive(
                            title = "Painel de Controle",
                            subtitle = "Ar Control Climatização",
                            statusText = "SINCRONIZADO",
                            onBackClick = onDismiss,
                            onActionClick = { label ->
                                Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
                            }
                        )
                        5 -> HeaderModel5SegmentedWizard(
                            title = "Novo PMOC",
                            docNumber = "PMOC-2026-4812",
                            currentStep = previewStep,
                            totalSteps = 4,
                            stepLabels = listOf("Cliente", "Rotinas", "Protocolos", "Assinatura"),
                            onBackClick = onDismiss,
                            onPrevStep = { if (previewStep > 1) previewStep-- },
                            onNextStep = { if (previewStep < 4) previewStep++ }
                        )
                        6 -> HeaderModel6WhiteBottomGradient(
                            title = "Novo PMOC",
                            subtitle = "#PMOC-2026-4812 • Etapa $previewStep6 de 4",
                            canGoPrev = previewStep6 > 1,
                            canGoNext = previewStep6 < 4,
                            onBackClick = onDismiss,
                            onPrevClick = { if (previewStep6 > 1) previewStep6-- },
                            onNextClick = { if (previewStep6 < 4) previewStep6++ }
                        )
                        7 -> HeaderModel7LightBlueGradient(
                            title = "Central de Atendimento",
                            subtitle = "Suporte técnico e canais Brizza",
                            badgeText = "ONLINE",
                            onBackClick = onDismiss,
                            onActionClick = { label ->
                                Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
                            }
                        )
                        else -> HeaderModel8ElegantBlueGradient(
                            title = "Central de Documentos",
                            subtitle = "Laudos técnicos, orçamentos e histórico",
                            onBackClick = onDismiss,
                            onActionClick = { label ->
                                Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = ShowcaseIceBlue,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pré-visualização do Modelo 0$modelIndex aplicado no topo",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ShowcaseTextDark,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismiss) {
                            Text("Fechar", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                repeat(4) { idx ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ShowcaseBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ShowcaseIceBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AcUnit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Item de Exemplo #${idx + 1}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = ShowcaseTextDark
                                )
                                Text(
                                    text = "Conteúdo ilustrativo para visualizar o contraste e espaçamento abaixo do cabeçalho.",
                                    fontSize = 12.sp,
                                    color = ShowcaseTextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
