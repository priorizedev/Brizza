package com.priorizedev.brizza.ui.components

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priorizedev.brizza.R
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Tecnico
import com.priorizedev.brizza.data.model.generateRandomId
import com.priorizedev.brizza.ui.screens.OrcamentoCardHeader
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.util.PhoneVisualTransformation
import com.priorizedev.brizza.util.formatPhoneString

private data class OnboardingPalette(
    val track: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textSubtle: Color,
    val iceBlueBg: Color,
    val emeraldBg: Color,
    val emeraldTint: Color
)

@Composable
private fun rememberOnboardingPalette(): OnboardingPalette {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return remember(isDark) {
        if (isDark) {
            OnboardingPalette(
                track = Color(0xFF1E293B),
                border = Color(0xFF243249),
                borderStrong = Color(0xFF334155),
                textPrimary = Color(0xFFF8FAFC),
                textSecondary = Color(0xFFCBD5E1),
                textMuted = Color(0xFF94A3B8),
                textSubtle = Color(0xFF64748B),
                iceBlueBg = Color(0xFF0F2942),
                emeraldBg = Color(0xFF064E3B).copy(alpha = 0.55f),
                emeraldTint = Color(0xFF34D399)
            )
        } else {
            OnboardingPalette(
                track = Color(0xFFF1F5F9),
                border = Color(0xFFE2E8F0),
                borderStrong = Color(0xFFCBD5E1),
                textPrimary = Color(0xFF0F172A),
                textSecondary = Color(0xFF475569),
                textMuted = Color(0xFF64748B),
                textSubtle = Color(0xFF94A3B8),
                iceBlueBg = Color(0xFFEFF6FF),
                emeraldBg = Color(0xFFECFDF5),
                emeraldTint = Color(0xFF059669)
            )
        }
    }
}

@Composable
fun PrimeirosPassosModal(
    viewModel: ClimaGestViewModel? = null,
    onDismiss: () -> Unit,
    onNavigateToClientes: ((String?) -> Unit)? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val palette = rememberOnboardingPalette()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val userNameState = viewModel?.userName?.collectAsStateWithLifecycle()?.value.orEmpty()
    val userEmailState = viewModel?.userEmail?.collectAsStateWithLifecycle()?.value.orEmpty()
    val compNameState = viewModel?.companyName?.collectAsStateWithLifecycle()?.value.orEmpty()
    val compPhoneState = viewModel?.companyPhone?.collectAsStateWithLifecycle()?.value.orEmpty()
    val compEmailState = viewModel?.companyEmail?.collectAsStateWithLifecycle()?.value.orEmpty()
    val compCidadeState = viewModel?.companyCidade?.collectAsStateWithLifecycle()?.value.orEmpty()
    val compUfState = viewModel?.companyUf?.collectAsStateWithLifecycle()?.value.orEmpty()
    val compCnpjState = viewModel?.companyCnpj?.collectAsStateWithLifecycle()?.value.orEmpty()
    val compSloganState = viewModel?.companySlogan?.collectAsStateWithLifecycle()?.value.orEmpty()
    val compColorState = viewModel?.companyColor?.collectAsStateWithLifecycle()?.value.orEmpty().ifBlank { "#0284C7" }
    val tecnicosList = viewModel?.tecnicosState?.collectAsStateWithLifecycle()?.value ?: emptyList()

    // 0 = Boas-vindas | 1 = Passo 1 (Empresa) | 2 = Passo 2 (Técnico) | 3 = Passo 3 (Cliente) | 4 = Conclusão
    var currentStep by remember { mutableIntStateOf(0) }

    // Passo 1: Informações da Empresa
    var empresaNome by remember(compNameState) {
        mutableStateOf(
            if (compNameState.equals("Ar Control Climatização", ignoreCase = true)) "" else compNameState
        )
    }
    var empresaTelefone by remember(compPhoneState) {
        mutableStateOf(compPhoneState.filter { it.isDigit() }.take(11))
    }
    var empresaEmail by remember(compEmailState, userEmailState) {
        mutableStateOf(compEmailState.ifBlank { userEmailState })
    }
    var empresaCidade by remember(compCidadeState) {
        mutableStateOf(compCidadeState)
    }
    var empresaUf by remember(compUfState) {
        mutableStateOf(compUfState.filter { it.isLetter() }.take(2).uppercase())
    }
    var showStep1Error by remember { mutableStateOf(false) }

    // Passo 2: Cadastro do Técnico
    var tecnicoNome by remember(tecnicosList) {
        mutableStateOf(tecnicosList.firstOrNull()?.nome ?: "")
    }
    var showStep2Error by remember { mutableStateOf(false) }

    // Passo 3: Meu Primeiro Cliente
    var clienteNome by remember { mutableStateOf("") }
    var createdClienteId by remember { mutableStateOf<String?>(null) }
    var showStep3Error by remember { mutableStateOf(false) }

    // Usar apenas o primeiro nome
    val firstName = remember(userNameState, userEmailState) {
        val raw = when {
            userNameState.isNotBlank() -> userNameState.trim()
            userEmailState.isNotBlank() -> userEmailState.substringBefore("@")
            else -> "Profissional"
        }
        raw.trim()
            .split(Regex("\\s+"))
            .firstOrNull { it.isNotBlank() }
            ?.replaceFirstChar { it.uppercase() }
            ?: "Profissional"
    }

    val targetProgress = when (currentStep) {
        0 -> 0.15f
        1 -> 0.40f
        2 -> 0.65f
        3 -> 0.85f
        else -> 1.0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 380),
        label = "onboardingProgress"
    )

    val handleBackNavigation: () -> Unit = {
        focusManager.clearFocus()
        when {
            currentStep in 1..3 -> currentStep--
            else -> onDismiss()
        }
    }

    // Ajusta os ícones da barra de status enquanto a tela cheia de Primeiros Passos estiver visível
    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(isDark) {
            val window = (view.context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            val previousLightStatus = controller?.isAppearanceLightStatusBars
            val previousLightNav = controller?.isAppearanceLightNavigationBars
            if (window != null && controller != null) {
                window.statusBarColor = Color.Transparent.toArgb()
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
            onDispose {
                if (controller != null) {
                    if (previousLightStatus != null) {
                        controller.isAppearanceLightStatusBars = previousLightStatus
                    }
                    if (previousLightNav != null) {
                        controller.isAppearanceLightNavigationBars = previousLightNav
                    }
                }
            }
        }
    }

    BackHandler {
        handleBackNavigation()
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("primeiros_passos_modal"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // TOPO LIMPO COM BARRA DE PROGRESSO ELEGANTE (SEM CABEÇALHO E SEM PORCENTAGEM)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val badgeLabel = when (currentStep) {
                            0 -> "INÍCIO RÁPIDO"
                            1 -> "PASSO 1 DE 3"
                            2 -> "PASSO 2 DE 3"
                            3 -> "PASSO 3 DE 3"
                            else -> "CONCLUÍDO"
                        }
                        val isDone = currentStep == 4

                        Surface(
                            color = if (isDone) palette.emeraldBg else palette.iceBlueBg,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(
                                1.dp,
                                (if (isDone) palette.emeraldTint else MaterialTheme.colorScheme.primary).copy(alpha = 0.25f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isDone) palette.emeraldTint else Color(0xFF0189FB))
                                )
                                Text(
                                    text = badgeLabel,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp,
                                    color = if (isDone) palette.emeraldTint else MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("primeiros_passos_close_icon")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(palette.track)
                                    .border(1.dp, palette.border, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Fechar",
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    ElegantOnboardingProgressBar(
                        progress = animatedProgress,
                        palette = palette,
                        isCompleted = currentStep == 4
                    )

                    if (currentStep in 1..3) {
                        OnboardingStepperHeader(
                            currentStep = currentStep,
                            palette = palette
                        )
                    }
                }
            }
            HorizontalDivider(color = palette.border)

            // CORPO ROLÁVEL PRINCIPAL
            val scrollState = rememberScrollState()
            LaunchedEffect(currentStep) {
                scrollState.scrollTo(0)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { focusManager.clearFocus() })
                    }
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .then(if (currentStep == 0) Modifier.navigationBarsPadding() else Modifier)
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    label = "primeiros_passos_fullscreen_step"
                ) { step ->
                    when (step) {
                        0 -> {
                            OnboardingWelcomeContent(
                                firstName = firstName,
                                palette = palette,
                                onStartClick = { currentStep = 1 },
                                onGoHomeClick = onDismiss
                            )
                        }

                        1 -> {
                            OnboardingStepEmpresaContent(
                                empresaNome = empresaNome,
                                onNomeChange = {
                                    empresaNome = it
                                    showStep1Error = false
                                },
                                empresaTelefone = empresaTelefone,
                                onTelefoneChange = { input ->
                                    empresaTelefone = input.filter { it.isDigit() }.take(11)
                                    showStep1Error = false
                                },
                                empresaEmail = empresaEmail,
                                onEmailChange = {
                                    empresaEmail = it
                                    showStep1Error = false
                                },
                                empresaCidade = empresaCidade,
                                onCidadeChange = { empresaCidade = it },
                                empresaUf = empresaUf,
                                onUfChange = { input ->
                                    val filtered = input.filter { it.isLetter() }.take(2).uppercase()
                                    empresaUf = filtered
                                },
                                showError = showStep1Error,
                                palette = palette
                            )
                        }

                        2 -> {
                            OnboardingStepTecnicoContent(
                                tecnicoNome = tecnicoNome,
                                onNomeChange = {
                                    tecnicoNome = it
                                    showStep2Error = false
                                },
                                showError = showStep2Error,
                                palette = palette
                            )
                        }

                        3 -> {
                            OnboardingStepClienteContent(
                                clienteNome = clienteNome,
                                onNomeChange = {
                                    clienteNome = it
                                    showStep3Error = false
                                },
                                showError = showStep3Error,
                                palette = palette
                            )
                        }

                        else -> {
                            OnboardingFinishContent(
                                clienteNome = clienteNome.trim(),
                                palette = palette
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // RODAPÉ FIXO DE AÇÕES (PASSOS 1..4)
            if (currentStep in 1..4) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    ) {
                        HorizontalDivider(color = palette.border)
                        when (currentStep) {
                            1 -> {
                                OnboardingWizardActionBar(
                                    backLabel = "Voltar",
                                    nextLabel = "Continuar",
                                    nextTag = "primeiros_passos_save_empresa_button",
                                    palette = palette,
                                    onBack = {
                                        focusManager.clearFocus()
                                        currentStep = 0
                                    },
                                    onNext = {
                                        focusManager.clearFocus()
                                        if (empresaNome.isBlank() || empresaTelefone.isBlank() || empresaEmail.isBlank()) {
                                            showStep1Error = true
                                            Toast.makeText(
                                                context,
                                                "Preencha o Nome da Empresa, Telefone e E-mail Comercial.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            val formattedPhone = formatPhoneString(empresaTelefone)
                                            viewModel?.updateCompanySettings(
                                                name = empresaNome.trim(),
                                                cnpj = compCnpjState,
                                                phone = formattedPhone,
                                                email = empresaEmail.trim(),
                                                slogan = compSloganState,
                                                corPadrao = compColorState,
                                                cidade = empresaCidade.trim(),
                                                uf = empresaUf.trim().uppercase().take(2)
                                            )
                                            currentStep = 2
                                        }
                                    }
                                )
                            }

                            2 -> {
                                OnboardingWizardActionBar(
                                    backLabel = "Voltar",
                                    nextLabel = "Continuar",
                                    nextTag = "primeiros_passos_save_tecnico_button",
                                    palette = palette,
                                    onBack = {
                                        focusManager.clearFocus()
                                        currentStep = 1
                                    },
                                    onNext = {
                                        focusManager.clearFocus()
                                        val cleanTecName = tecnicoNome.trim()
                                        if (cleanTecName.isBlank()) {
                                            showStep2Error = true
                                            Toast.makeText(
                                                context,
                                                "Informe o nome do técnico para continuar.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            val existingTec = tecnicosList.firstOrNull()
                                            if (existingTec != null) {
                                                viewModel?.salvarTecnico(
                                                    existingTec.copy(
                                                        nome = cleanTecName,
                                                        nomeCompleto = existingTec.nomeCompleto.ifBlank { cleanTecName }
                                                    )
                                                )
                                            } else {
                                                viewModel?.salvarTecnico(
                                                    Tecnico(
                                                        nome = cleanTecName,
                                                        nomeCompleto = cleanTecName,
                                                        status = "Ativo",
                                                        usuarioEmail = userEmailState
                                                    )
                                                )
                                            }
                                            currentStep = 3
                                        }
                                    }
                                )
                            }

                            3 -> {
                                OnboardingWizardActionBar(
                                    backLabel = "Voltar",
                                    nextLabel = "Criar Cliente",
                                    nextTag = "primeiros_passos_save_cliente_button",
                                    nextIcon = Icons.Default.Check,
                                    palette = palette,
                                    onBack = {
                                        focusManager.clearFocus()
                                        currentStep = 2
                                    },
                                    onNext = {
                                        focusManager.clearFocus()
                                        val cleanClientName = clienteNome.trim()
                                        if (cleanClientName.isBlank()) {
                                            showStep3Error = true
                                            Toast.makeText(
                                                context,
                                                "Digite o nome do seu primeiro cliente.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            val clientId = createdClienteId ?: generateRandomId()
                                            val novoCliente = Cliente(
                                                id = clientId,
                                                nome = cleanClientName,
                                                nomeCompleto = cleanClientName,
                                                documento = "",
                                                telefone = "",
                                                email = "",
                                                endereco = "",
                                                tipoPessoa = "Física",
                                                usuarioEmail = userEmailState
                                            )
                                            if (createdClienteId == null) {
                                                createdClienteId = clientId
                                                viewModel?.salvarCliente(novoCliente) { savedId ->
                                                    createdClienteId = savedId
                                                }
                                            } else {
                                                viewModel?.atualizarCliente(novoCliente)
                                            }
                                            currentStep = 4
                                        }
                                    }
                                )
                            }

                            else -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .weight(0.40f)
                                            .height(48.dp)
                                            .testTag("primeiros_passos_close_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, palette.border),
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = palette.textPrimary
                                        )
                                    ) {
                                        Text(
                                            text = "Ir para Central",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            val targetId = createdClienteId
                                            onDismiss()
                                            onNavigateToClientes?.invoke(targetId)
                                        },
                                        modifier = Modifier
                                            .weight(0.60f)
                                            .height(48.dp)
                                            .testTag("primeiros_passos_start_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Text(
                                            text = "Add Equipamentos",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            maxLines = 1,
                                            softWrap = false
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
private fun ElegantOnboardingProgressBar(
    progress: Float,
    palette: OnboardingPalette,
    isCompleted: Boolean = false
) {
    val barBrush = if (isCompleted) {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF059669),
                Color(0xFF10B981),
                Color(0xFF34D399)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF0B4CC4),
                Color(0xFF0189FB),
                Color(0xFF38BDF8)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(9.dp)
            .clip(RoundedCornerShape(50))
            .background(palette.track)
            .border(0.75.dp, palette.border, RoundedCornerShape(50))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(barBrush)
        )
    }
}

@Composable
private fun OnboardingStepperHeader(
    currentStep: Int,
    palette: OnboardingPalette
) {
    val steps = listOf(
        1 to "Empresa",
        2 to "Técnico",
        3 to "Cliente"
    )
    val stepTitle = when (currentStep) {
        1 -> "Informações da Empresa"
        2 -> "Cadastro do Técnico"
        else -> "Meu Primeiro Cliente"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stepTitle,
            style = TextStyle(
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurface,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            steps.forEachIndexed { index, (stepNum, label) ->
                val isCompleted = currentStep > stepNum
                val isCurrent = currentStep == stepNum

                val circleBg by animateColorAsState(
                    targetValue = when {
                        isCompleted || isCurrent -> MaterialTheme.colorScheme.primary
                        else -> palette.track
                    },
                    animationSpec = tween(250),
                    label = "stepCircleBg"
                )
                val circleBorder by animateColorAsState(
                    targetValue = when {
                        isCompleted || isCurrent -> MaterialTheme.colorScheme.primary
                        else -> palette.borderStrong
                    },
                    animationSpec = tween(250),
                    label = "stepCircleBorder"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(68.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(28.dp)
                    ) {
                        if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(circleBg)
                                .border(1.dp, circleBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCompleted) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            } else {
                                Text(
                                    text = stepNum.toString(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) Color.White else palette.textMuted
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else if (isCompleted) FontWeight.SemiBold else FontWeight.Medium,
                        color = when {
                            isCurrent -> MaterialTheme.colorScheme.primary
                            isCompleted -> MaterialTheme.colorScheme.onSurface
                            else -> palette.textSubtle
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                if (index < steps.lastIndex) {
                    val lineDone = currentStep > stepNum
                    val lineColor by animateColorAsState(
                        targetValue = if (lineDone) MaterialTheme.colorScheme.primary else palette.border,
                        animationSpec = tween(250),
                        label = "stepConnector"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 13.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(lineColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingWelcomeContent(
    firstName: String,
    palette: OnboardingPalette,
    onStartClick: () -> Unit,
    onGoHomeClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Card Hero de Boas-Vindas usando apenas o primeiro nome
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.iceBlueBg,
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.size(70.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                    shadowElevation = 2.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_brizza_auth),
                            contentDescription = "Logo Brizza",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "Olá, $firstName!",
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Seja bem-vindo(a) ao Brizza! Vamos deixar sua empresa pronta para operar em menos de 1 minuto.",
                    fontSize = 13.5.sp,
                    lineHeight = 19.5.sp,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Botão Principal "Vamos lá!" logo abaixo da apresentação
        Button(
            onClick = onStartClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("primeiros_passos_next_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(0.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF0B4CC4),
                                Color(0xFF0189FB),
                                Color(0xFF0EA5E9)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Vamos lá!",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = Color.White
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // Seção Moderna e Elegante: Ferramentas do Brizza (abaixo do botão Vamos lá!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "FERRAMENTAS DO BRIZZA",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                color = MaterialTheme.colorScheme.primary
            )

            ToolShowcaseCard(
                icon = Icons.Default.People,
                title = "Clientes",
                description = "Cadastro completo e histórico de atendimentos",
                accentColor = Color(0xFF0189FB),
                palette = palette
            )
            ToolShowcaseCard(
                icon = Icons.Default.MeetingRoom,
                title = "Ambientes",
                description = "Cálculo térmico e organização por local",
                accentColor = Color(0xFF0EA5E9),
                palette = palette
            )
            ToolShowcaseCard(
                icon = Icons.Default.AcUnit,
                title = "Equipamentos",
                description = "Fichas técnicas completas e etiquetas QR Code",
                accentColor = Color(0xFF0284C7),
                palette = palette
            )
            ToolShowcaseCard(
                icon = Icons.Default.Assignment,
                title = "Ordens de Serviço",
                description = "Checklists, fotos e registro de manutenções",
                accentColor = Color(0xFF10B981),
                palette = palette
            )
            ToolShowcaseCard(
                icon = Icons.Default.Engineering,
                title = "Técnicos",
                description = "Gestão da equipe e assinaturas profissionais",
                accentColor = Color(0xFF059669),
                palette = palette
            )
            ToolShowcaseCard(
                icon = Icons.Default.EventRepeat,
                title = "Programas Preventivos",
                description = "Agenda recorrente e acompanhamento de PMOC",
                accentColor = Color(0xFF14B8A6),
                palette = palette
            )
            ToolShowcaseCard(
                icon = Icons.Default.RequestQuote,
                title = "Orçamentos",
                description = "Propostas personalizadas em PDF com sua marca",
                accentColor = Color(0xFF8B5CF6),
                palette = palette
            )
            ToolShowcaseCard(
                icon = Icons.Default.Description,
                title = "Laudos",
                description = "Emissão ágil de laudos técnicos profissionais",
                accentColor = Color(0xFF6366F1),
                palette = palette
            )
            ToolShowcaseCard(
                icon = Icons.Default.VerifiedUser,
                title = "Portal do Cliente",
                description = "Acesso exclusivo para relatórios e solicitações",
                accentColor = Color(0xFFF59E0B),
                palette = palette
            )
        }

        // Pequeno texto clicável: Ir para a tela inicial
        TextButton(
            onClick = onGoHomeClick,
            modifier = Modifier
                .padding(top = 2.dp)
                .testTag("primeiros_passos_skip_text")
        ) {
            Text(
                text = "Ir para a tela inicial",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textMuted
            )
        }
    }
}

@Composable
private fun ToolShowcaseCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    description: String,
    accentColor: Color,
    palette: OnboardingPalette
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, palette.border),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = palette.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OnboardingStepEmpresaContent(
    empresaNome: String,
    onNomeChange: (String) -> Unit,
    empresaTelefone: String,
    onTelefoneChange: (String) -> Unit,
    empresaEmail: String,
    onEmailChange: (String) -> Unit,
    empresaCidade: String,
    onCidadeChange: (String) -> Unit,
    empresaUf: String,
    onUfChange: (String) -> Unit,
    showError: Boolean,
    palette: OnboardingPalette
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, palette.border),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OrcamentoCardHeader(
                    title = "Dados Principais",
                    icon = Icons.Default.Business
                )

                OutlinedTextField(
                    value = empresaNome,
                    onValueChange = onNomeChange,
                    label = { Text("Nome da Empresa *") },
                    placeholder = { Text("Ex: Brizza Climatização") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Business,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    isError = showError && empresaNome.isBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_empresa_nome_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = palette.border
                    )
                )

                OutlinedTextField(
                    value = empresaTelefone,
                    onValueChange = onTelefoneChange,
                    label = { Text("Telefone Comercial *") },
                    placeholder = { Text("(00) 00000-0000") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    visualTransformation = PhoneVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = showError && empresaTelefone.isBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_empresa_telefone_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = palette.border
                    )
                )

                OutlinedTextField(
                    value = empresaEmail,
                    onValueChange = onEmailChange,
                    label = { Text("E-mail Comercial *") },
                    placeholder = { Text("contato@empresa.com") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    isError = showError && empresaEmail.isBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_empresa_email_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = palette.border
                    )
                )

                if (showError) {
                    Text(
                        text = "Preencha os campos obrigatórios (*) para continuar.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, palette.border),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OrcamentoCardHeader(
                    title = "Localização",
                    icon = Icons.Default.LocationCity
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = empresaCidade,
                        onValueChange = onCidadeChange,
                        label = { Text("Cidade") },
                        placeholder = { Text("Ex: São Paulo") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.LocationCity,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        modifier = Modifier
                            .weight(1.75f)
                            .testTag("onboarding_empresa_cidade_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = palette.border
                        )
                    )

                    OutlinedTextField(
                        value = empresaUf.take(2),
                        onValueChange = { input ->
                            val clean = input.filter { it.isLetter() }.take(2).uppercase()
                            onUfChange(clean)
                        },
                        label = { Text("UF") },
                        placeholder = { Text("SP") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_empresa_uf_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            keyboardType = KeyboardType.Ascii
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = palette.border
                        )
                    )
                }
            }
        }

        // Frase explicativa posicionada abaixo do formulário
        OnboardingMinimalNote(
            text = "Esses dados serão usados nos orçamentos, laudos e PDF gerados pelo app",
            palette = palette
        )
    }
}

@Composable
private fun OnboardingStepTecnicoContent(
    tecnicoNome: String,
    onNomeChange: (String) -> Unit,
    showError: Boolean,
    palette: OnboardingPalette
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, palette.border),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OrcamentoCardHeader(
                    title = "Cadastro do Técnico",
                    icon = Icons.Default.Badge
                )

                Text(
                    text = "Informe o nome do técnico que executará os serviços (pode ser o seu próprio nome ou de um colaborador).",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = palette.textSecondary
                )

                OutlinedTextField(
                    value = tecnicoNome,
                    onValueChange = onNomeChange,
                    label = { Text("Nome do Técnico *") },
                    placeholder = { Text("Ex: Nome do técnico") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Engineering,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    isError = showError && tecnicoNome.isBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_tecnico_nome_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = palette.border
                    )
                )

                if (showError) {
                    Text(
                        text = "Digite o nome do técnico para continuar.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OnboardingMinimalNote(
                    text = "Outros dados (telefone, CPF, registro CFT/CREA e assinatura) podem ser adicionados depois na tela de Técnicos.",
                    palette = palette
                )
            }
        }
    }
}

@Composable
private fun OnboardingStepClienteContent(
    clienteNome: String,
    onNomeChange: (String) -> Unit,
    showError: Boolean,
    palette: OnboardingPalette
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, palette.border),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OrcamentoCardHeader(
                    title = "Identificação do Cliente",
                    icon = Icons.Default.Person
                )

                Text(
                    text = "Adicione o nome do seu primeiro cliente ou empresa atendida para iniciar o registro de máquinas.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = palette.textSecondary
                )

                OutlinedTextField(
                    value = clienteNome,
                    onValueChange = onNomeChange,
                    label = { Text("Nome do Cliente *") },
                    placeholder = { Text("Ex: Clínica Saúde") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    isError = showError && clienteNome.isBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_cliente_nome_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = palette.border
                    )
                )

                if (showError) {
                    Text(
                        text = "Digite o nome do cliente para concluir o cadastro.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OnboardingMinimalNote(
                    text = "Outros clientes podem ser adicionados posteriormente na tela de Clientes, onde também é possível completar dados como CPF/CNPJ, telefone e endereço.",
                    palette = palette
                )
            }
        }
    }
}

@Composable
private fun OnboardingFinishContent(
    clienteNome: String,
    palette: OnboardingPalette
) {
    val capabilities = remember {
        listOf(
            Pair(Icons.Default.RequestQuote, "Criar orçamentos"),
            Pair(Icons.Default.PictureAsPdf, "Gerar PDF"),
            Pair(Icons.Default.QrCode2, "Gerar QR Code"),
            Pair(Icons.Default.VerifiedUser, "Dar permissão a seus clientes"),
            Pair(Icons.Default.Assessment, "Gerar relatórios"),
            Pair(Icons.Default.Description, "Emitir laudos"),
            Pair(Icons.Default.EventRepeat, "Programar preventivas")
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, palette.emeraldTint.copy(alpha = 0.35f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                palette.emeraldBg,
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape,
                    color = palette.emeraldTint.copy(alpha = 0.16f),
                    border = BorderStroke(1.5.dp, palette.emeraldTint.copy(alpha = 0.4f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = palette.emeraldTint,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Text(
                    text = "Cliente criado com sucesso!",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )

                if (clienteNome.isNotBlank()) {
                    Surface(
                        color = palette.iceBlueBg,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = clienteNome,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Text(
                    text = "Agora basta adicionar os equipamentos e ordens de serviço para gerenciar todo o histórico de manutenções.",
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, palette.border),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "LEMBRE-SE DO QUE VOCÊ PODE FAZER",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    HorizontalDivider(color = palette.track)
                }

                Text(
                    text = "Explore todo o potencial do Brizza para profissionalizar o seu negócio:",
                    fontSize = 12.5.sp,
                    color = palette.textSecondary
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    capabilities.forEach { (icon, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.track.copy(alpha = 0.65f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.iceBlueBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = label,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = palette.emeraldTint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingMinimalNote(
    text: String,
    palette: OnboardingPalette
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = palette.iceBlueBg.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun OnboardingWizardActionBar(
    backLabel: String,
    nextLabel: String,
    nextTag: String,
    nextIcon: ImageVector = Icons.AutoMirrored.Filled.ArrowForward,
    palette: OnboardingPalette,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .weight(0.42f)
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.border),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = palette.textPrimary
            )
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(backLabel, fontWeight = FontWeight.Bold)
        }

        Button(
            onClick = onNext,
            modifier = Modifier
                .weight(0.58f)
                .height(48.dp)
                .testTag(nextTag),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            )
        ) {
            Text(nextLabel, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = nextIcon,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}
