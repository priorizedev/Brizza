package com.priorizedev.brizza.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.priorizedev.brizza.R
import com.priorizedev.brizza.ui.theme.AppPrimary
import com.priorizedev.brizza.ui.theme.AppPrimaryDeep
import com.priorizedev.brizza.ui.theme.AppPrimaryLight
import com.priorizedev.brizza.ui.theme.LightBorder
import com.priorizedev.brizza.ui.theme.LightTextPrimary
import com.priorizedev.brizza.ui.theme.LightTextSecondary
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import kotlinx.coroutines.delay

private val AuthLightColorScheme = lightColorScheme(
    primary = AppPrimary,
    onPrimary = Color.White,
    primaryContainer = AppPrimaryLight,
    onPrimaryContainer = AppPrimaryDeep,
    background = Color.White,
    onBackground = LightTextPrimary,
    surface = Color.White,
    onSurface = LightTextPrimary,
    surfaceVariant = AppPrimaryLight,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorder
)

@Composable
private fun BrizzaLightAuthTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AuthLightColorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content
    )
}

@Composable
private fun brizzaAuthFieldColors(): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        unfocusedContainerColor = Color.White,
        focusedContainerColor = Color.White,
        unfocusedBorderColor = Color(0xFFE2E8F0),
        focusedBorderColor = AppPrimary,
        unfocusedLabelColor = Color(0xFF64748B),
        focusedLabelColor = AppPrimary,
        unfocusedTextColor = Color(0xFF0F172A),
        focusedTextColor = Color(0xFF0F172A),
        cursorColor = AppPrimary
    )

@Composable
private fun AuthFeedbackCard(
    message: String?,
    isError: Boolean,
    onDismiss: () -> Unit,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(120)),
        modifier = modifier
    ) {
        val containerColor = if (isError) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.92f)
        } else {
            Color(0xFFECFDF5)
        }
        val contentColor = if (isError) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            Color(0xFF065F46)
        }
        val borderColor = if (isError) {
            MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
        } else {
            Color(0xFF10B981).copy(alpha = 0.45f)
        }

        Surface(
            color = containerColor,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onActionClick != null) Modifier.clickable { onActionClick() } else Modifier
                )
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = message.orEmpty(),
                    color = contentColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fechar",
                        tint = contentColor.copy(alpha = 0.75f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthHeaderRow(
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_brizza_auth),
            contentDescription = "Logo Brizza",
            modifier = Modifier.size(64.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A),
                lineHeight = 32.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = AppPrimary
            )
        }
    }
}

@Composable
fun LoginScreen(
    viewModel: ClimaGestViewModel,
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToResetPassword: () -> Unit = {}
) {
    BrizzaLightAuthTheme {
        val context = LocalContext.current
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current

        val prefillEmail by viewModel.prefillLoginEmail.collectAsState()
        val reloginNotice by viewModel.reloginNoticeMessage.collectAsState()

        var email by remember { mutableStateOf(prefillEmail) }
        var senha by remember { mutableStateOf("") }
        var senhaVisible by remember { mutableStateOf(false) }
        var isLoading by remember { mutableStateOf(false) }
        var feedbackMessage by remember { mutableStateOf<String?>(null) }
        var feedbackIsError by remember { mutableStateOf(false) }
        var showForgotPasswordDialog by remember { mutableStateOf(false) }
        var recoverEmail by remember { mutableStateOf("") }
        var isRecovering by remember { mutableStateOf(false) }

        LaunchedEffect(prefillEmail) {
            if (email.isBlank() && prefillEmail.isNotBlank()) {
                email = prefillEmail
            }
        }

        LaunchedEffect(feedbackMessage) {
            if (feedbackMessage != null) {
                delay(4000)
                feedbackMessage = null
            }
        }

        fun submitLogin() {
            if (email.isBlank() || senha.isBlank()) {
                feedbackIsError = true
                feedbackMessage = "Por favor, digite seu e-mail e sua senha."
            } else {
                focusManager.clearFocus()
                keyboardController?.hide()
                feedbackMessage = null
                viewModel.clearReloginNotice()
                isLoading = true
                viewModel.loginUser(email.trim(), senha.trim()) { success, msg ->
                    isLoading = false
                    if (success) {
                        onLoginSuccess()
                    } else {
                        feedbackIsError = true
                        feedbackMessage = msg
                    }
                }
            }
        }

        val screenBg = Color.White
        val cardBg = Color(0xFFEBF5FF)
        val cardBorder = Color(0xFFD6E9FF)
        val fieldColors = brizzaAuthFieldColors()

        Scaffold(
            containerColor = screenBg,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(12.dp))

                    AuthHeaderRow(
                        title = "Brizza",
                        subtitle = "Gestão de climatização"
                    )

                    Spacer(modifier = Modifier.height(36.dp))

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, cardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Acesse sua conta",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )

                            val activeBannerMessage = feedbackMessage ?: reloginNotice
                            val activeBannerIsError = if (feedbackMessage != null) feedbackIsError else false
                            AuthFeedbackCard(
                                message = activeBannerMessage,
                                isError = activeBannerIsError,
                                onDismiss = {
                                    if (feedbackMessage != null) {
                                        feedbackMessage = null
                                    } else {
                                        viewModel.clearReloginNotice()
                                    }
                                },
                                onActionClick = if (!activeBannerIsError && activeBannerMessage?.contains("Redefinir", ignoreCase = true) == true) {
                                    onNavigateToResetPassword
                                } else null
                            )

                            OutlinedTextField(
                                value = email,
                                onValueChange = {
                                    email = it
                                    feedbackMessage = null
                                },
                                label = { Text("E-mail") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Email,
                                        contentDescription = null,
                                        tint = AppPrimary
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_email_input")
                            )

                            Column {
                                OutlinedTextField(
                                    value = senha,
                                    onValueChange = {
                                        senha = it
                                        feedbackMessage = null
                                    },
                                    label = { Text("Senha") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = AppPrimary
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { senhaVisible = !senhaVisible }) {
                                            Icon(
                                                imageVector = if (senhaVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = if (senhaVisible) "Ocultar senha" else "Mostrar senha",
                                                tint = Color(0xFF475569)
                                            )
                                        }
                                    },
                                    visualTransformation = if (senhaVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { submitLogin() }
                                    ),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_password_input")
                                )

                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    TextButton(
                                        onClick = {
                                            recoverEmail = email.trim()
                                            showForgotPasswordDialog = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("forgot_password_button")
                                    ) {
                                        Text(
                                            text = "Esqueci minha senha",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppPrimary
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = { submitLogin() },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AppPrimary,
                                    contentColor = Color.White,
                                    disabledContainerColor = AppPrimary.copy(alpha = 0.6f),
                                    disabledContentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("login_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.White,
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Text(
                                        text = "Entrar",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Não tem uma conta?",
                            fontSize = 14.sp,
                            color = Color(0xFF64748B)
                        )
                        TextButton(
                            onClick = onNavigateToRegister,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("navigate_register_button")
                        ) {
                            Text(
                                text = "Cadastre-se",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppPrimary
                            )
                        }
                    }
                }
            }

            if (showForgotPasswordDialog) {
                AlertDialog(
                    onDismissRequest = { if (!isRecovering) showForgotPasswordDialog = false },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.LockReset,
                            contentDescription = null,
                            tint = AppPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    },
                    title = {
                        Text(
                            text = "Recuperar Senha",
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Informe seu e-mail cadastrado para receber o link de redefinição de senha.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            OutlinedTextField(
                                value = recoverEmail,
                                onValueChange = { recoverEmail = it },
                                label = { Text("E-mail cadastrado") },
                                placeholder = { Text("exemplo@email.com") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Email,
                                        contentDescription = null,
                                        tint = AppPrimary
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Done
                                ),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recover_password_email_input")
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (recoverEmail.isBlank() || !recoverEmail.contains("@")) {
                                    Toast.makeText(context, "Por favor, digite um e-mail válido.", Toast.LENGTH_SHORT).show()
                                } else {
                                    isRecovering = true
                                    viewModel.recuperarSenha(recoverEmail) { success, msg ->
                                        isRecovering = false
                                        if (success) {
                                            showForgotPasswordDialog = false
                                            feedbackIsError = false
                                            feedbackMessage = "Link enviado! Abra seu e-mail e clique no botão 'Redefinir minha senha' para criar sua nova senha."
                                        } else {
                                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }
                            },
                            enabled = !isRecovering,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppPrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("send_recovery_email_button")
                        ) {
                            if (isRecovering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Enviar Link", fontWeight = FontWeight.Bold)
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { showForgotPasswordDialog = false },
                            enabled = !isRecovering,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Cancelar")
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    containerColor = Color.White
                )
            }
        }
    }
    }
}

@Composable
fun RegisterScreen(
    viewModel: ClimaGestViewModel,
    onRegisterSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    BrizzaLightAuthTheme {
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current

        var tipoConta by remember { mutableStateOf("TECNICO") }
        var nome by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var senha by remember { mutableStateOf("") }
        var confirmarSenha by remember { mutableStateOf("") }
        var senhaVisible by remember { mutableStateOf(false) }
        var confirmarSenhaVisible by remember { mutableStateOf(false) }
        var isLoading by remember { mutableStateOf(false) }
        var feedbackMessage by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(feedbackMessage) {
            if (feedbackMessage != null) {
                delay(4000)
                feedbackMessage = null
            }
        }

        fun submitRegister() {
            if (nome.isBlank() || email.isBlank() || senha.isBlank() || confirmarSenha.isBlank()) {
                feedbackMessage = "Preencha todos os campos obrigatórios."
            } else if (senha != confirmarSenha) {
                feedbackMessage = "As senhas digitadas não coincidem."
            } else if (senha.length < 6) {
                feedbackMessage = "A senha deve ter pelo menos 6 caracteres."
            } else {
                focusManager.clearFocus()
                keyboardController?.hide()
                feedbackMessage = null
                isLoading = true
                viewModel.registerUser(
                    nomeInput = nome.trim(),
                    emailInput = email.trim(),
                    passwordInput = senha.trim(),
                    tipoConta = tipoConta
                ) { success, msg ->
                    if (success) {
                        onRegisterSuccess()
                    } else {
                        isLoading = false
                        feedbackMessage = msg
                    }
                }
            }
        }

        val screenBg = Color.White
        val cardBg = Color(0xFFEBF5FF)
        val cardBorder = Color(0xFFD6E9FF)
        val fieldColors = brizzaAuthFieldColors()

        Scaffold(
            containerColor = screenBg,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(6.dp))

                    AuthHeaderRow(
                        title = "Crie sua Conta",
                        subtitle = "Rápido e gratuito para começar"
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, cardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Preencha seus dados",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )

                            AuthFeedbackCard(
                                message = feedbackMessage,
                                isError = true,
                                onDismiss = { feedbackMessage = null }
                            )

                            // Segmented toggle: Técnico | Cliente
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
                                ) {
                                    AccountTypeSegment(
                                        label = "Técnico",
                                        selected = tipoConta == "TECNICO",
                                        onClick = { tipoConta = "TECNICO" },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .testTag("toggle_tipo_conta_tecnico")
                                    )
                                    AccountTypeSegment(
                                        label = "Cliente",
                                        selected = tipoConta == "CLIENTE",
                                        onClick = { tipoConta = "CLIENTE" },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .testTag("toggle_tipo_conta_cliente")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = nome,
                                onValueChange = {
                                    nome = it
                                    feedbackMessage = null
                                },
                                label = { Text("Nome Completo") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = AppPrimary
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_name_input")
                            )

                            OutlinedTextField(
                                value = email,
                                onValueChange = {
                                    email = it
                                    feedbackMessage = null
                                },
                                label = { Text("E-mail") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Email,
                                        contentDescription = null,
                                        tint = AppPrimary
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_email_input")
                            )

                            OutlinedTextField(
                                value = senha,
                                onValueChange = {
                                    senha = it
                                    feedbackMessage = null
                                },
                                label = { Text("Senha") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = AppPrimary
                                    )
                                },
                                trailingIcon = {
                                    IconButton(onClick = { senhaVisible = !senhaVisible }) {
                                        Icon(
                                            imageVector = if (senhaVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = if (senhaVisible) "Ocultar senha" else "Mostrar senha",
                                            tint = Color(0xFF475569)
                                        )
                                    }
                                },
                                visualTransformation = if (senhaVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_password_input")
                            )

                            OutlinedTextField(
                                value = confirmarSenha,
                                onValueChange = {
                                    confirmarSenha = it
                                    feedbackMessage = null
                                },
                                label = { Text("Confirmar Senha") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = AppPrimary
                                    )
                                },
                                trailingIcon = {
                                    IconButton(onClick = { confirmarSenhaVisible = !confirmarSenhaVisible }) {
                                        Icon(
                                            imageVector = if (confirmarSenhaVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = if (confirmarSenhaVisible) "Ocultar senha" else "Mostrar senha",
                                            tint = Color(0xFF475569)
                                        )
                                    }
                                },
                                visualTransformation = if (confirmarSenhaVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { submitRegister() }
                                ),
                                singleLine = true,
                                isError = confirmarSenha.isNotEmpty() && senha != confirmarSenha,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_confirm_password_input")
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Button(
                                onClick = { submitRegister() },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AppPrimary,
                                    contentColor = Color.White,
                                    disabledContainerColor = AppPrimary.copy(alpha = 0.6f),
                                    disabledContentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("register_button")
                            ) {
                                Text(
                                    text = "Cadastrar",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Já possui uma conta?",
                            fontSize = 14.sp,
                            color = Color(0xFF64748B)
                        )
                        TextButton(
                            onClick = onNavigateToLogin,
                            enabled = !isLoading,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("navigate_login_button")
                        ) {
                            Text(
                                text = "Faça Login",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppPrimary
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isLoading,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(120)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(screenBg.copy(alpha = 0.96f))
                        .clickable(enabled = false) {},
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_brizza_auth),
                            contentDescription = "Logo Brizza",
                            modifier = Modifier.size(64.dp),
                            contentScale = ContentScale.Fit
                        )
                        CircularProgressIndicator(
                            modifier = Modifier.size(34.dp),
                            color = AppPrimary,
                            strokeWidth = 3.dp
                        )
                        Text(
                            text = if (tipoConta == "CLIENTE") "Preparando o Portal do Cliente..." else "Preparando o Painel do Técnico...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun AccountTypeSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) AppPrimary else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else Color(0xFF64748B)
        )
    }
}
