package com.priorizedev.brizza.ui.screens

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import com.priorizedev.brizza.data.model.Tecnico
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TecnicoDetalhesScreen(
    tecnicoId: String,
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val tecnicos by viewModel.tecnicosState.collectAsStateWithLifecycle()
    val tecnico = tecnicos.find { it.id == tecnicoId }
    
    var showMenu by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (tecnico == null) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Técnico Não Encontrado",
                    applyStatusBarPadding = true,
                    onBackClick = onBack
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("O técnico selecionado não foi encontrado.", color = Color.Gray)
            }
        }
        return
    }

    if (showEditDialog) {
        BackHandler { showEditDialog = false }
        EditarTecnicoScreen(
            tecnico = tecnico,
            viewModel = viewModel,
            onBack = { showEditDialog = false }
        )
    } else {
        val isDark = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)
        val isAtivo = tecnico.status == "Ativo"
        val statusMainColor = if (isAtivo) Color(0xFF10B981) else Color(0xFFEF4444)
        val statusBgColor = if (isAtivo) {
            if (isDark) Color(0xFF064E3B).copy(alpha = 0.5f) else Color(0xFFECFDF5)
        } else {
            if (isDark) Color(0xFF7F1D1D).copy(alpha = 0.5f) else Color(0xFFFEF2F2)
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Visualizar Técnico",
                    applyStatusBarPadding = true,
                    onBackClick = onBack,
                    actions = {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showEditDialog = true },
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Editar",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Mais opções",
                                tint = Color.White
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier
                                .background(if (isDark) Color(0xFF1E293B) else Color.White)
                                .border(
                                    BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                                    RoundedCornerShape(16.dp)
                                ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Editar Informações", fontWeight = FontWeight.SemiBold) },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                onClick = {
                                    showMenu = false
                                    showEditDialog = true
                                }
                            )
                            HorizontalDivider(color = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0))
                            DropdownMenuItem(
                                text = { Text("Excluir Técnico", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold) },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showMenu = false
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp)
            ) {
                // 1. HERO HEADER PROFILE CARD
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF131B2E) else Color.White
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Avatar com gradiente e badge de status integrado
                            Box(contentAlignment = Alignment.BottomEnd) {
                                Box(
                                    modifier = Modifier
                                        .size(86.dp)
                                        .background(
                                            brush = Brush.linearGradient(
                                                colors = listOf(Color(0xFF0284C7), Color(0xFF2563EB))
                                            ),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tecnico.nome.take(2).uppercase(),
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White
                                    )
                                }

                                // Status Dot Badge sobre o avatar
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(if (isDark) Color(0xFF131B2E) else Color.White)
                                        .padding(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(statusMainColor)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = if (tecnico.nomeCompleto.isNotBlank()) tecnico.nomeCompleto else tecnico.nome,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )

                            if (tecnico.nomeCompleto.isNotBlank() && tecnico.nome != tecnico.nomeCompleto) {
                                Text(
                                    text = "Nome de Exibição: ${tecnico.nome}",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(top = 3.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Status Pill Badge Moderno
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = statusBgColor,
                                border = BorderStroke(1.dp, statusMainColor.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(statusMainColor)
                                    )
                                    Text(
                                        text = if (isAtivo) "TÉCNICO ATIVO" else "TÉCNICO INATIVO",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp,
                                        color = statusMainColor
                                    )
                                }
                            }

                            // Quick Action Bar de Comunicação Rápida
                            val cleanPhone = tecnico.telefone.replace(Regex("[^0-9]"), "").trim()
                            if (cleanPhone.isNotBlank() || tecnico.email.isNotBlank()) {
                                Spacer(modifier = Modifier.height(18.dp))
                                HorizontalDivider(
                                    color = if (isDark) Color(0xFF243249) else Color(0xFFF1F5F9),
                                    thickness = 1.dp
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (cleanPhone.isNotBlank()) {
                                        // Botão Ligar
                                        FilledTonalIconButton(
                                            onClick = {
                                                try {
                                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
                                                    context.startActivity(intent)
                                                } catch (e: Exception) {
                                                    Toast.makeText(context, "Não foi possível abrir o discador", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.size(44.dp),
                                            shape = CircleShape,
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                                contentColor = MaterialTheme.colorScheme.primary
                                            )
                                        ) {
                                            Icon(Icons.Default.Phone, contentDescription = "Ligar", modifier = Modifier.size(20.dp))
                                        }

                                        // Botão WhatsApp
                                        FilledTonalIconButton(
                                            onClick = {
                                                try {
                                                    val waNumber = if (cleanPhone.length <= 11) "55$cleanPhone" else cleanPhone
                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waNumber"))
                                                    context.startActivity(intent)
                                                } catch (e: Exception) {
                                                    Toast.makeText(context, "Não foi possível abrir o WhatsApp", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.size(44.dp),
                                            shape = CircleShape,
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = Color(0xFF10B981).copy(alpha = 0.15f),
                                                contentColor = Color(0xFF10B981)
                                            )
                                        ) {
                                            Icon(Icons.Default.Chat, contentDescription = "WhatsApp", modifier = Modifier.size(20.dp))
                                        }
                                    }

                                    if (tecnico.email.isNotBlank()) {
                                        // Botão E-mail
                                        FilledTonalIconButton(
                                            onClick = {
                                                try {
                                                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${tecnico.email}"))
                                                    context.startActivity(intent)
                                                } catch (e: Exception) {
                                                    Toast.makeText(context, "Não foi possível abrir o app de e-mail", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.size(44.dp),
                                            shape = CircleShape,
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                                contentColor = MaterialTheme.colorScheme.primary
                                            )
                                        ) {
                                            Icon(Icons.Default.Email, contentDescription = "E-mail", modifier = Modifier.size(20.dp))
                                        }
                                    }

                                    // Botão Editar Rápido
                                    FilledTonalIconButton(
                                        onClick = { showEditDialog = true },
                                        modifier = Modifier.size(44.dp),
                                        shape = CircleShape,
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar", modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. DOCUMENTOS & REGISTROS
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF131B2E) else Color.White
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            CardHeader(title = "Documentação & Identificação", icon = Icons.Default.Badge)
                            DividerSpacer()

                            DetailRow(label = "Nome Completo", value = tecnico.nomeCompleto.ifEmpty { "Não informado" })
                            DetailRow(label = "CPF", value = tecnico.cpf.ifEmpty { "Não informado" })
                            DetailRow(label = "Data de Nascimento", value = tecnico.dataNascimento.ifEmpty { "Não informada" })
                            DetailRow(label = "Registro Profissional (CFT / CREA)", value = tecnico.creaCft.ifEmpty { "Não informado" })
                        }
                    }
                }

                // 3. CONTATOS DO PROFISSIONAL
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF131B2E) else Color.White
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            CardHeader(title = "Canais de Comunicação", icon = Icons.Default.ContactPhone)
                            DividerSpacer()

                            DetailRow(label = "Celular / WhatsApp", value = tecnico.telefone.ifEmpty { "Não informado" })
                            DetailRow(label = "E-mail de Trabalho", value = tecnico.email.ifEmpty { "Não informado" })
                        }
                    }
                }

                // 4. ATRIBUTOS PROFISSIONAIS & LOGÍSTICA
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF131B2E) else Color.White
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            CardHeader(title = "Atributos de Campo & Logística", icon = Icons.Default.DirectionsCar)
                            DividerSpacer()

                            ToggleStatusRow(
                                label = "Carteira de Habilitação (CNH)", 
                                enabled = tecnico.temCnh,
                                onIcon = Icons.Default.CheckCircle,
                                offIcon = Icons.Default.Cancel
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            ToggleStatusRow(
                                label = "Disponibilidade para Viagens", 
                                enabled = tecnico.disponivelViagens,
                                onIcon = Icons.Default.CheckCircle,
                                offIcon = Icons.Default.Cancel
                            )
                        }
                    }
                }

                // 5. OBSERVAÇÕES
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF131B2E) else Color.White
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            CardHeader(title = "Anotações Internas / Observações", icon = Icons.Default.Description)
                            DividerSpacer()

                            Text(
                                text = tecnico.obs.ifEmpty { "Nenhuma observação interna cadastrada para este profissional." },
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }

                // 6. ASSINATURA DIGITAL
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF131B2E) else Color.White
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            CardHeader(title = "Assinatura Digital do Técnico", icon = Icons.Default.Edit)
                            DividerSpacer()

                            if (tecnico.assinaturaDigital.isNotBlank()) {
                                val sigBitmap = remember(tecnico.assinaturaDigital) {
                                    com.priorizedev.brizza.util.ReportUtils.base64ToBitmap(tecnico.assinaturaDigital)
                                }
                                if (sigBitmap != null) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(120.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                bitmap = sigBitmap.asImageBitmap(),
                                                contentDescription = "Assinatura do Técnico",
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF10B981).copy(alpha = 0.12f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = Color(0xFF10B981),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Assinatura digital válida para Ordens de Serviço e Relatórios PMOC",
                                                fontSize = 11.5.sp,
                                                color = Color(0xFF047857),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Assinatura em formato inválido.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Text(
                                            text = "Nenhuma assinatura digital cadastrada para este técnico.",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Button(
                                            onClick = { showEditDialog = true },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Cadastrar Assinatura", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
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

    // DELETE CONFIRMATION DIALOG
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Excluir Credencial", fontWeight = FontWeight.Bold) },
            text = { Text("Deseja mesmo revogar a credencial de ${tecnico.nome}? Ele deixará de aparecer nas opções de Ordens de Serviço e PMOC secundárias.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.excluirTecnico(tecnico)
                        showDeleteConfirm = false
                        Toast.makeText(context, "Técnico excluído com sucesso!", Toast.LENGTH_SHORT).show()
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Excluir", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Voltar")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditarTecnicoScreen(
    tecnico: Tecnico,
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val isDark = false

    var nCompleto by remember { mutableStateOf(tecnico.nomeCompleto) }
    var nExibicao by remember { mutableStateOf(tecnico.nome) }
    var cpfVal by remember { mutableStateOf(tecnico.cpf) }
    var dtNasc by remember { mutableStateOf(tecnico.dataNascimento) }
    var emVal by remember { mutableStateOf(tecnico.email) }
    var telVal by remember { mutableStateOf(tecnico.telefone) }
    var regVal by remember { mutableStateOf(tecnico.creaCft) }
    var switchCnh by remember { mutableStateOf(tecnico.temCnh) }
    var switchViag by remember { mutableStateOf(tecnico.disponivelViagens) }
    var obsTxt by remember { mutableStateOf(tecnico.obs) }
    var statVal by remember { mutableStateOf(tecnico.status) }
    var sigBase64 by remember { mutableStateOf(tecnico.assinaturaDigital) }

    // Accordion expansion states
    var regExpanded by remember { mutableStateOf(false) } // Fechado por padrão
    var cnhViagensExpanded by remember { mutableStateOf(tecnico.temCnh || tecnico.disponivelViagens) }
    var assinaturaExpanded by remember { mutableStateOf(false) } // Fechado por padrão
    var obsExpanded by remember { mutableStateOf(false) } // Fechado por padrão

    var nExibicaoError by remember { mutableStateOf(false) }

    // Helper for date picker dialog
    val triggerDatePickerNasc = {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val dateStr = String.format(Locale.getDefault(), "%02d/%02d/%04d", day, month + 1, year)
                dtNasc = dateStr
            },
            cal.get(Calendar.YEAR) - 25,
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val inputBorderColor = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0)
    val inputBorderWidth = if (isDark) 0.75.dp else 1.dp
    val inputContainerColor = if (isDark) Color(0xFF0F172A) else Color.White
    val modernTextFieldColors = OutlinedTextFieldDefaults.colors(
        unfocusedBorderColor = inputBorderColor,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedContainerColor = inputContainerColor,
        focusedContainerColor = inputContainerColor,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedPlaceholderColor = if (isDark) Color(0xFF64748B) else Color(0xFF64748B),
        focusedPlaceholderColor = if (isDark) Color(0xFF64748B) else Color(0xFF64748B),
        errorBorderColor = MaterialTheme.colorScheme.error,
        errorLabelColor = MaterialTheme.colorScheme.error,
        errorContainerColor = inputContainerColor
    )

    fun salvar() {
        if (nExibicao.isBlank()) {
            nExibicaoError = true
            Toast.makeText(context, "Nome para exibição é obrigatório", Toast.LENGTH_SHORT).show()
        } else {
            viewModel.salvarTecnico(
                tecnico.copy(
                    nome = nExibicao.trim(),
                    nomeCompleto = nCompleto.trim(),
                    cpf = cpfVal.trim(),
                    dataNascimento = dtNasc.trim(),
                    email = emVal.trim(),
                    telefone = telVal.trim(),
                    creaCft = regVal.trim(),
                    temCnh = switchCnh,
                    disponivelViagens = switchViag,
                    obs = obsTxt.trim(),
                    status = statVal,
                    assinaturaDigital = sigBase64
                )
            )
            onBack()
            Toast.makeText(context, "Dados do técnico atualizados com sucesso!", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Editar Técnico",
                subtitle = tecnico.nome,
                applyStatusBarPadding = true,
                onBackClick = onBack,
                actions = {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { salvar() },
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = "Salvar",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Salvar",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clickable(
                    indication = null,
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                ) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Status do Técnico no topo (Tamanho reduzido / Toggle Ativo por padrão)
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (statVal == "Ativo") (if (isDark) Color(0xFF047857) else Color(0xFFECFDF5)) else (if (isDark) Color(0xFF991B1B) else Color(0xFFFEE2E2)),
                    border = BorderStroke(
                        1.dp,
                        if (statVal == "Ativo") (if (isDark) Color(0xFF047857) else Color(0xFFA7F3D0)) else (if (isDark) Color(0xFF991B1B) else Color(0xFFFEE2E2))
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(if (statVal == "Ativo") Color(0xFF10B981) else Color(0xFFEF4444), CircleShape)
                            )
                            Text(
                                text = "Status do Técnico",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Switch(
                            checked = statVal == "Ativo",
                            onCheckedChange = { statVal = if (it) "Ativo" else "Inativo" },
                            modifier = Modifier.scale(0.8f),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF10B981),
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFF64748B)
                            )
                        )
                    }
                }
            }

            // Card 1: Identificação & Dados Pessoais
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "IDENTIFICAÇÃO & DADOS PESSOAIS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Nome para Exibição (Obrigatório)
                        Column {
                            Text(
                                text = "Nome para Exibição *",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (nExibicaoError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = nExibicao,
                                onValueChange = {
                                    nExibicao = it
                                    if (it.isNotBlank()) nExibicaoError = false
                                },
                                placeholder = { Text("Ex: Carlos Silva (Identificador nas OS)") },
                                shape = RoundedCornerShape(12.dp),
                                colors = modernTextFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                singleLine = true,
                                isError = nExibicaoError,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Badge,
                                        contentDescription = null,
                                        tint = if (nExibicaoError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                    )
                                }
                            )
                            if (nExibicaoError) {
                                Text(
                                    text = "Nome de exibição é obrigatório.",
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                                )
                            }
                        }

                        // Nome Completo
                        Column {
                            Text(
                                text = "Nome Completo",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = nCompleto,
                                onValueChange = { nCompleto = it },
                                placeholder = { Text("Ex: Carlos Roberto da Silva") },
                                shape = RoundedCornerShape(12.dp),
                                colors = modernTextFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                    )
                                }
                            )
                        }

                        // CPF
                        Column {
                            Text(
                                text = "CPF",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = cpfVal,
                                onValueChange = { cpfVal = it },
                                placeholder = { Text("000.000.000-00") },
                                shape = RoundedCornerShape(12.dp),
                                colors = modernTextFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Fingerprint,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Card 2: Contato e Outros Dados (com Nascimento)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "CONTATO E OUTROS DADOS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // E-mail
                        Column {
                            Text(
                                text = "E-mail",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = emVal,
                                onValueChange = { emVal = it },
                                placeholder = { Text("carlos@empresa.com") },
                                shape = RoundedCornerShape(12.dp),
                                colors = modernTextFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Mail,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                    )
                                }
                            )
                        }

                        // Telefone / WhatsApp
                        Column {
                            Text(
                                text = "Contato / Telefone",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = telVal,
                                onValueChange = { telVal = it },
                                placeholder = { Text("(00) 00000-0000") },
                                shape = RoundedCornerShape(12.dp),
                                colors = modernTextFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Phone,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                    )
                                }
                            )
                        }

                        // Data de Nascimento
                        Column {
                            Text(
                                text = "Data de Nascimento",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = dtNasc,
                                onValueChange = { dtNasc = it },
                                placeholder = { Text("DD/MM/AAAA") },
                                shape = RoundedCornerShape(12.dp),
                                colors = modernTextFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Event,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                    )
                                },
                                trailingIcon = {
                                    IconButton(onClick = triggerDatePickerNasc) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = "Selecionar data",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Card 3: Registro Profissional (Accordion - Fechado por padrão)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.animateContentSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { regExpanded = !regExpanded }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WorkspacePremium,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "REGISTRO PROFISSIONAL",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (regVal.isNotBlank()) regVal else "CFT / CREA (Toque para preencher)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (regVal.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (regExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (regExpanded) "Recolher" else "Expandir",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (regExpanded) {
                            HorizontalDivider(
                                color = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                                thickness = 1.dp
                            )
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Registro CFT / CREA",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = regVal,
                                    onValueChange = { regVal = it },
                                    placeholder = { Text("Ex: CFT-SP 123456 / CREA") },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = modernTextFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    singleLine = true,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.WorkspacePremium,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Card 4: Accordion CNH e Viagens (sem textos secundários)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.animateContentSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { cnhViagensExpanded = !cnhViagensExpanded }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DirectionsCar,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "CNH & VIAGENS",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val summary = when {
                                        switchCnh && switchViag -> "CNH ativa • Viagens liberadas"
                                        switchCnh -> "Possui CNH"
                                        switchViag -> "Disponível para Viagens"
                                        else -> "Toque para configurar"
                                    }
                                    Text(
                                        text = summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (switchCnh || switchViag) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (cnhViagensExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (cnhViagensExpanded) "Recolher" else "Expandir",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (cnhViagensExpanded) {
                            HorizontalDivider(
                                color = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                                thickness = 1.dp
                            )
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // CNH Item
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (switchCnh) (if (isDark) Color(0xFF0F2B48) else Color(0xFFEBF5FF)) else (if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)),
                                    border = BorderStroke(
                                        1.dp,
                                        if (switchCnh) (if (isDark) Color(0xFF003D70) else Color(0xFF35A2FF)) else (if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(
                                                imageVector = Icons.Default.DirectionsCar,
                                                contentDescription = null,
                                                tint = if (switchCnh) (if (isDark) Color(0xFF35A2FF) else Color(0xFF003D70)) else Color(0xFF64748B),
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = "Possui CNH",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Switch(
                                            checked = switchCnh,
                                            onCheckedChange = { switchCnh = it },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = Color(0xFF0189FB)
                                            )
                                        )
                                    }
                                }

                                // Viagens Item
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (switchViag) (if (isDark) Color(0xFF047857) else Color(0xFFECFDF5)) else (if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)),
                                    border = BorderStroke(
                                        1.dp,
                                        if (switchViag) (if (isDark) Color(0xFF047857) else Color(0xFFA7F3D0)) else (if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(
                                                imageVector = Icons.Default.FlightTakeoff,
                                                contentDescription = null,
                                                tint = if (switchViag) (if (isDark) Color(0xFF34D399) else Color(0xFF10B981)) else Color(0xFF64748B),
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = "Disponível para Viagens",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Switch(
                                            checked = switchViag,
                                            onCheckedChange = { switchViag = it },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = Color(0xFF10B981)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Card 5: Accordion Assinatura Digital (ANTES DE OBSERVAÇÕES)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.animateContentSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { assinaturaExpanded = !assinaturaExpanded }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Draw,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "ASSINATURA DIGITAL",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (sigBase64.isNotBlank()) "Assinatura cadastrada ✓" else "Toque para desenhar ou alterar",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (sigBase64.isNotBlank()) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (assinaturaExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (assinaturaExpanded) "Recolher" else "Expandir",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (assinaturaExpanded) {
                            HorizontalDivider(
                                color = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                                thickness = 1.dp
                            )
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                com.priorizedev.brizza.ui.components.SignaturePad(
                                    heightDp = 150,
                                    labelText = "Desenhe a assinatura no quadro abaixo:",
                                    onSignatureCaptured = { base64 ->
                                        sigBase64 = base64
                                    }
                                )
                                if (sigBase64.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Assinatura capturada para vincular ao técnico!",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Card 6: Observações (Accordion - Fechado por padrão, DEPOIS DE ASSINATURA)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(inputBorderWidth, if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.animateContentSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { obsExpanded = !obsExpanded }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Notes,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "OBSERVAÇÕES",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (obsTxt.isNotBlank()) "Possui anotações registradas" else "Toque para adicionar notas ou restrições",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (obsTxt.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (obsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (obsExpanded) "Recolher" else "Expandir",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (obsExpanded) {
                            HorizontalDivider(
                                color = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                                thickness = 1.dp
                            )
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = obsTxt,
                                    onValueChange = { obsTxt = it },
                                    placeholder = { Text("Observações gerais, especialidades, restrições ou notas...") },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = modernTextFieldColors,
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 3,
                                    maxLines = 5,
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .padding(top = 14.dp),
                                            contentAlignment = Alignment.TopCenter
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Notes,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun HighlightedSectionHeader(
    title: String,
    icon: ImageVector,
    color: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 4.dp)
            .background(color.copy(alpha = 0.08f), shape = RoundedCornerShape(8.dp))
            .border(1.dp, color.copy(alpha = 0.15f), shape = RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(color.copy(alpha = 0.18f), shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = title.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = color
        )
    }
}

@Composable
private fun CardHeader(title: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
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
        Text(
            text = title,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DividerSpacer() {
    Spacer(modifier = Modifier.height(12.dp))
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        thickness = 1.dp
    )
    Spacer(modifier = Modifier.height(12.dp))
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {
        Text(
            text = label.uppercase(),
            fontSize = 10.5.sp,
            letterSpacing = 0.6.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ToggleStatusRow(label: String, enabled: Boolean, onIcon: ImageVector, offIcon: ImageVector) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (enabled) Color(0xFF10B981).copy(alpha = 0.12f) else Color(0xFF94A3B8).copy(alpha = 0.15f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (enabled) onIcon else offIcon,
                    contentDescription = null,
                    tint = if (enabled) Color(0xFF047857) else Color(0xFF64748B),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (enabled) "SIM" else "NÃO",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) Color(0xFF047857) else Color(0xFF64748B)
                )
            }
        }
    }
}
