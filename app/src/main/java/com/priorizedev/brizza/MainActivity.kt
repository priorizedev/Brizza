package com.priorizedev.brizza

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.core.view.WindowCompat
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import com.priorizedev.brizza.data.model.AppConfig
import com.priorizedev.brizza.BuildConfig
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.priorizedev.brizza.ui.components.PrimeirosPassosModal
import com.priorizedev.brizza.ui.screens.*
import com.priorizedev.brizza.ui.screens.OrdemServicoDetalhesScreen
import com.priorizedev.brizza.ui.theme.MyApplicationTheme
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: ClimaGestViewModel by viewModels {
        ClimaGestViewModelFactory((application as ClimaGestApp).repository, this)
    }

    private val navEventChannel = kotlinx.coroutines.channels.Channel<String>(kotlinx.coroutines.channels.Channel.BUFFERED)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleDeepLink(intent)
        enableEdgeToEdge()
        // Checagem de versão e manutenção centralizada ao abrir o app
        viewModel.checkAppVersionAndMaintenance()
        setContent {
            val userThemeSelection by viewModel.themeState.collectAsState()
            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            var forceLightRoute by remember {
                mutableStateOf(!viewModel.isLoggedIn.value && viewModel.resetPasswordToken.value.isNullOrBlank())
            }
            val isDarkTheme = if (forceLightRoute) {
                false
            } else {
                userThemeSelection ?: systemDark
            }
            MyApplicationTheme(darkTheme = isDarkTheme) {
                MainContainer(
                    viewModel = viewModel,
                    navEvents = navEventChannel,
                    isDarkTheme = isDarkTheme,
                    onForceLightRouteChange = { forceLightRoute = it }
                )
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLink(intent)
    }

    private fun extractEmailFromJwt(token: String): String? {
        return try {
            val parts = token.split(".")
            if (parts.size >= 2) {
                val decoded = String(
                    android.util.Base64.decode(
                        parts[1],
                        android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP
                    )
                )
                val json = org.json.JSONObject(decoded)
                json.optString("email").takeIf { it.isNotBlank() }
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun handleDeepLink(intent: android.content.Intent?) {
        val data = intent?.data ?: return
        val uriString = data.toString()
        val fragment = data.fragment ?: ""
        val fullSearch = "$uriString#$fragment"

        // 1. Deep Link para recuperação de senha (ex: brizza://reset-password, brizza://auth/callback, supabase.co/auth/v1/verify, etc.)
        val isRecovery = data.host == "reset-password" ||
                data.path?.contains("reset-password") == true ||
                data.path?.contains("recovery") == true ||
                data.path?.contains("verify") == true ||
                uriString.contains("reset-password") ||
                uriString.contains("type=recovery") ||
                uriString.contains("auth/v1/verify") ||
                data.host?.contains("supabase.co") == true ||
                fullSearch.contains("access_token") ||
                fullSearch.contains("token=") ||
                fullSearch.contains("code=") ||
                fullSearch.contains("token_hash=")

        if (isRecovery) {
            val tokenRegex = Regex("(?:access_token|code|token_hash|token)=([^&#]+)")
            val match = tokenRegex.find(fullSearch)
            val rawToken = match?.groupValues?.get(1)
                ?: data.getQueryParameter("access_token")
                ?: data.getQueryParameter("code")
                ?: data.getQueryParameter("token")
                ?: data.getQueryParameter("token_hash")
                ?: ""
            val extractedToken = if (rawToken.isNotBlank()) {
                try { android.net.Uri.decode(rawToken) } catch (_: Exception) { rawToken }
            } else ""

            val emailRegex = Regex("(?:email)=([^&#]+)")
            val emailMatch = emailRegex.find(fullSearch)
            val rawEmail = emailMatch?.groupValues?.get(1)
                ?: data.getQueryParameter("email")
            var extractedEmail = if (!rawEmail.isNullOrBlank()) {
                try { android.net.Uri.decode(rawEmail) } catch (_: Exception) { rawEmail }
            } else null

            if (extractedEmail.isNullOrBlank() && extractedToken.isNotBlank()) {
                extractedEmail = extractEmailFromJwt(extractedToken)
            }
            val tokenToSave = extractedToken.ifBlank { if (uriString.contains("verify")) uriString else null }
            viewModel.setResetPasswordData(tokenToSave, extractedEmail)
            viewModel.setPendingDeepLinkNavigation("reset_password")
            navEventChannel.trySend("reset_password")
            return
        }

        // 2. Deep Link para Equipamentos (QR Code escaneado ou link https://brizza.app/equipamento/...)
        val isEquipmentLink = uriString.contains("/equipamento/") ||
                uriString.startsWith("brizza://equipamento/") ||
                (uriString.contains("brizza.app") && uriString.contains("id="))

        if (isEquipmentLink) {
            val equipId = com.priorizedev.brizza.util.QrCodeUtils.extractEquipmentIdFromQr(uriString)
            if (equipId.isNotBlank()) {
                viewModel.setDeepLinkEquipamentoId(equipId)
                return
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.registrarAcesso()
        if (viewModel.isLoggedIn.value) {
            viewModel.verificarAssinaturaStripe()
        }
    }

}

@Composable
fun MainContainer(
    viewModel: ClimaGestViewModel,
    navEvents: kotlinx.coroutines.channels.Channel<String>? = null,
    isDarkTheme: Boolean = false,
    onForceLightRouteChange: (Boolean) -> Unit = {}
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(currentRoute) {
        if (currentRoute != null) {
            onForceLightRouteChange(currentRoute == "login" || currentRoute == "register")
        }
    }

    val isLoggedIn by viewModel.isLoggedIn.collectAsState()
    val showPrimeirosPassosModal by viewModel.showPrimeirosPassosModal.collectAsState()
    val limitationMessage by viewModel.limitationMessage.collectAsState()
    val deepLinkEquipamentoId by viewModel.deepLinkEquipamentoId.collectAsState()

    val isMaintenanceActive by viewModel.isMaintenanceActive.collectAsState()
    val isUpdateDialogVisible by viewModel.isUpdateDialogVisible.collectAsState()
    val appConfig by viewModel.appConfig.collectAsState()
    val isCheckingStatus by viewModel.isCheckingVersionOrMaintenance.collectAsState()
    val resetPasswordToken by viewModel.resetPasswordToken.collectAsState()
    val pendingDeepLinkRoute by viewModel.pendingDeepLinkNavigation.collectAsState()
    val userAccountType by viewModel.userAccountType.collectAsState()
    val homeDestination = if (userAccountType.equals("CLIENTE", ignoreCase = true)) "painel_cliente" else "dashboard"

    val containerView = LocalView.current
    val isHeaderlessRoute = isMaintenanceActive || currentRoute in setOf("login", "register", "reset_password", "dashboard")
    if (!containerView.isInEditMode && isHeaderlessRoute) {
        SideEffect {
            val window = (containerView.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = Color.Transparent.toArgb()
                WindowCompat.getInsetsController(window, containerView).isAppearanceLightStatusBars = !isDarkTheme
            }
        }
    }

    // Rota inicial lembrada para arranque direto em Deep Link sem flicker
    val initialStartDestination = remember {
        if (viewModel.isLoggedIn.value) {
            if (viewModel.userAccountType.value.equals("CLIENTE", ignoreCase = true)) "painel_cliente" else "dashboard"
        } else if (viewModel.pendingDeepLinkNavigation.value == "reset_password" || !viewModel.resetPasswordToken.value.isNullOrBlank()) "reset_password"
        else "login"
    }

    // Consome eventos de navegação imediatos garantidos (Deep Links de e-mail / push)
    LaunchedEffect(Unit) {
        if (navEvents != null) {
            for (route in navEvents) {
                try {
                    if (currentRoute != route) {
                        navController.navigate(route) {
                            launchSingleTop = true
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("MainActivity", "Erro ao navegar para $route via evento: ${e.message}")
                }
            }
        }
    }

    // Redirecionamento de fallback por estado persistente
    LaunchedEffect(pendingDeepLinkRoute) {
        val route = pendingDeepLinkRoute ?: return@LaunchedEffect
        try {
            if (currentRoute != route) {
                navController.navigate(route) {
                    launchSingleTop = true
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Erro ao navegar para $route via estado: ${e.message}")
        }
    }

    // Tela cheia de manutenção bloqueia todo acesso ao app se ativada
    if (isMaintenanceActive) {
        MaintenanceScreen(
            config = appConfig,
            isChecking = isCheckingStatus,
            onRecheck = { viewModel.checkAppVersionAndMaintenance(force = true) }
        )
        return
    }

    // Diálogo de atualização se houver versão mais recente
    if (isUpdateDialogVisible && appConfig != null) {
        AppUpdateDialog(
            config = appConfig!!,
            onDismiss = { viewModel.dismissUpdateDialog() }
        )
    }

    // Redirecionamento automático quando QR Code é lido externamente via Deep Link
    LaunchedEffect(deepLinkEquipamentoId, isLoggedIn) {
        if (deepLinkEquipamentoId != null && isLoggedIn) {
            val targetId = deepLinkEquipamentoId!!
            viewModel.clearDeepLinkEquipamentoId()
            navController.navigate("equipamento_detalhes/$targetId") {
                launchSingleTop = true
            }
        }
    }

    // Redirecionamento automático de sessão (para login ao deslogar, ou para homeDestination se sessão ativa for restaurada)
    LaunchedEffect(isLoggedIn, currentRoute, homeDestination) {
        if (!isLoggedIn && currentRoute != null && currentRoute != "login" && currentRoute != "register" && currentRoute != "reset_password") {
            navController.navigate("login") {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        } else if (isLoggedIn && currentRoute == "login") {
            navController.navigate(homeDestination) {
                popUpTo("login") { inclusive = true }
                launchSingleTop = true
            }
        } else if (isLoggedIn && homeDestination == "painel_cliente" && currentRoute == "dashboard") {
            navController.navigate("painel_cliente") {
                popUpTo("dashboard") { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    if (limitationMessage != null) {
        val rawMessage = limitationMessage!!
        val cleanedMessage = remember(rawMessage) {
            rawMessage
                .removePrefix("Limite do Plano FREE!")
                .trim()
                .ifBlank { rawMessage }
        }

        Dialog(
            onDismissRequest = { viewModel.clearLimitationMessage() }
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("free_plan_limitation_dialog"),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDarkTheme) Color(0xFF0F172A) else Color.White
                ),
                border = BorderStroke(
                    1.dp,
                    if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFE2E8F0)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header Banner com Degradê Azul Elegante (Padrão Modelo 8)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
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
                        // Elementos decorativos sutis de luz
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 28.dp, y = (-26).dp)
                                .size(110.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset(x = (-22).dp, y = 26.dp)
                                .size(84.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF023E8A).copy(alpha = 0.25f))
                        )

                        // Botão fechar discreto no canto superior direito
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.clearLimitationMessage() },
                            color = Color.White.copy(alpha = 0.16f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Fechar",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Ícone central com halo luminoso
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                )
                                Surface(
                                    modifier = Modifier.size(50.dp),
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.22f),
                                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.45f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.WorkspacePremium,
                                            contentDescription = null,
                                            tint = Color(0xFFFDE047),
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }

                            // Selo PRO
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFFFDE047),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "PLANO GRATUITO • UPGRADE PRO",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp,
                                        color = Color.White
                                    )
                                }
                            }

                            Text(
                                text = "Desbloqueie Todo o Potencial",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Linha degradê fina de acabamento (estilo Modelo 8)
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

                    // Corpo da mensagem e benefícios
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Caixa de destaque com a mensagem específica do limite atingido
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.85f) else Color(0xFFF0F9FF),
                            border = BorderStroke(
                                1.dp,
                                if (isDarkTheme) Color(0xFF334155) else Color(0xFFBAE6FD)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(11.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(32.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isDarkTheme) Color(0xFF0284C7).copy(alpha = 0.25f) else Color(0xFFE0F2FE)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = cleanedMessage,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Mini pílulas de benefícios PRO
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "Cadastros, Laudos, Orçamentos e PMOC ilimitados",
                                "Fotos nas OS, Leitor IA, QR Codes e Portal do Cliente"
                            ).forEach { benefit ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = benefit,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF475569)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        // Botão Principal CTA com Degradê
                        Button(
                            onClick = {
                                viewModel.clearLimitationMessage()
                                navController.navigate("stripe_subscriptions") {
                                    popUpTo("dashboard") { saveState = true }
                                    launchSingleTop = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF0189FB),
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = Color(0xFFFDE047),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Conhecer o Plano PREMIUM",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        // Botão Secundário Discreto
                        TextButton(
                            onClick = { viewModel.clearLimitationMessage() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Agora não, continuar no gratuito",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                            )
                        }
                    }
                }
            }
        }
    }

    var hideMainBottomBar by remember { mutableStateOf(false) }
    LaunchedEffect(currentRoute) {
        if (currentRoute?.startsWith("laudos") != true) {
            hideMainBottomBar = false
        }
    }

    // Top-level routes that display bottom navigation bar
    val isRootTab = currentRoute == "dashboard" || 
                    currentRoute == "clientes" || 
                    (currentRoute?.startsWith("ordens_servico") == true) || 
                    (currentRoute?.startsWith("laudos") == true)
    val isSubScreenOrDetails = currentRoute?.startsWith("ordem_detalhes") == true ||
                               currentRoute?.startsWith("ordem_form") == true ||
                               currentRoute?.startsWith("cliente_detalhes") == true ||
                               currentRoute?.startsWith("equipamento_detalhes") == true ||
                               currentRoute?.startsWith("ambiente_detalhes") == true ||
                               currentRoute?.startsWith("tecnico_detalhes") == true ||
                               currentRoute?.startsWith("stripe_subscriptions") == true ||
                               currentRoute?.startsWith("historico_assinaturas") == true ||
                               currentRoute?.startsWith("relatorio") == true ||
                               currentRoute?.startsWith("calendario") == true
    val showBottomBar = isLoggedIn && isRootTab && !isSubScreenOrDetails && !hideMainBottomBar && !userAccountType.equals("CLIENTE", ignoreCase = true) && currentRoute != "painel_cliente"

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.navigationBars,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                        )
                ) {
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Dashboard, contentDescription = "Central") },
                        label = { Text("Central", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        selected = currentRoute == "dashboard",
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        onClick = {
                            if (currentRoute != "dashboard") {
                                navController.navigate("dashboard") {
                                    popUpTo("dashboard") { inclusive = false }
                                }
                            }
                        }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.People, contentDescription = "Clientes") },
                        label = { Text("Clientes", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        selected = currentRoute == "clientes" || currentRoute?.startsWith("cliente_detalhes") == true,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        onClick = {
                            if (currentRoute != "clientes") {
                                navController.navigate("clientes") {
                                    popUpTo("dashboard")
                                }
                            }
                        }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Assignment, contentDescription = "Ordens") },
                        label = { Text("Ordens", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        selected = currentRoute?.startsWith("ordens_servico") == true,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        onClick = {
                            if (currentRoute?.startsWith("ordens_servico") != true) {
                                navController.navigate("ordens_servico") {
                                    popUpTo("dashboard")
                                }
                            }
                        }
                    )
                    val currentDocumentosSection = navBackStackEntry?.arguments?.getString("section").orEmpty()
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Folder, contentDescription = "Documentos") },
                        label = { Text("Docum.", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        selected = currentRoute?.startsWith("laudos") == true,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        onClick = {
                            if (currentRoute?.startsWith("laudos") != true || currentDocumentosSection.isNotEmpty()) {
                                navController.navigate("laudos") {
                                    popUpTo("dashboard")
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = initialStartDestination,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable("login") {
                LoginScreen(
                    viewModel = viewModel,
                    onLoginSuccess = {
                        val dest = if (viewModel.userAccountType.value.equals("CLIENTE", ignoreCase = true)) "painel_cliente" else "dashboard"
                        navController.navigate(dest) {
                            popUpTo("login") { inclusive = true }
                        }
                    },
                    onNavigateToRegister = {
                        navController.navigate("register")
                    },
                    onNavigateToResetPassword = {
                        navController.navigate("reset_password")
                    }
                )
            }

            composable("reset_password") {
                ResetPasswordScreen(
                    viewModel = viewModel,
                    onBackToLogin = {
                        viewModel.clearResetPasswordToken()
                        viewModel.clearPendingDeepLinkNavigation()
                        if (viewModel.isLoggedIn.value) {
                            val dest = if (viewModel.userAccountType.value.equals("CLIENTE", ignoreCase = true)) "painel_cliente" else "dashboard"
                            navController.navigate(dest) {
                                popUpTo("reset_password") { inclusive = true }
                            }
                        } else {
                            navController.navigate("login") {
                                popUpTo("reset_password") { inclusive = true }
                            }
                        }
                    }
                )
            }

            composable("register") {
                RegisterScreen(
                    viewModel = viewModel,
                    onRegisterSuccess = {
                        val dest = if (viewModel.userAccountType.value.equals("CLIENTE", ignoreCase = true)) "painel_cliente" else "dashboard"
                        navController.navigate(dest) {
                            popUpTo("register") { inclusive = true }
                        }
                    },
                    onNavigateToLogin = {
                        navController.navigate("login") {
                            popUpTo("register") { inclusive = true }
                        }
                    }
                )
            }

            composable("painel_cliente") {
                ClientPortalSandboxScreen(
                    viewModel = viewModel,
                    isDirectClientSession = true,
                    onBackToTestArea = {
                        viewModel.logout()
                    }
                )
            }

            composable("dashboard") {
                DashboardScreen(
                    viewModel = viewModel,
                    onNavigateToSection = { section ->
                        navController.navigate(section)
                    }
                )
            }
            
            composable("clientes") {
                ClientesScreen(
                    viewModel = viewModel,
                    onNavigateToDetails = { id ->
                        navController.navigate("cliente_detalhes/$id")
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            
            composable(
                route = "cliente_detalhes/{clienteId}",
                arguments = listOf(navArgument("clienteId") { type = NavType.StringType })
            ) { backStackEntry ->
                val clienteId = backStackEntry.arguments?.getString("clienteId") ?: ""
                ClienteDetalhesScreen(
                    clienteId = clienteId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToAmbienteDetails = { id ->
                        navController.navigate("ambiente_detalhes/$id")
                    },
                    onNavigateToEquipamentoDetails = { id ->
                        navController.navigate("equipamento_detalhes/$id")
                    },
                    onNavigateToOrdemForm = { eId ->
                        navController.navigate("ordem_form?ordemId=0&equipamentoId=$eId")
                    },
                    onNavigateToOrdemDetails = { id ->
                        navController.navigate("ordem_detalhes/$id")
                    }
                )
            }

            composable(
                route = "ambiente_detalhes/{ambienteId}",
                arguments = listOf(navArgument("ambienteId") { type = NavType.StringType })
            ) { backStackEntry ->
                val ambienteId = backStackEntry.arguments?.getString("ambienteId") ?: ""
                AmbienteDetalhesScreen(
                    ambienteId = ambienteId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToEquipamentoDetails = { id ->
                        navController.navigate("equipamento_detalhes/$id")
                    },
                    onNavigateToOrdemForm = { eId ->
                        navController.navigate("ordem_form?ordemId=0&equipamentoId=$eId")
                    }
                )
            }

            composable(
                route = "equipamento_detalhes/{equipamentoId}",
                arguments = listOf(navArgument("equipamentoId") { type = NavType.StringType })
            ) { backStackEntry ->
                val equipamentoId = backStackEntry.arguments?.getString("equipamentoId") ?: ""
                EquipamentoDetalhesScreen(
                    equipamentoId = equipamentoId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToOrdemDetalhes = { id ->
                        navController.navigate("ordem_detalhes/$id")
                    },
                    onNavigateToOrdensServico = {
                        navController.navigate("ordens_servico")
                    }
                )
            }
            
            composable(
                route = "ordens_servico?filter={filter}",
                arguments = listOf(navArgument("filter") { defaultValue = "" })
            ) { backStackEntry ->
                val filter = backStackEntry.arguments?.getString("filter") ?: ""
                OrdensServicoScreen(
                    viewModel = viewModel,
                    initialFilter = filter,
                    onNavigateToDetails = { id ->
                        navController.navigate("ordem_detalhes/$id")
                    },
                    onNavigateToOrdemForm = { oId, eId ->
                        navController.navigate("ordem_form?ordemId=${oId ?: "0"}&equipamentoId=${eId ?: "0"}")
                    },
                    onNavigateToCalendario = {
                        navController.navigate("calendario")
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            
            composable(
                route = "ordem_detalhes/{ordemId}",
                arguments = listOf(navArgument("ordemId") { type = NavType.StringType })
            ) { backStackEntry ->
                val ordemId = backStackEntry.arguments?.getString("ordemId") ?: ""
                OrdemServicoDetalhesScreen(
                    ordemId = ordemId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToClientDetails = { id: String ->
                        navController.navigate("cliente_detalhes/$id")
                    },
                    onNavigateToEditarOrdem = { id: String ->
                        navController.navigate("ordem_form?ordemId=$id&equipamentoId=0")
                    },
                    onNavigateToEquipamentoDetails = { id: String ->
                        navController.navigate("equipamento_detalhes/$id")
                    }
                )
            }

            composable(
                route = "ordem_form?ordemId={ordemId}&equipamentoId={equipamentoId}&data={data}&chamadoId={chamadoId}",
                arguments = listOf(
                    navArgument("ordemId") {
                        type = NavType.StringType
                        defaultValue = "0"
                    },
                    navArgument("equipamentoId") {
                        type = NavType.StringType
                        defaultValue = "0"
                    },
                    navArgument("data") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("chamadoId") {
                        type = NavType.StringType
                        defaultValue = "0"
                    }
                )
            ) { backStackEntry ->
                val oIdRaw = backStackEntry.arguments?.getString("ordemId") ?: "0"
                val eIdRaw = backStackEntry.arguments?.getString("equipamentoId") ?: "0"
                val dataRaw = backStackEntry.arguments?.getString("data") ?: ""
                val chamadoIdRaw = backStackEntry.arguments?.getString("chamadoId") ?: "0"
                val oId = if (oIdRaw == "0") null else oIdRaw
                val eId = if (eIdRaw == "0") null else eIdRaw
                val chId = if (chamadoIdRaw == "0") null else chamadoIdRaw
                val decodedDate = remember(dataRaw) {
                    if (dataRaw.isBlank()) null else android.net.Uri.decode(dataRaw)
                }
                OrdemFormScreen(
                    ordemId = oId,
                    preselectedEquipamentoId = eId,
                    preselectedDate = decodedDate,
                    chamadoClienteId = chId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("solicitacoes_clientes") {
                SolicitacoesClientesScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToCriarOrdem = { chamadoId, equipamentoId ->
                        navController.navigate("ordem_form?ordemId=0&equipamentoId=${equipamentoId ?: "0"}&data=&chamadoId=$chamadoId")
                    },
                    onNavigateToOrdens = {
                        navController.navigate("ordens_servico")
                    }
                )
            }
            
            composable("pmoc") {
                PmocScreen(
                    viewModel = viewModel,
                    onNavigateToDetails = { id ->
                        navController.navigate("pmoc_visita_detalhes/$id")
                    },
                    onNavigateToCreate = {
                        navController.navigate("pmoc_novo")
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            
            composable("pmoc_novo") {
                PmocCreateWizard(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "pmoc_visita_detalhes/{pmocId}",
                arguments = listOf(navArgument("pmocId") { type = NavType.StringType })
            ) { backStackEntry ->
                val pmocId = backStackEntry.arguments?.getString("pmocId") ?: ""
                PmocVisitaDetalhesScreen(
                    pmocId = pmocId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onStartVisit = { id, visitNum ->
                        navController.navigate("pmoc_visita_execucao/$id/$visitNum")
                    },
                    onOpenCronograma = { id ->
                        navController.navigate("pmoc_cronograma_visitas/$id")
                    },
                    onOpenAssinaturas = { id ->
                        navController.navigate("pmoc_assinaturas/$id")
                    },
                    onOpenVisitDetail = { id, visitaId ->
                        navController.navigate("pmoc_visita_historico_detalhe/$id/$visitaId")
                    }
                )
            }

            composable(
                route = "pmoc_assinaturas/{pmocId}",
                arguments = listOf(navArgument("pmocId") { type = NavType.StringType })
            ) { backStackEntry ->
                val pmocId = backStackEntry.arguments?.getString("pmocId") ?: ""
                PmocAssinaturasScreen(
                    pmocId = pmocId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "pmoc_visita_historico_detalhe/{pmocId}/{visitaId}",
                arguments = listOf(
                    navArgument("pmocId") { type = NavType.StringType },
                    navArgument("visitaId") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val pmocId = backStackEntry.arguments?.getString("pmocId") ?: ""
                val visitaId = backStackEntry.arguments?.getString("visitaId") ?: ""
                PmocVisitaHistoricoDetalheScreen(
                    pmocId = pmocId,
                    visitaId = visitaId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onContinueVisit = { id, visitNum ->
                        navController.navigate("pmoc_visita_execucao/$id/$visitNum")
                    }
                )
            }

            composable(
                route = "pmoc_cronograma_visitas/{pmocId}",
                arguments = listOf(navArgument("pmocId") { type = NavType.StringType })
            ) { backStackEntry ->
                val pmocId = backStackEntry.arguments?.getString("pmocId") ?: ""
                PmocCronogramaVisitasScreen(
                    pmocId = pmocId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onSelectVisit = { id, visitNum ->
                        navController.navigate("pmoc_rotinas_visita/$id/$visitNum")
                    }
                )
            }

            composable(
                route = "pmoc_rotinas_visita/{pmocId}/{visitNumber}",
                arguments = listOf(
                    navArgument("pmocId") { type = NavType.StringType },
                    navArgument("visitNumber") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                val pmocId = backStackEntry.arguments?.getString("pmocId") ?: ""
                val visitNumber = backStackEntry.arguments?.getInt("visitNumber") ?: 1
                PmocCronogramaRotinasScreen(
                    pmocId = pmocId,
                    initialVisitNumber = visitNumber,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "pmoc_visita_execucao/{pmocId}/{visitNumber}",
                arguments = listOf(
                    navArgument("pmocId") { type = NavType.StringType },
                    navArgument("visitNumber") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                val pmocId = backStackEntry.arguments?.getString("pmocId") ?: ""
                val visitNumber = backStackEntry.arguments?.getInt("visitNumber") ?: 1
                PmocVisitaExecucaoScreen(
                    pmocId = pmocId,
                    visitNumber = visitNumber,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onFinishVisit = { navController.popBackStack() }
                )
            }
            
            composable("tecnicos") {
                TecnicosScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToDetails = { id ->
                        navController.navigate("tecnico_detalhes/$id")
                    }
                )
            }

            composable(
                route = "tecnico_detalhes/{tecnicoId}",
                arguments = listOf(navArgument("tecnicoId") { type = NavType.StringType })
            ) { backStackEntry ->
                val tecnicoId = backStackEntry.arguments?.getString("tecnicoId") ?: ""
                TecnicoDetalhesScreen(
                    tecnicoId = tecnicoId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("perfil") {
                PerfilScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToParametros = { navController.navigate("parametros") },
                    onNavigateToStripeSubscriptions = { navController.navigate("stripe_subscriptions") },
                    onNavigateToHistoricoAssinaturas = { navController.navigate("historico_assinaturas") },
                    onNavigateToConfigEmpresa = { navController.navigate("config_empresa") },
                    onNavigateToLaudos = { navController.navigate("laudos") },
                    onNavigateToTestArea = { navController.navigate("test_area") }
                )
            }

            composable("test_area") {
                TestAreaScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToClientes = { clienteId ->
                        if (!clienteId.isNullOrBlank()) {
                            navController.navigate("cliente_detalhes/$clienteId") {
                                launchSingleTop = true
                            }
                        } else {
                            navController.navigate("clientes") {
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }

            composable(
                route = "laudos?section={section}",
                arguments = listOf(navArgument("section") { defaultValue = "" })
            ) { backStackEntry ->
                val section = backStackEntry.arguments?.getString("section")?.takeIf { it.isNotBlank() }
                LaudosScreen(
                    viewModel = viewModel,
                    initialSection = section,
                    onNavigateToPmoc = { navController.navigate("pmoc") },
                    onHideBottomBarChange = { hideMainBottomBar = it },
                    onBack = { navController.popBackStack() }
                )
            }

            composable("servicos") {
                ParametrosScreen(
                    viewModel = viewModel,
                    initialTab = 3,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("config_empresa") {
                ParametrosScreen(
                    viewModel = viewModel,
                    initialTab = 2,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("stripe_subscriptions") {
                StripeSubscriptionsScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToHistoricoAssinaturas = { navController.navigate("historico_assinaturas") }
                )
            }

            composable("historico_assinaturas") {
                HistoricoAssinaturasScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("parametros") {
                ParametrosScreen(
                    viewModel = viewModel,
                    initialTab = 0,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("pecas") {
                ParametrosScreen(
                    viewModel = viewModel,
                    initialTab = 1,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("relatorio") {
                RelatorioScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToDashboard = {
                        navController.navigate("indicadores_dashboard")
                    }
                )
            }

            composable("indicadores_dashboard") {
                IndicadoresDashboardScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("programas") {
                ProgramacaoScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToOrdemId = { id -> navController.navigate("ordem_detalhes/$id") }
                )
            }

            composable("calendario") {
                CalendarioScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToOrdemDetalhes = { id -> navController.navigate("ordem_detalhes/$id") },
                    onNavigateToOrdemForm = { oId, date ->
                        val encodedDate = android.net.Uri.encode(date ?: "")
                        navController.navigate("ordem_form?ordemId=${oId ?: "0"}&equipamentoId=0&data=$encodedDate")
                    }
                )
            }
        }
        }

        // Tela cheia de Primeiros Passos sobreposta diretamente na janela principal (com insets corretos)
        if (showPrimeirosPassosModal && currentRoute != "login" && currentRoute != "register") {
            PrimeirosPassosModal(
                viewModel = viewModel,
                onDismiss = {
                    viewModel.dismissPrimeirosPassosModal()
                },
                onNavigateToClientes = { clienteId ->
                    viewModel.dismissPrimeirosPassosModal()
                    if (!clienteId.isNullOrBlank()) {
                        navController.navigate("cliente_detalhes/$clienteId") {
                            launchSingleTop = true
                        }
                    } else {
                        navController.navigate("clientes") {
                            launchSingleTop = true
                        }
                    }
                }
            )
        }
    }
}

@Composable
fun MaintenanceScreen(
    config: AppConfig?,
    isChecking: Boolean,
    onRecheck: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFFFEF3C7)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = "Manutenção",
                    tint = Color(0xFFD97706),
                    modifier = Modifier.size(46.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFFFFBEB),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFDE68A)),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Text(
                    text = "AVISO DO SISTEMA",
                    color = Color(0xFFB45309),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Text(
                text = "Sistema em Manutenção",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = config?.maintenanceMessage?.ifBlank { null }
                    ?: "Estamos realizando melhorias e atualizações no sistema. Por favor, aguarde alguns instantes e tente novamente.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            val until = config?.maintenanceUntil?.trim().orEmpty()
            if (until.isNotBlank()) {
                Spacer(modifier = Modifier.height(20.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Previsão de retorno: $until",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onRecheck,
                enabled = !isChecking,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(horizontal = 16.dp)
            ) {
                if (isChecking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Verificando status...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Verificar Novamente", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(
                onClick = {
                    (context as? Activity)?.finishAffinity()
                },
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Fechar Aplicativo",
                    color = MaterialTheme.colorScheme.outline,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun AppUpdateDialog(
    config: AppConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .padding(vertical = 12.dp)
                .testTag("dialog_app_update"),
            shape = RoundedCornerShape(32.dp),
            color = if (isDark) Color(0xFF111827) else Color.White,
            tonalElevation = 12.dp,
            shadowElevation = 24.dp,
            border = androidx.compose.foundation.BorderStroke(
                width = 1.5.dp,
                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                    colors = if (isDark) listOf(
                        Color(0xFF38BDF8).copy(alpha = 0.4f),
                        Color(0xFF1E293B).copy(alpha = 0.2f),
                        Color(0xFF38BDF8).copy(alpha = 0.1f)
                    ) else listOf(
                        Color(0xFF38BDF8).copy(alpha = 0.5f),
                        Color(0xFFE2E8F0),
                        Color(0xFF0284C7).copy(alpha = 0.2f)
                    )
                )
            )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Top Hero Header Banner com gradiente e elementos decorativos
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                colors = if (isDark) listOf(
                                    Color(0xFF1E293B),
                                    Color(0xFF111827)
                                ) else listOf(
                                    Color(0xFFE0F2FE),
                                    Color(0xFFF0F9FF),
                                    Color.White
                                )
                            )
                        )
                        .padding(top = 28.dp, bottom = 20.dp, start = 20.dp, end = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Círculos de brilho decorativos de fundo
                    Box(
                        modifier = Modifier
                            .size(140.dp)
                            .offset(y = (-20).dp)
                            .background(
                                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF38BDF8).copy(alpha = if (isDark) 0.25f else 0.35f),
                                        Color.Transparent
                                    )
                                ),
                                shape = CircleShape
                            )
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Ícone do App em Squircle com brilho
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color.Unspecified,
                            shadowElevation = 12.dp,
                            modifier = Modifier
                                .size(72.dp)
                                .background(
                                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF0284C7),
                                            Color(0xFF2563EB)
                                        )
                                    ),
                                    shape = RoundedCornerShape(22.dp)
                                )
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Pill Badge de Atualização (sem ícone de estrelinhas)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isDark) Color(0xFF0284C7).copy(alpha = 0.2f) else Color(0xFFE0F2FE),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                Color(0xFF0284C7).copy(alpha = 0.4f)
                            )
                        ) {
                            Text(
                                text = "NOVA ATUALIZAÇÃO DISPONÍVEL",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.1.sp,
                                color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "O Brizza evoluiu!",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Uma versão mais rápida, segura e moderna está pronta para você.",
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Card Comparativo de Versão
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Versão Atual
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = "INSTALADA",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // Seta Indicadora de Transição
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                            colors = listOf(
                                                Color(0xFF0284C7).copy(alpha = 0.15f),
                                                Color(0xFF2563EB).copy(alpha = 0.15f)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // Nova Versão
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "NOVA VERSÃO",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.Unspecified,
                                    modifier = Modifier.background(
                                        brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                            colors = listOf(
                                                Color(0xFF0284C7),
                                                Color(0xFF2563EB)
                                            )
                                        ),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                ) {
                                    Text(
                                        text = "v${config.latestVersion}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Seção de Changelog com Cards de Novidades
                    val changelogLines = remember(config.changelog) {
                        val rawText = config.changelog.ifBlank {
                            "• Otimização do desempenho de sincronização em nuvem e offline.\n" +
                            "• Novo design moderno da ficha de equipamentos e formulário de clientes.\n" +
                            "• Melhorias de estabilidade, usabilidade e correções gerais."
                        }
                        rawText.split("\n")
                            .map { it.trim().removePrefix("•").removePrefix("-").trim() }
                            .filter { it.isNotEmpty() }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "NOVIDADES DESTA VERSÃO",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Lista de Recursos / Correções em Micro-Cards Modernos
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            changelogLines.take(4).forEach { line ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isDark) Color(0xFF0F172A) else Color(0xFFF1F5F9),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isDark) Color(0xFF10B981).copy(alpha = 0.2f)
                                                    else Color(0xFF10B981).copy(alpha = 0.15f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = Color(0xFF10B981),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }

                                        Text(
                                            text = line,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            lineHeight = 17.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Ações principais
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                onDismiss()
                                val targetUrl = config.downloadUrl.ifBlank {
                                    "https://play.google.com/store/apps/details?id=com.priorizedev.brizza"
                                }
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.priorizedev.brizza"))
                                        context.startActivity(intent)
                                    } catch (e2: Exception) {
                                        // Ignora se não houver navegador disponível
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Unspecified),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .background(
                                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFF0284C7),
                                            Color(0xFF2563EB)
                                        )
                                    ),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .testTag("btn_atualizar_app")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDownload,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ATUALIZAR AGORA (v${config.latestVersion})",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                letterSpacing = 0.5.sp
                            )
                        }

                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_lembrar_mais_tarde")
                        ) {
                            Text(
                                text = "Lembrar Mais Tarde",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}

