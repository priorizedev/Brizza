package com.priorizedev.brizza.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.priorizedev.brizza.R
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StripeSubscriptionsScreen(
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit,
    onNavigateToHistoricoAssinaturas: () -> Unit = {}
) {
    val context = LocalContext.current

    // Estados do ViewModel
    val premiumAtivo by viewModel.premiumAtivo.collectAsStateWithLifecycle()
    val jaFoiPremium by viewModel.jaFoiPremium.collectAsStateWithLifecycle()
    val userPlan by viewModel.userPlan.collectAsStateWithLifecycle()
    val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
    val stripeChecking by viewModel.stripeChecking.collectAsStateWithLifecycle()
    val dataRegistro by viewModel.dataRegistro.collectAsStateWithLifecycle()
    val configPlano by viewModel.configPlano.collectAsStateWithLifecycle()

    val faturamentoData by viewModel.faturamentoData.collectAsStateWithLifecycle()
    val cartaoFinal by viewModel.cartaoFinal.collectAsStateWithLifecycle()
    val cartaoBandeira by viewModel.cartaoBandeira.collectAsStateWithLifecycle()
    val metodoPagamento by viewModel.metodoPagamento.collectAsStateWithLifecycle()
    val renovacaoAtiva by viewModel.renovacaoAtiva.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.carregarConfigPlano()
        viewModel.verificarAssinaturaStripe()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.verificarAssinaturaStripe()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val valorMensalStr = "R$ 16,99"
    val valorAnualStr = "R$ 132,00"
    val tagDescontoStr = "-35%"

    // Seletor de período (Anual selecionado por padrão)
    var isAnnualPlanSelected by remember { mutableStateOf(true) }

    val isPixPayment = metodoPagamento.equals("PIX", ignoreCase = true)
    val isBoletoPayment = metodoPagamento.equals("BOLETO", ignoreCase = true)
    val hasStripePaymentInfo = isPixPayment || isBoletoPayment || !cartaoFinal.isNullOrBlank() || !faturamentoData.isNullOrBlank()
    val isManualPremium = userPlan == "PREMIUM_MANUAL" || userPlan == "TESTE_PREMIUM" || (premiumAtivo && !hasStripePaymentInfo)

    // Data de faturamento obtida diretamente da assinatura no Stripe ou plano manual
    val dataFaturamentoStripe = when {
        isManualPremium -> ""
        !faturamentoData.isNullOrBlank() -> faturamentoData!!
        stripeChecking -> "Sincronizando..."
        else -> "Consulte no Portal Stripe"
    }

    val isDark = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)
    val statusView = LocalView.current
    if (!statusView.isInEditMode) {
        SideEffect {
            val window = (statusView.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = Color.Transparent.toArgb()
                WindowCompat.getInsetsController(window, statusView).isAppearanceLightStatusBars = !isDark
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            // Apenas botão de voltar elegante e moderno (sem cabeçalho nem barra de título)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    shadowElevation = 1.dp,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                if (premiumAtivo) {
                    // =====================================================
                    // =============== ÁREA DO ASSINANTE PRO ===============
                    // =====================================================

                    // Cartão VIP de Membro Ativo
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(68.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.WorkspacePremium,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "Você é um Membro PRO!",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Acesso completo e ilimitado a todas as ferramentas e relatórios de PMOC do Brizza.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF10B981))
                                    )
                                    Text(
                                        text = when {
                                            isManualPremium -> "PREMIUM liberado pelo ADM"
                                            userPlan == "ANUAL" -> "PLANO PRO ANUAL ATIVO"
                                            else -> "PLANO PRO MENSAL ATIVO"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF047857)
                                    )
                                }
                            }
                        }
                    }

                    // Detalhes da Assinatura
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Dados da Assinatura",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            SubscriptionDetailRow(
                                label = "Status",
                                value = if (premiumAtivo) "Ativo" else "Inativo",
                                icon = Icons.Default.Info
                            )

                            SubscriptionDetailRow(
                                label = "Plano",
                                value = when {
                                    isManualPremium -> "PRO • Liberado"
                                    userPlan == "ANUAL" -> "PRO • Anual"
                                    else -> "PRO • Mensal"
                                },
                                icon = Icons.Default.Verified
                            )

                            SubscriptionDetailRow(
                                label = "Valor",
                                value = when {
                                    isManualPremium -> "0,00"
                                    userPlan == "ANUAL" -> "$valorAnualStr / ano"
                                    else -> "$valorMensalStr / mês"
                                },
                                icon = Icons.Default.ConfirmationNumber
                            )

                            SubscriptionDetailRow(
                                label = "Data de Faturamento",
                                value = dataFaturamentoStripe,
                                icon = Icons.Default.CalendarToday
                            )

                            val paymentDisplayValue = when {
                                isManualPremium -> "Liberado pelo ADM"
                                isPixPayment -> "Pix"
                                isBoletoPayment -> "Boleto"
                                !cartaoFinal.isNullOrBlank() -> {
                                    val brand = if (!cartaoBandeira.isNullOrBlank()) cartaoBandeira!! else "Cartão"
                                    "$brand •••• $cartaoFinal"
                                }
                                !metodoPagamento.isNullOrBlank() -> metodoPagamento!!
                                premiumAtivo -> "Liberado pelo ADM"
                                else -> "Não informado"
                            }
                            val paymentIcon = when {
                                isPixPayment -> Icons.Default.QrCode2
                                isBoletoPayment -> Icons.Default.Receipt
                                isManualPremium -> Icons.Default.VerifiedUser
                                else -> Icons.Default.CreditCard
                            }
                            SubscriptionDetailRow(
                                label = "Pagamento",
                                value = paymentDisplayValue,
                                icon = paymentIcon
                            )

                            SubscriptionDetailRow(
                                label = "Renovação Automática",
                                value = if (renovacaoAtiva) "Ativa" else "Cancelada",
                                icon = if (renovacaoAtiva) Icons.Default.Autorenew else Icons.Default.Cancel
                            )
                        }
                    }

                    if (!renovacaoAtiva) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Cancel,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Renovação Automática Desativada",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (!faturamentoData.isNullOrBlank()) {
                                            "Seu plano PRO permanecerá ativo até $faturamentoData. Nenhuma cobrança futura será realizada."
                                        } else {
                                            "Seu plano PRO permanecerá ativo até o fim do período atual. Nenhuma cobrança futura será realizada."
                                        },
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }

                    // Botões de Ação para o Usuário Premium
                    Button(
                        onClick = {
                            if (isManualPremium) return@Button
                            viewModel.obterPortalFaturamentoStripe { result ->
                                when (result) {
                                    is com.priorizedev.brizza.data.api.PortalSessionResult.Success -> {
                                        Toast.makeText(context, "Redirecionando ao Portal Stripe...", Toast.LENGTH_SHORT).show()
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(result.portalUrl))
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Erro ao abrir navegador: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                    is com.priorizedev.brizza.data.api.PortalSessionResult.NotConfigured -> {
                                        Toast.makeText(context, "Erro: As credenciais do Stripe não foram configuradas nos Secrets do AI Studio.", Toast.LENGTH_LONG).show()
                                    }
                                    is com.priorizedev.brizza.data.api.PortalSessionResult.Error -> {
                                        Toast.makeText(context, "Erro no Stripe: ${result.message}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        },
                        enabled = !isManualPremium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_gerenciar_assinatura"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Receipt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Gerenciar Assinatura",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    if (!renovacaoAtiva) {
                        Button(
                            onClick = {
                                viewModel.reativarRenovacaoAssinatura { success, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_reativar_renovacao"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF10B981)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Autorenew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Reativar Renovação Automática",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = Color.White
                            )
                        }
                    }

                    HistoricoAssinaturasEntryCard(
                        jaFoiPremium = jaFoiPremium,
                        premiumAtivo = premiumAtivo,
                        onClick = onNavigateToHistoricoAssinaturas
                    )

                } else {
                    // =====================================================
                    // ================= ÁREA FREE (UPGRADE) ===============
                    // =====================================================

                    // 1. CABEÇALHO ELEGANTE COM CORES PADRÃO DO APP
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_brizza_sem_fundo),
                            contentDescription = "Logo Brizza",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(72.dp)
                        )

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = "Brizza Pro",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        Text(
                            text = "Acesso Ilimitado e Profissional",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 21.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "Com o Brizza Premium, você tem gestão ilimitada, documentos profissionais, controle de manutenções, fotos nas ordens de serviço e ferramentas inteligentes com IA e QR Code para tornar seu trabalho mais ágil, organizado e eficiente.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }

                    // 2. SELETOR DE PERÍODO (MENSAL vs ANUAL)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Opção Mensal
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (!isAnnualPlanSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { isAnnualPlanSelected = false }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Mensal",
                                        fontWeight = if (!isAnnualPlanSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.5.sp,
                                        color = if (!isAnnualPlanSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Opção Anual
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isAnnualPlanSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else Color.Transparent,
                                modifier = Modifier
                                    .weight(1.3f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { isAnnualPlanSelected = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Anual",
                                        fontWeight = if (isAnnualPlanSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.5.sp,
                                        color = if (isAnnualPlanSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFF10B981)
                                    ) {
                                        Text(
                                            text = "ECONOMIZE",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. CARDS DE PLANOS (MENSAL E ANUAL SEPARADOS)
                    if (isAnnualPlanSelected) {
                        // CARD PLANO ANUAL (MODERNO E ELEGANTE)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .testTag("card_plano_anual"),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp, horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "MELHOR CUSTO-BENEFÍCIO",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "ECONOMIA MÁXIMA",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = "PLANO ANUAL",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Brizza Pro Anual",
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "R$ 132,00",
                                            fontSize = 32.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "/ ano",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(bottom = 5.dp)
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF10B981).copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.3f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = Color(0xFF047857),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Equivalente a 11 reais por mês",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF047857)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "Valor total de 132 reais cobrado anualmente com máxima economia.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                            Text("Gestão ilimitada de clientes, equipamentos, ordens de serviço e técnicos.", fontSize = 12.5.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                            Text("Documentação profissional com PMOC, preventivas, laudos, orçamentos, PDFs personalizados e fotos.", fontSize = 12.5.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                            Text("Tecnologia inteligente com leitura de etiquetas por IA, scanner e geração de QR Codes.", fontSize = 12.5.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // CARD PLANO MENSAL (MODERNO E ELEGANTE)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .testTag("card_plano_mensal"),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "PLANO MENSAL",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Brizza Pro Mensal",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "R$ 16,99",
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "/ mês",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 5.dp)
                                    )
                                }

                                Text(
                                    text = "Flexibilidade total de pagamento mês a mês, sem fidelidade.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                        Text("Gestão ilimitada de clientes, equipamentos, ordens de serviço e técnicos.", fontSize = 12.5.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                        Text("Documentação profissional com PMOC, preventivas, laudos, orçamentos, PDFs personalizados e fotos.", fontSize = 12.5.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                        Text("Tecnologia inteligente com leitura de etiquetas por IA, scanner e geração de QR Codes.", fontSize = 12.5.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }

                    // 4. BOTÃO DE ASSINATURA INTEGRADO
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.iniciarCheckoutStripe(isAnnualPlan = isAnnualPlanSelected) { result ->
                                    when (result) {
                                        is com.priorizedev.brizza.data.api.CheckoutSessionResult.Success -> {
                                            Toast.makeText(context, "Abrindo ambiente seguro de pagamento...", Toast.LENGTH_SHORT).show()
                                            try {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(result.checkoutUrl))
                                                context.startActivity(intent)
                                            } catch (e: Exception) {
                                                Toast.makeText(context, "Erro ao abrir navegador: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                        is com.priorizedev.brizza.data.api.CheckoutSessionResult.NotConfigured -> {
                                            Toast.makeText(context, "Erro: As credenciais de pagamento não foram configuradas nos Secrets do AI Studio.", Toast.LENGTH_LONG).show()
                                        }
                                        is com.priorizedev.brizza.data.api.CheckoutSessionResult.Error -> {
                                            Toast.makeText(context, "Erro no pagamento: ${result.message}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("btn_assinar_plano"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            enabled = !stripeChecking
                        ) {
                            if (stripeChecking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Conectando...", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            } else {
                                Text(
                                    text = if (isAnnualPlanSelected) "Assinar Plano Anual"
                                           else "Assinar Plano Mensal",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White
                                )
                            }
                        }

                        // Textos de segurança solicitados
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Cobrança 100% segura",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Cancele a qualquer momento",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 5. BENEFÍCIOS DO PLANO PRO
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "O que você desbloqueia no Plano PRO:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            val featureItems = listOf(
                                Triple(
                                    Icons.Default.People,
                                    "Clientes ilimitados",
                                    "Cadastre e gerencie todos os seus clientes sem restrições."
                                ),
                                Triple(
                                    Icons.Default.Devices,
                                    "Equipamentos ilimitados",
                                    "Controle todos os equipamentos vinculados aos seus clientes."
                                ),
                                Triple(
                                    Icons.Default.Assignment,
                                    "Ordens de serviço ilimitadas",
                                    "Registre e gerencie quantas ordens de serviço precisar."
                                ),
                                Triple(
                                    Icons.Default.Engineering,
                                    "Técnicos ilimitados",
                                    "Cadastre sua equipe e organize os atendimentos."
                                ),
                                Triple(
                                    Icons.Default.PictureAsPdf,
                                    "Relatórios PDF profissionais",
                                    "Gere documentos com modelos exclusivos, timbrados e com a sua logo."
                                ),
                                Triple(
                                    Icons.Default.Image,
                                    "Adicionar logo da empresa",
                                    "Personalize orçamentos, laudos e relatórios PDF com a logo da sua empresa."
                                ),
                                Triple(
                                    Icons.Default.AddPhotoAlternate,
                                    "Fotos nas ordens de serviço",
                                    "Anexe até 10 fotos por ordem para registrar os serviços executados."
                                ),
                                Triple(
                                    Icons.Default.EventRepeat,
                                    "Programas preventivos",
                                    "Crie e gerencie programas de manutenção preventiva."
                                ),
                                Triple(
                                    Icons.Default.Description,
                                    "Gestão de PMOC",
                                    "Crie e emita documentos de PMOC para organizar a manutenção dos sistemas de climatização."
                                ),
                                Triple(
                                    Icons.Default.Folder,
                                    "Laudos e orçamentos",
                                    "Crie documentos técnicos e comerciais diretamente pelo aplicativo."
                                ),
                                Triple(
                                    Icons.Default.CameraAlt,
                                    "Leitura de etiquetas com IA",
                                    "Utilize a câmera para facilitar a identificação de equipamentos."
                                ),
                                Triple(
                                    Icons.Default.QrCodeScanner,
                                    "Scanner de QR Code",
                                    "Identifique e acesse equipamentos de forma rápida."
                                ),
                                Triple(
                                    Icons.Default.QrCode2,
                                    "Geração de QR Codes",
                                    "Gere códigos individuais ou em lote para identificar seus equipamentos."
                                ),
                                Triple(
                                    Icons.Default.VpnKey,
                                    "Acesso exclusivo do cliente ao portal",
                                    "Libere login direto no app para seus clientes acompanharem máquinas, ordens e solicitarem atendimentos."
                                )
                            )

                            featureItems.forEach { (icon, title, desc) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = desc,
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 6. TABELA COMPARATIVA (GRATUITO vs PRO)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Comparativo de Recursos",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            val comparativoList = listOf(
                                Triple("Clientes Cadastrados", "10 clientes", "Ilimitados"),
                                Triple("Equipamentos por Cliente", "10 máquinas", "Ilimitados"),
                                Triple("Ambientes por Cliente", "Ilimitados", "Ilimitados"),
                                Triple("Ordens por Equipamento", "3 ordens", "Ilimitadas"),
                                Triple("Acesso do Cliente (Portal)", "Não (Exclusivo PRO)", "Liberado"),
                                Triple("Técnicos de Campo", "1 técnico", "Equipe Completa"),
                                Triple("Fotos nas Ordens", "Não", "Liberado"),
                                Triple("Programas Preventivos", "Não", "Liberado"),
                                Triple("Relatórios PMOC", "Não", "Liberado"),
                                Triple("Orçamentos Comerciais", "10 orçamentos", "Ilimitados"),
                                Triple("Laudos Técnicos", "1 laudo", "Ilimitados"),
                                Triple("QR Code & Leitor IA", "Não", "Liberado"),
                                Triple("Peças e Componentes", "Liberado", "Liberado"),
                                Triple("Geração de PDF", "Liberado", "Liberado"),
                                Triple("Marcas Personalizadas", "Padrão", "Ilimitadas")
                            )

                            comparativoList.forEach { (item, freeVal, proVal) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = item,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1.1f)
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = proVal,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF10B981)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 7. SELOS DE SEGURANÇA
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(Color(0xFF10B981).copy(alpha = 0.12f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = null,
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "Sem Fidelidade",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }

                            VerticalDivider(
                                modifier = Modifier.height(30.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "Ambiente Seguro",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }

                            VerticalDivider(
                                modifier = Modifier.height(30.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(Color(0xFFF59E0B).copy(alpha = 0.12f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "Acesso Imediato",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // 8. DÚVIDAS FREQUENTES (ACCORDION)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Dúvidas Frequentes",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            FaqAccordionItem(
                                question = "Como funciona o cancelamento?",
                                answer = "Você pode cancelar a renovação automática a qualquer momento com apenas 1 clique no aplicativo, sem burocracia e sem falar com atendente."
                            )

                            FaqAccordionItem(
                                question = "Como é realizado o pagamento?",
                                answer = "O pagamento é 100% processado pelo Stripe, líder global em pagamentos online. Aceitamos cartões de crédito e Pix com liberação imediata."
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
fun FaqAccordionItem(question: String, answer: String) {
    var isExpanded by remember { mutableStateOf(false) }
    val rotationState by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f, label = "faq_rotation")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { isExpanded = !isExpanded }
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = question,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(rotationState)
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Text(
                text = answer,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, end = 8.dp)
            )
        }
    }
}

@Composable
fun SubscriptionDetailRow(label: String, value: String, icon: ImageVector) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                fontSize = 12.5.sp,
                maxLines = 1,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (label == "Status") {
            val isAtivo = value == "Ativo"
            val badgeBgColor = if (isAtivo) Color(0xFF10B981) else Color(0xFFEF4444)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(badgeBgColor.copy(alpha = 0.15f))
                    .border(1.dp, badgeBgColor.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = value.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeBgColor
                )
            }
        } else if (label == "Renovação Automática") {
            val isAtiva = value.equals("Ativa", ignoreCase = true) || value.equals("Sim", ignoreCase = true)
            val badgeBgColor = if (isAtiva) Color(0xFF10B981) else Color(0xFFEF4444)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(badgeBgColor.copy(alpha = 0.15f))
                    .border(1.dp, badgeBgColor.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = value.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeBgColor
                )
            }
        } else if (label == "Pagamento") {
            val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            val isPixBadge = value.equals("Pix", ignoreCase = true)
            val isBoletoBadge = value.equals("Boleto", ignoreCase = true)
            val isManualOrEmpty = value.contains("Liberado pelo ADM", ignoreCase = true) ||
                value.contains("administrador", ignoreCase = true) ||
                value.contains("Não informado", ignoreCase = true)

            val containerBrush = when {
                isPixBadge -> Brush.horizontalGradient(
                    if (isDark) listOf(Color(0xFF064E3B).copy(alpha = 0.55f), Color(0xFF065F46).copy(alpha = 0.35f))
                    else listOf(Color(0xFFECFDF5), Color(0xFFF0FDF4))
                )
                isBoletoBadge -> Brush.horizontalGradient(
                    if (isDark) listOf(Color(0xFF78350F).copy(alpha = 0.45f), Color(0xFF451A03).copy(alpha = 0.35f))
                    else listOf(Color(0xFFFFFBEB), Color(0xFFFEF3C7).copy(alpha = 0.55f))
                )
                isManualOrEmpty -> Brush.horizontalGradient(
                    if (isDark) listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                    else listOf(Color(0xFFF1F5F9), Color(0xFFF8FAFC))
                )
                else -> Brush.horizontalGradient(
                    if (isDark) listOf(Color(0xFF1E293B), Color(0xFF172554).copy(alpha = 0.7f))
                    else listOf(Color(0xFFEFF6FF), Color(0xFFF8FAFC))
                )
            }
            val borderColor = when {
                isPixBadge -> Color(0xFF10B981).copy(alpha = 0.38f)
                isBoletoBadge -> Color(0xFFF59E0B).copy(alpha = 0.38f)
                isManualOrEmpty -> if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            }
            val iconChipBg = when {
                isPixBadge -> Color(0xFF10B981).copy(alpha = 0.16f)
                isBoletoBadge -> Color(0xFFF59E0B).copy(alpha = 0.16f)
                isManualOrEmpty -> if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            }
            val iconTint = when {
                isPixBadge -> if (isDark) Color(0xFF34D399) else Color(0xFF047857)
                isBoletoBadge -> if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
                isManualOrEmpty -> if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
                else -> MaterialTheme.colorScheme.primary
            }
            val textColor = when {
                isPixBadge -> if (isDark) Color(0xFF6EE7B7) else Color(0xFF065F46)
                isBoletoBadge -> if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E)
                isManualOrEmpty -> if (isDark) Color(0xFFE2E8F0) else Color(0xFF334155)
                else -> if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(containerBrush, RoundedCornerShape(10.dp))
                    .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                    .padding(start = 6.dp, end = 10.dp, top = 5.dp, bottom = 5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(iconChipBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(13.dp)
                    )
                }
                if (!isPixBadge && !isBoletoBadge && !isManualOrEmpty && value.contains("••••")) {
                    val parts = value.split("••••", limit = 2)
                    val brandPart = parts.getOrNull(0)?.trim().orEmpty()
                    val digitsPart = parts.getOrNull(1)?.trim().orEmpty()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (brandPart.isNotEmpty()) {
                            Text(
                                text = brandPart,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textColor
                            )
                        }
                        Text(
                            text = "•••• $digitsPart",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    Text(
                        text = value,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
            }
        } else {
            Text(
                text = value,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun HistoricoAssinaturasEntryCard(
    jaFoiPremium: Boolean,
    premiumAtivo: Boolean,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .testTag("btn_historico_assinaturas"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (jaFoiPremium && !premiumAtivo) {
                Color(0xFFF59E0B).copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Histórico de Pagamentos",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (jaFoiPremium && !premiumAtivo) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFF59E0B).copy(alpha = if (isDark) 0.22f else 0.14f)
                        ) {
                            Text(
                                text = "EX-PRO",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = if (jaFoiPremium && !premiumAtivo) {
                        "Você já foi PRO: consulte sua assinatura e pagamentos anteriores"
                    } else {
                        "Veja sua assinatura atual e os pagamentos compensados"
                    },
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 15.sp
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Abrir histórico de pagamentos",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

