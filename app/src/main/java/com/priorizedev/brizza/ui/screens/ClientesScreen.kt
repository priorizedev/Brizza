package com.priorizedev.brizza.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.draw.scale
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import android.app.Activity
import android.util.Log
import android.widget.Toast
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.OrdemServico
import com.priorizedev.brizza.data.model.Tecnico
import com.priorizedev.brizza.ui.components.EquipamentoDetalhesDialog
import com.priorizedev.brizza.ui.components.BoldCheckIcon
import com.priorizedev.brizza.ui.components.HeaderSaveSquareButton
import com.priorizedev.brizza.ui.components.HeaderCameraSquareButton
import com.priorizedev.brizza.ui.components.Hold5sCameraIconButton
import com.priorizedev.brizza.ui.components.LabelReadModeDialog
import com.priorizedev.brizza.ui.components.EtiquetasEquipamentoFormCard
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.util.ReportUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import android.net.Uri
import android.graphics.ImageDecoder
import android.provider.MediaStore
import android.os.Build
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.priorizedev.brizza.data.api.GeminiClient
import com.priorizedev.brizza.data.api.ExtractedEquipment
import com.priorizedev.brizza.data.api.LabelReadMode
import com.priorizedev.brizza.util.BrandMenuResolver

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientesScreen(
    viewModel: ClimaGestViewModel,
    onNavigateToDetails: (String) -> Unit,
    onBack: () -> Unit
) {
    val clientes by viewModel.clientesState.collectAsStateWithLifecycle()
    val pendingOpenAddCliente by viewModel.pendingOpenAddCliente.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isListView by rememberSaveable { mutableStateOf(false) }
    val isDark = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)
    var successBannerMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pendingOpenAddCliente) {
        if (pendingOpenAddCliente) {
            showAddDialog = true
            viewModel.consumePendingOpenAddCliente()
        }
    }

    LaunchedEffect(successBannerMessage) {
        if (successBannerMessage != null) {
            kotlinx.coroutines.delay(3500)
            successBannerMessage = null
        }
    }

    val filteredClientes = clientes.filter {
        !it.id.startsWith("AVULSO_") && !it.documento.startsWith("AVULSO_") && !it.nome.startsWith("Cliente Avulso") && (
            searchQuery.isBlank() ||
            it.nome.contains(searchQuery, ignoreCase = true) || 
            it.documento.contains(searchQuery)
        )
    }.sortedWith(compareByDescending<Cliente> { it.favorito }.thenBy { it.nome.lowercase() })

    if (showAddDialog) {
        BackHandler { showAddDialog = false }

        var nomeCompleto by remember { mutableStateOf("") }
        var nomeExibicaoByUsr by remember { mutableStateOf("") }
        var tipoPessoa by remember { mutableStateOf("Física") } // "Física" or "Jurídica"
        var documentoRaw by remember { mutableStateOf("") }
        var documentoTextFieldValue by remember { mutableStateOf(TextFieldValue("")) }
        var telefoneRaw by remember { mutableStateOf("") }
        var telefoneTextFieldValue by remember { mutableStateOf(TextFieldValue("")) }
        var email by remember { mutableStateOf("") }
        var endereco by remember { mutableStateOf("") }
        var cidade by remember { mutableStateOf("") }
        var uf by remember { mutableStateOf("") }
        var obsTxt by remember { mutableStateOf("") }
        var obsExpanded by remember { mutableStateOf(false) }

        var showNameError by remember { mutableStateOf(false) }

        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val context = LocalContext.current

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
            unfocusedPlaceholderColor = Color(0xFF64748B),
            focusedPlaceholderColor = Color(0xFF64748B),
            errorBorderColor = MaterialTheme.colorScheme.error,
            errorLabelColor = MaterialTheme.colorScheme.error,
            errorContainerColor = inputContainerColor
        )

        fun salvar() {
            if (nomeExibicaoByUsr.isBlank()) {
                showNameError = true
                Toast.makeText(context, "Nome para exibição é obrigatório", Toast.LENGTH_SHORT).show()
            } else {
                viewModel.salvarCliente(
                    Cliente(
                        nome = nomeExibicaoByUsr.trim(),
                        documento = documentoRaw.trim(),
                        telefone = telefoneRaw.trim(),
                        email = email.trim(),
                        endereco = endereco.trim(),
                        cidade = cidade.trim(),
                        uf = uf.trim(),
                        observacoes = obsTxt.trim(),
                        nomeCompleto = nomeCompleto.trim(),
                        tipoPessoa = tipoPessoa
                    )
                )
                showAddDialog = false
                successBannerMessage = "Cliente '${nomeExibicaoByUsr.trim()}' cadastrado com sucesso!"
            }
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Cadastrar Cliente",
                    applyStatusBarPadding = true,
                    onBackClick = { showAddDialog = false },
                    actions = {
                        HeaderSaveSquareButton(
                            onClick = { salvar() },
                            containerColor = Color.White.copy(alpha = 0.16f),
                            borderColor = Color.White.copy(alpha = 0.28f),
                            sizeDp = 36.dp,
                            cornerRadiusDp = 10.dp
                        )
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
                // Card 1: Identificação & Dados do Cliente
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
                                text = "IDENTIFICAÇÃO & DADOS DO CLIENTE",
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
                                    color = if (showNameError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = nomeExibicaoByUsr,
                                    onValueChange = {
                                        if (it.length <= 30) {
                                            nomeExibicaoByUsr = it
                                            if (it.isNotBlank()) showNameError = false
                                        }
                                    },
                                    placeholder = { Text("Ex: Nome cliente") },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = modernTextFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    singleLine = true,
                                    isError = showNameError,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Badge,
                                            contentDescription = null,
                                            tint = if (showNameError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                        )
                                    }
                                )
                                if (showNameError) {
                                    Text(
                                        text = "Nome de exibição é obrigatório.",
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                                    )
                                }
                            }

                            // Nome Completo / Razão Social
                            Column {
                                Text(
                                    text = "Nome Completo / Razão Social",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = nomeCompleto,
                                    onValueChange = { nomeCompleto = it },
                                    placeholder = { Text("Ex: Nome cliente") },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = modernTextFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    singleLine = true,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Business,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                        )
                                    }
                                )
                            }

                            // Tipo de Pessoa: Física ou Jurídica
                            Column {
                                Text(
                                    text = "Tipo de Pessoa *",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("Física", "Jurídica").forEach { tipo ->
                                        val selected = tipoPessoa == tipo
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    tipoPessoa = tipo
                                                    documentoRaw = ""
                                                    documentoTextFieldValue = TextFieldValue("")
                                                },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else (if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)),
                                            border = BorderStroke(
                                                if (selected) 1.5.dp else 1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary else (if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                RadioButton(
                                                    selected = selected,
                                                    onClick = {
                                                        tipoPessoa = tipo
                                                        documentoRaw = ""
                                                        documentoTextFieldValue = TextFieldValue("")
                                                    },
                                                    modifier = Modifier.size(18.dp),
                                                    colors = RadioButtonDefaults.colors(
                                                        selectedColor = MaterialTheme.colorScheme.primary
                                                    )
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Pessoa $tipo",
                                                    fontSize = 11.5.sp,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // CPF ou CNPJ
                            val labelDoc = if (tipoPessoa == "Física") "CPF" else "CNPJ"
                            val placeholderDoc = if (tipoPessoa == "Física") "Ex: 000.000.000-00" else "Ex: 00.000.000/0000-00"
                            Column {
                                Text(
                                    text = labelDoc,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = documentoTextFieldValue,
                                    onValueChange = { newVal ->
                                        if (newVal.text == documentoTextFieldValue.text) {
                                            documentoTextFieldValue = newVal
                                        } else {
                                            val digitsOnly = newVal.text.filter { it.isDigit() }
                                            val formatted = if (tipoPessoa == "Física") {
                                                formatCpf(digitsOnly)
                                            } else {
                                                formatCnpj(digitsOnly)
                                            }
                                            documentoRaw = formatted

                                            val digitsBeforeCursor = newVal.text.take(newVal.selection.end).count { it.isDigit() }
                                            var targetCursor = 0
                                            var countedDigits = 0
                                            for (i in formatted.indices) {
                                                if (formatted[i].isDigit()) {
                                                    countedDigits++
                                                }
                                                targetCursor = i + 1
                                                if (countedDigits >= digitsBeforeCursor) {
                                                    break
                                                }
                                            }
                                            documentoTextFieldValue = TextFieldValue(
                                                text = formatted,
                                                selection = TextRange(targetCursor)
                                            )
                                        }
                                    },
                                    placeholder = { Text(placeholderDoc) },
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

                // Card 2: Contato & Comunicação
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
                                text = "CONTATO & COMUNICAÇÃO",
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
                                    value = email,
                                    onValueChange = { email = it },
                                    placeholder = { Text("contato@empresa.com.br") },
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
                                    value = telefoneTextFieldValue,
                                    onValueChange = { newVal ->
                                        if (newVal.text == telefoneTextFieldValue.text) {
                                            telefoneTextFieldValue = newVal
                                        } else {
                                            val digitsOnly = newVal.text.filter { it.isDigit() }
                                            val formatted = formatPhone(digitsOnly)
                                            telefoneRaw = formatted

                                            val digitsBeforeCursor = newVal.text.take(newVal.selection.end).count { it.isDigit() }
                                            var targetCursor = 0
                                            var countedDigits = 0
                                            for (i in formatted.indices) {
                                                if (formatted[i].isDigit()) {
                                                    countedDigits++
                                                }
                                                targetCursor = i + 1
                                                if (countedDigits >= digitsBeforeCursor) {
                                                    break
                                                }
                                            }
                                            telefoneTextFieldValue = TextFieldValue(
                                                text = formatted,
                                                selection = TextRange(targetCursor)
                                            )
                                        }
                                    },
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
                        }
                    }
                }

                // Card 3: Endereço & Localização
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
                                text = "ENDEREÇO & LOCALIZAÇÃO",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Endereço, Cidade e UF
                            Column {
                                Text(
                                    text = "Endereço",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = endereco,
                                    onValueChange = { endereco = it },
                                    placeholder = { Text("Ex: Rua das Flores, 450") },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = modernTextFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    singleLine = true,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                        )
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Cidade",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = cidade,
                                        onValueChange = { cidade = it },
                                        placeholder = { Text("Ex: Porto Alegre") },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = modernTextFieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        singleLine = true
                                    )
                                }
                                Column(modifier = Modifier.width(100.dp)) {
                                    Text(
                                        text = "UF",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = uf,
                                        onValueChange = { if (it.length <= 2) uf = it.uppercase() },
                                        placeholder = { Text("Ex: RS") },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = modernTextFieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        singleLine = true
                                    )
                                }
                            }
                        }
                    }
                }

                // Card 4: Observações (Accordion - Fechado por padrão)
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
                                            imageVector = Icons.Default.Comment,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "OBSERVAÇÕES (OPCIONAL)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = if (obsExpanded) "Toque para recolher" else "Toque para adicionar detalhes ou notas",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (obsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (obsExpanded) {
                                HorizontalDivider(color = if (isDark) Color(0xFF243249) else Color(0xFFE2E8F0))
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = obsTxt,
                                        onValueChange = { obsTxt = it },
                                        placeholder = { Text("Ex: Horário de preferência para atendimento, pessoa de contato na portaria, etc.") },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = modernTextFieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(100.dp),
                                        maxLines = 4
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Save Action
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { salvar() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Criar Cliente", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }


    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                contentWindowInsets = WindowInsets(0.dp),
                topBar = {
                    HeaderModel8ElegantBlueGradient(
                        title = "Meus Clientes",
                        subtitle = "${clientes.size} ${if (clientes.size == 1) "cliente cadastrado" else "clientes cadastrados"}",
                        applyStatusBarPadding = true,
                        onBackClick = onBack,
                        actions = {
                            Surface(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { isListView = !isListView },
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isListView) Icons.Default.ViewAgenda else Icons.Default.ViewList,
                                        contentDescription = if (isListView) "Alternar para Cards" else "Alternar para Lista",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    )
                },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Novo Cliente")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = innerPadding.calculateTopPadding(),
                    bottom = 0.dp
                )
                .background(MaterialTheme.colorScheme.background)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
        ) {
            // Search field - Compact & Minimalist
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                shape = RoundedCornerShape(21.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isDark) Color(0xFF334155) else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Buscar",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Pesquisar clientes...",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clientes_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable { searchQuery = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Limpar",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Subheader with Count & View Mode Toggle (Cards vs Lista)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (filteredClientes.isEmpty()) "" else "${filteredClientes.size} ${if (filteredClientes.size == 1) "cliente" else "clientes"}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Segmented Toggle Pill (Cards vs Lista)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0))
                ) {
                    Row(
                        modifier = Modifier.padding(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Option 1: Cards
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (!isListView) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { isListView = false }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ViewAgenda,
                                    contentDescription = "Cards",
                                    tint = if (!isListView) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Cards",
                                    fontSize = 12.sp,
                                    fontWeight = if (!isListView) FontWeight.Bold else FontWeight.Medium,
                                    color = if (!isListView) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Option 2: Lista Compacta
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isListView) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { isListView = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ViewList,
                                    contentDescription = "Lista",
                                    tint = if (isListView) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Lista",
                                    fontSize = 12.sp,
                                    fontWeight = if (isListView) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isListView) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredClientes.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.PeopleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(68.dp),
                        tint = Color.Gray.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (searchQuery.isEmpty()) "Nenhum cliente cadastrado ainda." else "Nenhum cliente encontrado.",
                        color = Color.Gray,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Toque no botão '+' abaixo para cadastrar.",
                        fontSize = 12.sp,
                        color = Color.Gray.copy(alpha = 0.7f)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().weight(1f),
                    contentPadding = PaddingValues(bottom = 80.dp),
                    verticalArrangement = if (isListView) Arrangement.spacedBy(6.dp) else Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredClientes) { cliente ->
                        val initials = cliente.nome.split(" ")
                            .filter { it.isNotBlank() }
                            .take(2)
                            .map { it.first().toString().uppercase() }
                            .joinToString("")
                            .take(2)

                        if (isListView) {
                            // Compact List View - "caber mais na tela"
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToDetails(cliente.id) },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.25f) else Color(0xFFE2E8F0)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Compact Avatar (34.dp)
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                androidx.compose.ui.graphics.Brush.linearGradient(
                                                    colors = listOf(
                                                        MaterialTheme.colorScheme.primary,
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                                                    )
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = initials.ifEmpty { "?" },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    // Client Info (2 compact lines)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = cliente.nome,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )

                                            val isJuridica = cliente.tipoPessoa == "Jurídica"
                                            val badgeText = if (isJuridica) Color(0xFF0284C7) else Color(0xFF8B5CF6)

                                            Text(
                                                text = if (isJuridica) "PJ" else "PF",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = badgeText
                                            )

                                            if (cliente.acessoAtivo) {
                                                Icon(
                                                    imageVector = Icons.Default.VpnKey,
                                                    contentDescription = "Acesso do cliente ativo",
                                                    tint = Color(0xFF10B981),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(2.dp))

                                        // Subtitle: Document or Address (compact single line)
                                        val infoText = when {
                                            cliente.documento.isNotBlank() && cliente.endereco.isNotBlank() ->
                                                "${cliente.documento} • ${cliente.endereco}"
                                            cliente.documento.isNotBlank() ->
                                                cliente.documento
                                            cliente.endereco.isNotBlank() ->
                                                cliente.endereco
                                            cliente.telefone.isNotBlank() ->
                                                cliente.telefone
                                            else -> "Sem dados adicionais"
                                        }

                                        Text(
                                            text = infoText,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    // Favorite Button
                                    IconButton(
                                        onClick = {
                                            viewModel.salvarCliente(cliente.copy(favorito = !cliente.favorito))
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (cliente.favorito) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = if (cliente.favorito) "Remover dos favoritos" else "Favoritar cliente",
                                            tint = if (cliente.favorito) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = "Ver detalhes",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else {
                            // Full Detailed Card
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToDetails(cliente.id) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                border = BorderStroke(
                                    1.dp, 
                                    if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.3f) else Color(0xFFE2E8F0)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    // Line 1: Name, Badge and Favorite Star
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = cliente.nome,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                            
                                            // Attractive and highly modern capsule badge
                                            val isJuridica = cliente.tipoPessoa == "Jurídica"
                                            val badgeText = if (isJuridica) Color(0xFF0284C7) else Color(0xFF8B5CF6)

                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isJuridica) "PJ" else "PF",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = badgeText
                                            )

                                            if (cliente.acessoAtivo) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(
                                                    imageVector = Icons.Default.VpnKey,
                                                    contentDescription = "Acesso do cliente ativo",
                                                    tint = Color(0xFF10B981),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = {
                                                viewModel.salvarCliente(cliente.copy(favorito = !cliente.favorito))
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (cliente.favorito) Icons.Default.Star else Icons.Default.StarBorder,
                                                contentDescription = if (cliente.favorito) "Remover dos favoritos" else "Favoritar cliente",
                                                tint = if (cliente.favorito) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Lines 2 & 3: Avatar aligned with details
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Elegant Avatar with name initials
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                                        colors = listOf(
                                                            MaterialTheme.colorScheme.primary,
                                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                                        )
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = initials.ifEmpty { "?" },
                                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            // Line 2: CPF/CNPJ
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ContactPage,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                                )
                                                Text(
                                                    text = "CPF/CNPJ: ${cliente.documento}",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            Spacer(modifier = Modifier.height(6.dp))

                                            // Line 3: Address
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.LocationOn,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                                )
                                                Text(
                                                    text = cliente.endereco.ifEmpty { "Sem endereço cadastrado" },
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = "Ver detalhes",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.size(20.dp)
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

        // Notification message overlay (auto-dismiss) - Respeita a barra de status do Android
        AnimatedVisibility(
            visible = successBannerMessage != null,
            enter = androidx.compose.animation.slideInVertically(initialOffsetY = { -it }) + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.slideOutVertically(targetOffsetY = { -it }) + androidx.compose.animation.fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                .zIndex(100f)
        ) {
            val isDarkBanner = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isDarkBanner) Color(0xFF161E2E) else Color.White
                ),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                border = BorderStroke(
                    1.dp,
                    if (isDarkBanner) Color(0xFF10B981).copy(alpha = 0.45f) else Color(0xFF10B981).copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Barra lateral de destaque verde esmeralda
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .fillMaxHeight()
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color(0xFF10B981), Color(0xFF059669))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    Color(0xFF10B981).copy(alpha = if (isDarkBanner) 0.2f else 0.12f),
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (isDarkBanner) Color(0xFF34D399) else Color(0xFF059669),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Sucesso",
                                color = if (isDarkBanner) Color(0xFF34D399) else Color(0xFF059669),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp,
                                letterSpacing = 0.4.sp
                            )
                            Text(
                                text = successBannerMessage ?: "",
                                color = if (isDarkBanner) Color.White else Color(0xFF0F172A),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                lineHeight = 18.sp
                            )
                        }
                        IconButton(
                            onClick = { successBannerMessage = null },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Fechar",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

    // New Cliente Dialog
    if (false) {
        var nomeCompleto by remember { mutableStateOf("") }
        var nomeExibicaoByUsr by remember { mutableStateOf("") }
        var tipoPessoa by remember { mutableStateOf("Física") } // "Física" or "Jurídica"
        var documentoRaw by remember { mutableStateOf("") }
        var telefoneRaw by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var endereco by remember { mutableStateOf("") }

        var showNameError by remember { mutableStateOf(false) }

        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current

        val listState = rememberLazyListState()
        LaunchedEffect(listState.isScrollInProgress) {
            if (listState.isScrollInProgress) {
                focusManager.clearFocus()
                keyboardController?.hide()
            }
        }

        val screenHeight = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp
        val maxDialogHeight = screenHeight - 64.dp

        Dialog(
            onDismissRequest = { showAddDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    },
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 24.dp)
                        .heightIn(max = maxDialogHeight)
                        .fillMaxWidth()
                        .widthIn(max = 500.dp)
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        },
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Header with vibrant premium gradient background
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary
                                        )
                                    ),
                                    shape = RoundedCornerShape(topStart = 23.dp, topEnd = 23.dp)
                                )
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color.White.copy(alpha = 0.2f), shape = CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PersonAdd,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Cadastrar Novo Cliente",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Insira os dados do cliente",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                                IconButton(
                                    onClick = { showAddDialog = false },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(Color.White.copy(alpha = 0.15f), shape = CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Fechar",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        // Form fields list
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null
                                ) {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Fields group: Identificação
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Badge,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "DADOS DE IDENTIFICAÇÃO",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }

                            // Nome para Exibição (Obrigatório)
                            item {
                                OutlinedTextField(
                                    value = nomeExibicaoByUsr,
                                    onValueChange = { 
                                        if (it.length <= 30) {
                                            nomeExibicaoByUsr = it
                                            if (it.isNotEmpty()) showNameError = false
                                        }
                                    },
                                    label = { Text("Nome para Exibição *") },
                                    isError = showNameError,
                                    supportingText = {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            if (showNameError) {
                                                Text("O nome para exibição é obrigatório!", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                            } else {
                                                Text("Máximo 30 caracteres", style = MaterialTheme.typography.bodySmall)
                                            }
                                            Text("${nomeExibicaoByUsr.length}/30", style = MaterialTheme.typography.bodySmall)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            // Nome Completo / Razão Social (Opcional)
                            item {
                                OutlinedTextField(
                                    value = nomeCompleto,
                                    onValueChange = { nomeCompleto = it },
                                    label = { Text("Nome Completo / Razão Social") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            // Tipo de Pessoa: Física ou Jurídica
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tipo de Cliente *",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable { 
                                            tipoPessoa = "Física"
                                            documentoRaw = ""
                                        }
                                    ) {
                                        RadioButton(
                                            selected = tipoPessoa == "Física",
                                            onClick = { 
                                                tipoPessoa = "Física"
                                                documentoRaw = ""
                                            }
                                        )
                                        Text("Física", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable { 
                                            tipoPessoa = "Jurídica"
                                            documentoRaw = ""
                                        }
                                    ) {
                                        RadioButton(
                                            selected = tipoPessoa == "Jurídica",
                                            onClick = { 
                                                tipoPessoa = "Jurídica"
                                                documentoRaw = ""
                                            }
                                        )
                                        Text("Jurídica", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            // CPF or CNPJ formatado
                            item {
                                val labelText = if (tipoPessoa == "Física") "CPF" else "CNPJ"
                                val placeholderText = if (tipoPessoa == "Física") "Ex: 000.000.000-00" else "Ex: 00.000.000/0000-00"

                                OutlinedTextField(
                                    value = documentoRaw,
                                    onValueChange = { input ->
                                        val digitsOnly = input.filter { it.isDigit() }
                                        documentoRaw = if (tipoPessoa == "Física") {
                                            formatCpf(digitsOnly)
                                        } else {
                                            formatCnpj(digitsOnly)
                                        }
                                    },
                                    label = { Text(labelText) },
                                    placeholder = { Text(placeholderText) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            // Contato & Localização Header
                            item {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.HomeWork,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "CONTATO & LOCALIZAÇÃO",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }

                            // Telefone formatado
                            item {
                                OutlinedTextField(
                                    value = telefoneRaw,
                                    onValueChange = { input ->
                                        val digitsOnly = input.filter { it.isDigit() }
                                        telefoneRaw = formatPhone(digitsOnly)
                                    },
                                    label = { Text("Número para Contato") },
                                    placeholder = { Text("Ex: (99) 99999-9999") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            // E-mail
                            item {
                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it },
                                    label = { Text("E-mail para Contato") },
                                    placeholder = { Text("Ex: duto@refrigeracao.com") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            // Cidade e Endereço
                            item {
                                OutlinedTextField(
                                    value = endereco,
                                    onValueChange = { endereco = it },
                                    label = { Text("Cidade e Endereço") },
                                    placeholder = { Text("Ex: Porto Alegre, Rua das Flores, 450") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        // Footer Action Buttons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { showAddDialog = false },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Cancelar", fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    if (nomeExibicaoByUsr.isBlank()) {
                                        showNameError = true
                                    } else {
                                        viewModel.salvarCliente(
                                            Cliente(
                                                nome = nomeExibicaoByUsr.trim(),
                                                documento = documentoRaw.trim(),
                                                telefone = telefoneRaw.trim(),
                                                email = email.trim(),
                                                endereco = endereco.trim(),
                                                nomeCompleto = nomeCompleto.trim(),
                                                tipoPessoa = tipoPessoa
                                            )
                                        )
                                        showAddDialog = false
                                    }
                                },
                                modifier = Modifier.weight(1.2f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Salvar", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ClienteDetalhesScreen(
    clienteId: String,
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit,
    onNavigateToAmbienteDetails: (String) -> Unit,
    onNavigateToEquipamentoDetails: (String) -> Unit,
    onNavigateToOrdemForm: (String) -> Unit,
    onNavigateToOrdemDetails: (String) -> Unit = {}
) {
    val clienteState = viewModel.obeterClienteFlow(clienteId).collectAsStateWithLifecycle(initialValue = null)
    val ambientes by viewModel.getAmbientesPorClienteFlow(clienteId).collectAsStateWithLifecycle(initialValue = emptyList())
    val equipamentos by viewModel.getEquipamentosPorClienteFlow(clienteId).collectAsStateWithLifecycle(initialValue = emptyList())
    val ordens by viewModel.ordensServicoState.collectAsStateWithLifecycle(initialValue = emptyList())
    val tecnicos by viewModel.tecnicosState.collectAsStateWithLifecycle(initialValue = emptyList())
    val databaseMarcas by viewModel.marcasEquipamentosState.collectAsStateWithLifecycle()
    val marcasList = remember(databaseMarcas) {
        BrandMenuResolver.buildMarcasList(databaseMarcas.map { it.nome })
    }

    val context = LocalContext.current
    var selectedEquipamentoForMenu by remember { mutableStateOf<Equipamento?>(null) }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    
    // Dialog triggers
    var showAddAmbienteDialog by remember { mutableStateOf(false) }
    var showAddEquipamentoDialog by remember { mutableStateOf(false) }
    var isShowingFullProfilePage by remember { mutableStateOf(false) }
    var isShowingConfigAcessoCliente by remember { mutableStateOf(false) }
    var isShowingRelatorioServicos by remember { mutableStateOf(false) }
    var isShowingClientOrdens by remember { mutableStateOf(false) }
    var isShowingQrCodesScreen by remember { mutableStateOf(false) }
    var showEditClienteDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var selectedEquipamentoForDetails by remember { mutableStateOf<Equipamento?>(null) }

    val coroutineScope = rememberCoroutineScope()
    
    // Elevated Equipment Form variables
    var eqTag by remember { mutableStateOf("") }
    var eqTipo by remember { mutableStateOf("Split") }
    var eqMarca by remember { mutableStateOf("") }
    var eqModelo by remember { mutableStateOf("") }
    var eqCapacidade by remember { mutableStateOf("12000") }
    var eqDataInstalacao by remember { mutableStateOf("") }
    var eqSerial by remember { mutableStateOf("") }
    var eqObservacoes by remember { mutableStateOf("") }
    var eqStatus by remember { mutableStateOf("Ativo") }
    var eqPotenciaW by remember { mutableStateOf("") }
    var eqTensao by remember { mutableStateOf("220") }
    var eqSistema by remember { mutableStateOf("Inverter") }
    var eqFluido by remember { mutableStateOf("R-410A") }
    var eqCiclo by remember { mutableStateOf("Frio") }
    var eqSelectedAmbiente by remember { mutableStateOf<Ambiente?>(null) }
    var eqFotoEtiquetaInterna by remember { mutableStateOf("") }
    var eqFotoEtiquetaExterna by remember { mutableStateOf("") }

    fun resetEquipmentForm(
        extracted: ExtractedEquipment? = null,
        obsTag: String = ""
    ) {
        val nextTag = com.priorizedev.brizza.data.model.generateNextEquipmentTag(equipamentos)
        if (extracted != null) {
            eqTag = nextTag
            eqTipo = extracted.tipo ?: "Split"
            eqMarca = BrandMenuResolver.resolveFromMenu(extracted.marca, marcasList)
            eqModelo = extracted.modelo ?: ""
            eqCapacidade = extracted.capacidade ?: "12000"
            eqDataInstalacao = ""
            eqSerial = extracted.serial ?: ""
            eqObservacoes = obsTag
            eqStatus = "Ativo"
            eqPotenciaW = extracted.potenciaW ?: ""
            eqTensao = extracted.tensao ?: "220"
            eqSistema = extracted.sistema ?: "Inverter"
            eqFluido = extracted.fluido ?: "R-410A"
            eqCiclo = extracted.ciclo ?: "Frio"
            eqSelectedAmbiente = null
            eqFotoEtiquetaInterna = ""
            eqFotoEtiquetaExterna = ""
        } else {
            eqTag = nextTag
            eqTipo = "Split"
            eqMarca = ""
            eqModelo = ""
            eqCapacidade = "12000"
            eqDataInstalacao = ""
            eqSerial = ""
            eqObservacoes = ""
            eqStatus = "Ativo"
            eqPotenciaW = ""
            eqTensao = "220"
            eqSistema = "Inverter"
            eqFluido = "R-410A"
            eqCiclo = "Frio"
            eqSelectedAmbiente = null
            eqFotoEtiquetaInterna = ""
            eqFotoEtiquetaExterna = ""
        }
    }

    var isScanningWithGemini by remember { mutableStateOf(false) }
    var activeLabelScanJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var cameraPhotoUri by remember { mutableStateOf<Uri?>(null) }

    var showLabelSourceDialog by remember { mutableStateOf(false) }
    var showLabelModeDialog by remember { mutableStateOf(false) }
    var selectedLabelReadMode by remember { mutableStateOf(LabelReadMode.AI_BRIZZA) }

    fun processImageUriForLabel(uri: Uri) {
        activeLabelScanJob?.cancel()
        isScanningWithGemini = true
        val activeMode = selectedLabelReadMode
        activeLabelScanJob = coroutineScope.launch {
            try {
                val completed = kotlinx.coroutines.withTimeoutOrNull(14_000L) {
                    val bitmap = GeminiClient.decodeSafeBitmapFromUri(context, uri, maxDimension = 960)
                    if (bitmap != null) {
                        val outcome = GeminiClient.extractEquipmentByMode(
                            context = context,
                            bitmap = bitmap,
                            mode = activeMode,
                            accountEmail = viewModel.userEmail.value
                        )
                        val extracted = outcome.equipment
                        if (extracted != null && (extracted.marca != null || extracted.capacidade != null || extracted.modelo != null || extracted.serial != null || extracted.tensao != null || extracted.fluido != null || extracted.potenciaW != null)) {
                            resetEquipmentForm(extracted, "")
                            showAddEquipamentoDialog = true
                            val toastMsg = outcome.userNotice?.takeIf { it.isNotBlank() }
                                ?: "Dados lidos (${outcome.engineUsed}) e preenchidos com sucesso!"
                            val duration = if (!outcome.userNotice.isNullOrBlank()) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
                            Toast.makeText(context, toastMsg, duration).show()
                        } else {
                            val errMsg = outcome.errorMessage?.takeIf { it.isNotBlank() }
                                ?: "Não foi possível ler os dados da etiqueta. Preencha manualmente."
                            Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                            resetEquipmentForm(null)
                            showAddEquipamentoDialog = true
                        }
                    } else {
                        Toast.makeText(context, "Erro ao carregar a imagem.", Toast.LENGTH_SHORT).show()
                    }
                    true
                }
                if (completed == null) {
                    Toast.makeText(context, "A leitura demorou muito. Preencha manualmente ou tente novamente.", Toast.LENGTH_LONG).show()
                    resetEquipmentForm(null)
                    showAddEquipamentoDialog = true
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                // Cancelado pelo usuário
            } catch (t: Throwable) {
                Log.e("ClientesScreen", "Erro ao processar imagem da etiqueta", t)
                Toast.makeText(context, "Não foi possível ler a etiqueta. Preencha manualmente.", Toast.LENGTH_LONG).show()
                resetEquipmentForm(null)
                showAddEquipamentoDialog = true
            } finally {
                isScanningWithGemini = false
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            cameraPhotoUri?.let { uri ->
                processImageUriForLabel(uri)
            }
        }
    }

    val pickGalleryImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            processImageUriForLabel(uri)
        }
    }

    val requestCameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            try {
                val file = File(context.cacheDir, "camera_label_temp.jpg")
                if (file.exists()) file.delete()
                file.createNewFile()
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                cameraPhotoUri = uri
                takePictureLauncher.launch(uri)
            } catch (t: Throwable) {
                Toast.makeText(context, "Erro ao abrir câmera: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "A permissão de câmera é necessária para cadastrar por etiqueta.", Toast.LENGTH_LONG).show()
        }
    }

    fun launchCameraIntent() {
        val hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasCameraPermission) {
            Toast.makeText(context, "Tire uma foto da etiqueta do equipamento.", Toast.LENGTH_LONG).show()
            try {
                val file = File(context.cacheDir, "camera_label_temp.jpg")
                if (file.exists()) file.delete()
                file.createNewFile()
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                cameraPhotoUri = uri
                takePictureLauncher.launch(uri)
            } catch (t: Throwable) {
                Toast.makeText(context, "Erro ao abrir câmera: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            requestCameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    fun startCameraCapture(mode: LabelReadMode = LabelReadMode.AI_BRIZZA) {
        if (!viewModel.premiumAtivo.value) {
            viewModel.triggerLimitation("Limite do Plano FREE! A leitura de etiquetas com inteligência artificial usando a câmera é exclusiva para membros premium PRO.")
            return
        }
        selectedLabelReadMode = mode
        showLabelSourceDialog = true
    }

    var elegantNotificationMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(elegantNotificationMessage) {
        if (elegantNotificationMessage != null) {
            kotlinx.coroutines.delay(3500)
            elegantNotificationMessage = null
        }
    }

    if (showLabelModeDialog) {
        LabelReadModeDialog(
            onDismiss = { showLabelModeDialog = false },
            onSelectMode = { mode ->
                showLabelModeDialog = false
                selectedLabelReadMode = mode
                showLabelSourceDialog = true
            }
        )
    }

    if (showLabelSourceDialog) {
        Dialog(onDismissRequest = { showLabelSourceDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(0.92f)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .background(Color(0xFF0189FB).copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Label,
                            contentDescription = null,
                            tint = Color(0xFF0189FB),
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Leitura de Etiqueta",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (selectedLabelReadMode != LabelReadMode.OCR) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = Color(0xFF059669).copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Modo: ${selectedLabelReadMode.displayName}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF047857),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = "Selecione como deseja capturar a imagem da etiqueta:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Opção 1: Câmera (estilo moderno Brizza)
                        Surface(
                            onClick = {
                                showLabelSourceDialog = false
                                launchCameraIntent()
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF0189FB).copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, Color(0xFF0189FB).copy(alpha = 0.22f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 18.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(Color(0xFF0189FB).copy(alpha = 0.14f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = null,
                                        tint = Color(0xFF0189FB),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Câmera",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tirar foto",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Opção 2: Galeria (estilo moderno Brizza, sem nenhum tom rosa)
                        Surface(
                            onClick = {
                                showLabelSourceDialog = false
                                pickGalleryImageLauncher.launch("image/*")
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF0189FB).copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, Color(0xFF0189FB).copy(alpha = 0.22f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 18.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(Color(0xFF0189FB).copy(alpha = 0.14f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = null,
                                        tint = Color(0xFF0189FB),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Galeria",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Escolher foto",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    TextButton(
                        onClick = { showLabelSourceDialog = false },
                        modifier = Modifier.fillMaxWidth().height(40.dp)
                    ) {
                        Text(
                            text = "Cancelar",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }

    if (isScanningWithGemini) {
        Dialog(onDismissRequest = {}) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .wrapContentHeight(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 4.dp,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = selectedLabelReadMode.loadingText,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Aguarde enquanto a IA lê e preenche os dados técnicos do equipamento.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = {
                            activeLabelScanJob?.cancel()
                            isScanningWithGemini = false
                        },
                        modifier = Modifier.testTag("cancel_label_scan_button")
                    ) {
                        Text(
                            text = "Cancelar",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    val cliente = clienteState.value ?: return

    if (showEditClienteDialog) {
        BackHandler { showEditClienteDialog = false }

        var nomeCompleto by remember { mutableStateOf(cliente.nomeCompleto) }
        var nomeExibicaoByUsr by remember { mutableStateOf(cliente.nome) }
        var tipoPessoa by remember { mutableStateOf(cliente.tipoPessoa) } // "Física" or "Jurídica"
        var documentoRaw by remember { mutableStateOf(cliente.documento) }
        var telefoneRaw by remember { mutableStateOf(cliente.telefone) }
        var email by remember { mutableStateOf(cliente.email) }
        var endereco by remember { mutableStateOf(cliente.endereco) }

        var showNameError by remember { mutableStateOf(false) }

        val focusManager = LocalFocusManager.current
        val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
        val listState = rememberLazyListState()

        val isDark = false
        val inputBorderWidth = 1.dp
        val inputBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        val modernTextFieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface
        )

        fun salvar() {
            if (nomeExibicaoByUsr.isBlank()) {
                showNameError = true
                Toast.makeText(context, "Nome para exibição é obrigatório!", Toast.LENGTH_SHORT).show()
            } else {
                viewModel.atualizarCliente(
                    cliente.copy(
                        nome = nomeExibicaoByUsr.trim(),
                        documento = documentoRaw.trim(),
                        telefone = telefoneRaw.trim(),
                        email = email.trim(),
                        endereco = endereco.trim(),
                        nomeCompleto = nomeCompleto.trim(),
                        tipoPessoa = tipoPessoa
                    )
                ) {
                    showEditClienteDialog = false
                    Toast.makeText(context, "Cliente atualizado com sucesso!", Toast.LENGTH_SHORT).show()
                }
            }
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Editar Cliente",
                    subtitle = cliente.nome,
                    applyStatusBarPadding = true,
                    onBackClick = { showEditClienteDialog = false },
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
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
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
                state = listState,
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
                // Card 1: Identificação do Cliente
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
                                text = "DADOS DE IDENTIFICAÇÃO",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Nome para Exibição (Obrigatório)
                            Column {
                                Text(
                                    text = "Nome para Exibição *",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (showNameError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = nomeExibicaoByUsr,
                                    onValueChange = { 
                                        if (it.length <= 30) {
                                            nomeExibicaoByUsr = it
                                            if (it.isNotEmpty()) showNameError = false
                                        }
                                    },
                                    placeholder = { Text("Ex: Mercado Silva, João Santos", fontSize = 12.sp) },
                                    isError = showNameError,
                                    supportingText = {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            if (showNameError) {
                                                Text("O nome para exibição é obrigatório!", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                            } else {
                                                Text("Máximo 30 caracteres", style = MaterialTheme.typography.bodySmall)
                                            }
                                            Text("${nomeExibicaoByUsr.length}/30", style = MaterialTheme.typography.bodySmall)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = modernTextFieldColors,
                                    singleLine = true
                                )
                            }

                            // Nome Completo / Razão Social
                            Column {
                                Text(
                                    text = "Nome Completo / Razão Social",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = nomeCompleto,
                                    onValueChange = { nomeCompleto = it },
                                    placeholder = { Text("Nome completo ou razão social da empresa", fontSize = 12.sp) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = modernTextFieldColors,
                                    singleLine = true
                                )
                            }

                            // Tipo de Cliente: Física ou Jurídica
                            Column {
                                Text(
                                    text = "Tipo de Cliente *",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable(
                                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                            indication = null
                                        ) { 
                                            tipoPessoa = "Física"
                                            documentoRaw = ""
                                        }
                                    ) {
                                        RadioButton(
                                            selected = tipoPessoa == "Física",
                                            onClick = { 
                                                tipoPessoa = "Física"
                                                documentoRaw = ""
                                            }
                                        )
                                        Text("Física", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable(
                                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                            indication = null
                                        ) { 
                                            tipoPessoa = "Jurídica"
                                            documentoRaw = ""
                                        }
                                    ) {
                                        RadioButton(
                                            selected = tipoPessoa == "Jurídica",
                                            onClick = { 
                                                tipoPessoa = "Jurídica"
                                                documentoRaw = ""
                                            }
                                        )
                                        Text("Jurídica", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            // CPF or CNPJ formatado
                            val labelText = if (tipoPessoa == "Física") "CPF" else "CNPJ"
                            val placeholderText = if (tipoPessoa == "Física") "Ex: 000.000.000-00" else "Ex: 00.000.000/0000-00"
                            Column {
                                Text(
                                    text = labelText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = documentoRaw,
                                    onValueChange = { input ->
                                        val digitsOnly = input.filter { it.isDigit() }
                                        documentoRaw = if (tipoPessoa == "Física") {
                                            formatCpf(digitsOnly)
                                        } else {
                                            formatCnpj(digitsOnly)
                                        }
                                    },
                                    placeholder = { Text(placeholderText, fontSize = 12.sp) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = modernTextFieldColors,
                                    singleLine = true
                                )
                            }
                        }
                    }
                }

                // Card 2: Contato & Localização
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
                                text = "CONTATO & LOCALIZAÇÃO",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Telefone formatado
                            Column {
                                Text(
                                    text = "Número para Contato",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = telefoneRaw,
                                    onValueChange = { input ->
                                        val digitsOnly = input.filter { it.isDigit() }
                                        telefoneRaw = formatPhone(digitsOnly)
                                    },
                                    placeholder = { Text("Ex: (99) 99999-9999", fontSize = 12.sp) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = modernTextFieldColors,
                                    singleLine = true
                                )
                            }

                            // E-mail
                            Column {
                                Text(
                                    text = "E-mail para Contato",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it },
                                    placeholder = { Text("Ex: cliente@email.com", fontSize = 12.sp) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = modernTextFieldColors,
                                    singleLine = true
                                )
                            }

                            // Cidade e Endereço
                            Column {
                                Text(
                                    text = "Cidade e Endereço",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = endereco,
                                    onValueChange = { endereco = it },
                                    placeholder = { Text("Ex: Porto Alegre, Rua das Flores, 450", fontSize = 12.sp) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = modernTextFieldColors,
                                    singleLine = true
                                )
                            }
                        }
                    }
                }

                // Salvar Button
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { salvar() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Salvar Alterações", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    } else if (showAddAmbienteDialog) {
        BackHandler { showAddAmbienteDialog = false }

        var nomeAmb by remember { mutableStateOf("") }
        var areaAmb by remember { mutableStateOf("") }
        var cargaAmb by remember { mutableStateOf("") }
        
        var fixos by remember { mutableIntStateOf(0) }
        var flutuantes by remember { mutableIntStateOf(0) }
        var janelas by remember { mutableIntStateOf(0) }
        var portas by remember { mutableIntStateOf(0) }
        var fontesCalor by remember { mutableIntStateOf(0) }
        var incidenciaSolar by remember { mutableStateOf("Baixa") }

        var diferenteEndereco by remember { mutableStateOf(false) }
        var endInput by remember { mutableStateOf("") }

        var showNameError by remember { mutableStateOf(false) }

        val listState = rememberLazyListState()
        val keyboardController = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current

        val isDark = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)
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
            unfocusedPlaceholderColor = Color(0xFF64748B),
            focusedPlaceholderColor = Color(0xFF64748B),
            errorBorderColor = MaterialTheme.colorScheme.error,
            errorLabelColor = MaterialTheme.colorScheme.error,
            errorContainerColor = inputContainerColor
        )

        LaunchedEffect(listState.isScrollInProgress) {
            if (listState.isScrollInProgress) {
                keyboardController?.hide()
                focusManager.clearFocus()
            }
        }

        val sugerirBtu = remember(areaAmb, fixos, flutuantes, janelas, portas, fontesCalor, incidenciaSolar) {
            val areaVal = areaAmb.toDoubleOrNull() ?: 0.0
            val baseFactor = when (incidenciaSolar) {
                "Alta" -> 800
                "Média" -> 700
                else -> 600
            }
            val pessoas = fixos + flutuantes
            val carga = (areaVal * baseFactor) + (pessoas * 600) + (janelas + portas + fontesCalor) * 600
            if (carga > 0) {
                val suggested = (carga / 1000.0).toInt() * 1000
                if (suggested < 7000) 7000 else suggested
            } else {
                0
            }
        }

        fun salvar() {
            if (nomeAmb.isBlank()) {
                showNameError = true
                Toast.makeText(context, "Nome do ambiente é obrigatório", Toast.LENGTH_SHORT).show()
            } else {
                val areaVal = areaAmb.toDoubleOrNull() ?: 10.0
                val cargaVal = cargaAmb.toIntOrNull() ?: sugerirBtu
                viewModel.salvarAmbiente(
                    Ambiente(
                        clienteId = clienteId,
                        nome = nomeAmb.trim(),
                        areaM2 = areaVal,
                        cargaTermicaBtu = if (cargaVal <= 0) 9000 else cargaVal,
                        fixos = fixos,
                        flutuantes = flutuantes,
                        janelas = janelas,
                        portas = portas,
                        fontesCalor = fontesCalor,
                        incidenciaSolar = incidenciaSolar,
                        endereco = if (diferenteEndereco) endInput.trim() else ""
                    )
                )
                selectedTabIndex = 1
                showAddAmbienteDialog = false
                elegantNotificationMessage = "Ambiente '${nomeAmb.trim()}' cadastrado com sucesso!"
            }
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Cadastrar Ambiente",
                    subtitle = cliente.nome,
                    applyStatusBarPadding = true,
                    onBackClick = { showAddAmbienteDialog = false },
                    actions = {
                        HeaderSaveSquareButton(
                            onClick = { salvar() },
                            containerColor = Color.White.copy(alpha = 0.16f),
                            borderColor = Color.White.copy(alpha = 0.28f),
                            sizeDp = 36.dp,
                            cornerRadiusDp = 10.dp
                        )
                    }
                )
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            LazyColumn(
                state = listState,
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
                // Card 1: Identificação do Ambiente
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
                                text = "IDENTIFICAÇÃO DO AMBIENTE",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Nome do Ambiente
                            Column {
                                Text(
                                    text = "Nome do Ambiente *",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (showNameError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = nomeAmb,
                                    onValueChange = {
                                        nomeAmb = it
                                        if (it.isNotBlank()) showNameError = false
                                    },
                                    placeholder = { Text("Ex: Sala de Reunião, CPD, Living") },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = modernTextFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    singleLine = true,
                                    isError = showNameError,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.MeetingRoom,
                                            contentDescription = null,
                                            tint = if (showNameError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                        )
                                    }
                                )
                                if (showNameError) {
                                    Text(
                                        text = "Nome do ambiente é obrigatório.",
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                                    )
                                }
                            }

                            // Área e Carga Térmica
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Área (m²)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = areaAmb,
                                        onValueChange = { areaAmb = it.replace(',', '.') },
                                        placeholder = { Text("Ex: 25.5") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = modernTextFieldColors,
                                        modifier = Modifier.fillMaxWidth().height(52.dp),
                                        singleLine = true
                                    )
                                }

                                Column(modifier = Modifier.weight(1.2f)) {
                                    Text(
                                        text = "Carga Térmica (BTU)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = cargaAmb,
                                        onValueChange = { cargaAmb = it },
                                        placeholder = { Text("Ex: 12000") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = modernTextFieldColors,
                                        modifier = Modifier.fillMaxWidth().height(52.dp),
                                        singleLine = true
                                    )
                                }
                            }

                            if (sugerirBtu > 0) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Sugestão térmica: $sugerirBtu BTUs",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        TextButton(
                                            onClick = { cargaAmb = sugerirBtu.toString() },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Text("Usar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Card 2: Ocupantes do Ambiente
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(inputBorderWidth, if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "OCUPANTES DO AMBIENTE",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            CounterField(
                                label = "Ocupantes Fixos",
                                value = fixos,
                                onValueChange = { fixos = it }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            CounterField(
                                label = "Ocupantes Flutuantes",
                                value = flutuantes,
                                onValueChange = { flutuantes = it }
                            )
                        }
                    }
                }

                // Card 3: Características Físicas & Incidência Solar
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(inputBorderWidth, if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "CARACTERÍSTICAS FÍSICAS",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            CounterField(
                                label = "Janelas",
                                value = janelas,
                                onValueChange = { janelas = it }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            CounterField(
                                label = "Portas",
                                value = portas,
                                onValueChange = { portas = it }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            CounterField(
                                label = "Fontes de Calor",
                                value = fontesCalor,
                                onValueChange = { fontesCalor = it }
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Incidência Solar",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Baixa", "Média", "Alta").forEach { level ->
                                    val selected = incidenciaSolar == level
                                    val baseColor = when (level) {
                                        "Baixa" -> Color(0xFF047857)
                                        "Média" -> Color(0xFF92400E)
                                        else -> Color(0xFF991B1B)
                                    }
                                    val containerColor = if (selected) baseColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
                                    val contentColor = if (selected) baseColor else MaterialTheme.colorScheme.onSurfaceVariant
                                    val borderColor = if (selected) baseColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = borderColor,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .background(containerColor)
                                            .clickable { incidenciaSolar = level }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                    tint = baseColor
                                                )
                                            }
                                            Text(
                                                text = level,
                                                fontWeight = FontWeight.Bold,
                                                color = contentColor,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Card 4: Localização do Ambiente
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
                                text = "LOCALIZAÇÃO & ENDEREÇO",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Endereço Diferente",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Este ambiente fica em endereço diferente do cliente",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = diferenteEndereco,
                                    onCheckedChange = { 
                                        diferenteEndereco = it
                                        if (!it) endInput = "" 
                                    }
                                )
                            }

                            if (diferenteEndereco) {
                                Column {
                                    Text(
                                        text = "Endereço Completo do Ambiente",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = endInput,
                                        onValueChange = { endInput = it },
                                        placeholder = { Text("Ex: Rua das Flores, 123, Sala 10") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Directions,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth().height(52.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        singleLine = true,
                                        colors = modernTextFieldColors
                                    )
                                }
                            }
                        }
                    }
                }

                // Salvar Button
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { salvar() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Salvar Ambiente", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    } else if (showAddEquipamentoDialog) {
        val suggestedTag = com.priorizedev.brizza.data.model.generateNextEquipmentTag(equipamentos)
        var tag by remember(eqTag, showAddEquipamentoDialog) { mutableStateOf(eqTag.ifEmpty { suggestedTag }) }
        var tipo by remember(eqTipo) { mutableStateOf(eqTipo) }
        var marca by remember(eqMarca, showAddEquipamentoDialog) { mutableStateOf(eqMarca) }
        var modelo by remember(eqModelo) { mutableStateOf(eqModelo) }
        var capacidade by remember(eqCapacidade) { mutableStateOf(eqCapacidade) }
        var dataInstalacao by remember(eqDataInstalacao) { mutableStateOf(eqDataInstalacao) }
        var serial by remember(eqSerial) { mutableStateOf(eqSerial) }
        var observacoes by remember(eqObservacoes) { mutableStateOf(eqObservacoes) }
        var status by remember(eqStatus) { mutableStateOf(eqStatus) }
        
        // Tecnicas
        var potenciaW by remember(eqPotenciaW) { mutableStateOf(eqPotenciaW) }
        var tensao by remember(eqTensao) { mutableStateOf(eqTensao) }
        var sistema by remember(eqSistema) { mutableStateOf(eqSistema) }
        var fluido by remember(eqFluido) { mutableStateOf(eqFluido) }
        var ciclo by remember(eqCiclo) { mutableStateOf(eqCiclo) }
        var fotosEquipamento by remember(eqFotoEtiquetaInterna, eqFotoEtiquetaExterna, showAddEquipamentoDialog) {
            mutableStateOf(listOf(eqFotoEtiquetaInterna, eqFotoEtiquetaExterna).filter { it.isNotBlank() })
        }

        var selectedAmbiente by remember(eqSelectedAmbiente) { mutableStateOf<Ambiente?>(eqSelectedAmbiente) }
        var showQuickAmbienteDialog by remember { mutableStateOf(false) }
        var quickAmbienteNome by remember { mutableStateOf("") }
        var showConfirmNoAmbienteDialog by remember { mutableStateOf(false) }
        var confirmSelectedAmbiente by remember { mutableStateOf<Ambiente?>(null) }
        var confirmAmbDropdownOpen by remember { mutableStateOf(false) }

        // Dropdowns states
        var tipoDropdownExpanded by remember { mutableStateOf(false) }
        var marcaDropdownExpanded by remember { mutableStateOf(false) }
        var capacidadeDropdownExpanded by remember { mutableStateOf(false) }
        var statusDropdownExpanded by remember { mutableStateOf(false) }
        var selectAmbDropdownExpanded by remember { mutableStateOf(false) }

        var tagError by remember { mutableStateOf(false) }
        var ambError by remember { mutableStateOf(false) }

        // Brand dynamic lists variables
        val premiumAtivo by viewModel.premiumAtivo.collectAsStateWithLifecycle()
        val filteredMarcasList = remember(marca, marcasList) {
            if (marca.isBlank() || marcasList.any { it.equals(marca.trim(), ignoreCase = true) }) {
                marcasList
            } else {
                marcasList.filter { it.contains(marca, ignoreCase = true) }
            }
        }
        var showNewBrandInput by remember { mutableStateOf(false) }
        var novaMarcaInput by remember { mutableStateOf("") }

        val isDark = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)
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
            disabledTextColor = MaterialTheme.colorScheme.onSurface,
            disabledBorderColor = inputBorderColor,
            disabledContainerColor = inputContainerColor,
            disabledLabelColor = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            disabledTrailingIconColor = MaterialTheme.colorScheme.onSurface,
            disabledLeadingIconColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
            disabledPlaceholderColor = Color(0xFF64748B),
            unfocusedPlaceholderColor = Color(0xFF64748B),
            focusedPlaceholderColor = Color(0xFF64748B),
            errorBorderColor = MaterialTheme.colorScheme.error,
            errorLabelColor = MaterialTheme.colorScheme.error,
            errorContainerColor = inputContainerColor
        )

        fun salvar() {
            tagError = tag.isBlank()

            if (tag.isBlank()) {
                Toast.makeText(context, "Identificação / TAG é obrigatória", Toast.LENGTH_SHORT).show()
            } else if (selectedAmbiente == null) {
                showConfirmNoAmbienteDialog = true
            } else {
                viewModel.salvarEquipamento(
                    Equipamento(
                        clienteId = clienteId,
                        ambienteId = selectedAmbiente!!.id,
                        tag = tag.trim().uppercase(),
                        tipo = tipo,
                        marca = marca.trim(),
                        modelo = modelo.trim().uppercase(),
                        capacidadeBtu = capacidade.toIntOrNull() ?: 12000,
                        numeroSerie = serial.trim().uppercase(),
                        status = status,
                        dataInstalacao = dataInstalacao,
                        observacoes = observacoes.trim(),
                        potenciaW = potenciaW.trim(),
                        tensao = tensao,
                        sistema = sistema,
                        ciclo = ciclo,
                        fluidoRefrigerante = fluido.trim()
                    ).withFotos(fotosEquipamento)
                )
                selectedTabIndex = 0
                showAddEquipamentoDialog = false
                elegantNotificationMessage = "Equipamento '${tag.trim().uppercase()}' cadastrado com sucesso!"
            }
        }

        val listState = rememberLazyListState()
        val keyboardController = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current

        LaunchedEffect(listState.isScrollInProgress) {
            if (listState.isScrollInProgress) {
                keyboardController?.hide()
                focusManager.clearFocus()
            }
        }

        val datePickerDialog = android.app.DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                dataInstalacao = String.format("%02d/%02d/%d", dayOfMonth, month + 1, year)
            },
            java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
            java.util.Calendar.getInstance().get(java.util.Calendar.MONTH),
            java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH)
        )

        if (showNewBrandInput) {
            AlertDialog(
                onDismissRequest = { showNewBrandInput = false },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Icon",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                },
                title = {
                    Text(
                        text = "Adicionar Nova Marca",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Cadastre uma nova marca de equipamento. Ela ficará salva na sua conta de usuário.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = novaMarcaInput,
                            onValueChange = { novaMarcaInput = it },
                            label = { Text("Nome da Marca*") },
                            placeholder = { Text("Ex: Daitsu, Electrolux") },
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            shape = RoundedCornerShape(14.dp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (novaMarcaInput.isNotBlank()) {
                                val trimmed = novaMarcaInput.trim()
                                viewModel.salvarMarcaEquipamento(trimmed)
                                marca = trimmed
                                showNewBrandInput = false
                                novaMarcaInput = ""
                            } else {
                                Toast.makeText(context, "Nome da marca não pode ser vazio", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cadastrar Marca", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { 
                        showNewBrandInput = false
                        novaMarcaInput = ""
                    }) {
                        Text("Cancelar")
                    }
                },
                shape = RoundedCornerShape(28.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            )
        }

        if (showQuickAmbienteDialog) {
            AlertDialog(
                onDismissRequest = {
                    showQuickAmbienteDialog = false
                    quickAmbienteNome = ""
                },
                icon = {
                    Icon(
                        imageVector = Icons.Default.MeetingRoom,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                },
                title = {
                    Text(
                        text = "Cadastrar Novo Ambiente",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Informe o nome do ambiente para cadastrar e vincular agora a este equipamento:",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = quickAmbienteNome,
                            onValueChange = { quickAmbienteNome = it },
                            label = { Text("Nome do Ambiente*") },
                            placeholder = { Text("Ex: Sala de Reunião, Recepção, Quarto 1") },
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            shape = RoundedCornerShape(14.dp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (quickAmbienteNome.isNotBlank()) {
                                val trimmed = quickAmbienteNome.trim()
                                val novoAmb = Ambiente(
                                    clienteId = clienteId,
                                    nome = trimmed,
                                    areaM2 = 0.0,
                                    cargaTermicaBtu = 0
                                )
                                viewModel.salvarAmbiente(novoAmb)
                                selectedAmbiente = novoAmb
                                ambError = false
                                showQuickAmbienteDialog = false
                                quickAmbienteNome = ""
                                Toast.makeText(context, "Ambiente '$trimmed' cadastrado com sucesso!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Digite o nome do ambiente", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cadastrar e Vincular", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showQuickAmbienteDialog = false
                        quickAmbienteNome = ""
                    }) {
                        Text("Cancelar")
                    }
                },
                shape = RoundedCornerShape(28.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            )
        }

        if (showConfirmNoAmbienteDialog) {
            AlertDialog(
                onDismissRequest = {
                    showConfirmNoAmbienteDialog = false
                    confirmSelectedAmbiente = null
                },
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "Salvar sem ambiente?",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        IconButton(
                            onClick = {
                                showConfirmNoAmbienteDialog = false
                                confirmSelectedAmbiente = null
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Fechar",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "O equipamento '${tag.trim().uppercase()}' será salvo sem ambiente vinculado.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (ambientes.isNotEmpty()) {
                            Text(
                                text = "Ou selecione um ambiente para vincular:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = confirmSelectedAmbiente?.nome ?: "Selecionar ambiente cadastrado...",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Ambiente", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary) },
                                    trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { confirmAmbDropdownOpen = true },
                                    enabled = false,
                                    textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, color = if (confirmSelectedAmbiente != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        disabledTextColor = if (confirmSelectedAmbiente != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        disabledBorderColor = if (confirmSelectedAmbiente != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                        disabledLabelColor = MaterialTheme.colorScheme.primary,
                                        disabledTrailingIconColor = MaterialTheme.colorScheme.primary
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                DropdownMenu(
                                    expanded = confirmAmbDropdownOpen,
                                    onDismissRequest = { confirmAmbDropdownOpen = false },
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)), RoundedCornerShape(14.dp)),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(18.dp)) },
                                        text = { Text("Sem ambiente", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                        onClick = {
                                            confirmSelectedAmbiente = null
                                            confirmAmbDropdownOpen = false
                                        }
                                    )
                                    HorizontalDivider()
                                    ambientes.forEach { amb ->
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Default.MeetingRoom, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                            text = { Text(amb.nome, fontWeight = FontWeight.Medium) },
                                            onClick = {
                                                confirmSelectedAmbiente = amb
                                                confirmAmbDropdownOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val chosenAmb = confirmSelectedAmbiente
                            showConfirmNoAmbienteDialog = false
                            confirmSelectedAmbiente = null
                            viewModel.salvarEquipamento(
                                Equipamento(
                                    clienteId = clienteId,
                                    ambienteId = chosenAmb?.id ?: "",
                                    tag = tag.trim().uppercase(),
                                    tipo = tipo,
                                    marca = marca.trim(),
                                    modelo = modelo.trim().uppercase(),
                                    capacidadeBtu = capacidade.toIntOrNull() ?: 12000,
                                    numeroSerie = serial.trim().uppercase(),
                                    status = status,
                                    dataInstalacao = dataInstalacao,
                                    observacoes = observacoes.trim(),
                                    potenciaW = potenciaW.trim(),
                                    tensao = tensao,
                                    sistema = sistema,
                                    ciclo = ciclo,
                                    fluidoRefrigerante = fluido.trim()
                                ).withFotos(fotosEquipamento)
                            )
                            selectedTabIndex = 0
                            val msg = if (chosenAmb != null) "Equipamento '${tag.trim().uppercase()}' vinculado a '${chosenAmb.nome}' e cadastrado!" else "Equipamento '${tag.trim().uppercase()}' cadastrado com sucesso!"
                            elegantNotificationMessage = msg
                            showAddEquipamentoDialog = false
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (confirmSelectedAmbiente != null) "Vincular e Salvar" else "Salvar Sem Ambiente",
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showConfirmNoAmbienteDialog = false
                            confirmSelectedAmbiente = null
                            showQuickAmbienteDialog = true
                        }
                    ) {
                        Text("Cadastrar Novo Ambiente", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                },
                shape = RoundedCornerShape(24.dp),
                containerColor = MaterialTheme.colorScheme.surface
            )
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Cadastrar Equipamento",
                    subtitle = cliente.nome,
                    applyStatusBarPadding = true,
                    onBackClick = { showAddEquipamentoDialog = false },
                    actions = {
                        HeaderCameraSquareButton(
                            onClick = { startCameraCapture() },
                            onFiveSecondHold = { showLabelModeDialog = true },
                            containerColor = Color.White.copy(alpha = 0.16f),
                            borderColor = Color.White.copy(alpha = 0.28f),
                            sizeDp = 36.dp,
                            cornerRadiusDp = 10.dp
                        )
                        HeaderSaveSquareButton(
                            onClick = { salvar() },
                            containerColor = Color.White.copy(alpha = 0.16f),
                            borderColor = Color.White.copy(alpha = 0.28f),
                            sizeDp = 36.dp,
                            cornerRadiusDp = 10.dp
                        )
                    }
                )
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            LazyColumn(
                state = listState,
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
                // Card 1: Identificação do Equipamento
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
                                text = "IDENTIFICAÇÃO DO EQUIPAMENTO",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Identificador TAG
                            Column {
                                Text(
                                    text = "Identificação / TAG *",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (tagError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = tag,
                                    onValueChange = {
                                        tag = it
                                        tagError = it.isBlank()
                                    },
                                    isError = tagError,
                                    placeholder = { Text("Ex: Split-02, AC-CPD", fontSize = 12.sp) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Tag,
                                            contentDescription = null,
                                            tint = if (tagError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true,
                                    colors = modernTextFieldColors
                                )
                                if (tagError) {
                                    Text(
                                        text = "Identificação / TAG é obrigatória.",
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                                    )
                                }
                            }

                            // Tipo de Equipamento
                            Column {
                                Text(
                                    text = "Tipo de Equipamento *",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = tipo,
                                        onValueChange = {},
                                        readOnly = true,
                                        trailingIcon = {
                                            Icon(
                                                Icons.Default.ArrowDropDown,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        textStyle = LocalTextStyle.current.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 14.sp
                                        ),
                                        colors = modernTextFieldColors,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .clickable { tipoDropdownExpanded = true }
                                    )
                                    DropdownMenu(
                                        expanded = tipoDropdownExpanded,
                                        onDismissRequest = { tipoDropdownExpanded = false },
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp)),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        listOf(
                                            "Split" to Icons.Default.AcUnit,
                                            "Janela" to Icons.Default.GridOn,
                                            "Central" to Icons.Default.Settings,
                                            "Fan Coil" to Icons.Default.Air,
                                            "Cassete" to Icons.Default.TripOrigin,
                                            "Piso Teto" to Icons.Default.Layers,
                                            "Chiller" to Icons.Default.Kitchen
                                        ).forEach { (t, icon) ->
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                                text = { Text(t, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface) },
                                                onClick = {
                                                    tipo = t
                                                    tipoDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Marca
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Marca *",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = marca,
                                        onValueChange = {
                                            marca = it
                                            marcaDropdownExpanded = true
                                        },
                                        placeholder = { Text("Selecione ou digite para buscar", fontSize = 12.sp) },
                                        trailingIcon = {
                                            IconButton(onClick = { marcaDropdownExpanded = !marcaDropdownExpanded }) {
                                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        colors = modernTextFieldColors,
                                        shape = RoundedCornerShape(12.dp),
                                        singleLine = true
                                    )
                                    DropdownMenu(
                                        expanded = marcaDropdownExpanded,
                                        onDismissRequest = { marcaDropdownExpanded = false },
                                        properties = androidx.compose.ui.window.PopupProperties(focusable = false),
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp))
                                            .heightIn(max = 280.dp),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        if (filteredMarcasList.isEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text("Nenhuma marca encontrada") },
                                                onClick = {}
                                            )
                                        } else {
                                            filteredMarcasList.forEach { m ->
                                                val isSelected = m.equals(marca.trim(), ignoreCase = true)
                                                DropdownMenuItem(
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Label,
                                                            contentDescription = null,
                                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    },
                                                    text = {
                                                        Text(
                                                            text = m,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                        )
                                                    },
                                                    onClick = {
                                                        marca = m
                                                        marcaDropdownExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                                
                                Button(
                                    onClick = { showNewBrandInput = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                        contentColor = MaterialTheme.colorScheme.primary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddCircleOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Cadastrar Nova Marca",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            // Modelo
                            Column {
                                Text(
                                    text = "Modelo",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = modelo,
                                    onValueChange = { modelo = it },
                                    placeholder = { Text("Ex: ASNW09GDSH0", fontSize = 12.sp) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = modernTextFieldColors,
                                    singleLine = true
                                )
                            }

                            // Capacidade Térmica (BTU/h)
                            Column {
                                Text(
                                    text = "Capacidade Térmica (BTU/h) *",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = "$capacidade BTU/h",
                                        onValueChange = {},
                                        readOnly = true,
                                        trailingIcon = {
                                            Icon(
                                                Icons.Default.ArrowDropDown,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        textStyle = LocalTextStyle.current.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 14.sp
                                        ),
                                        colors = modernTextFieldColors,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .clickable { capacidadeDropdownExpanded = true }
                                    )
                                    DropdownMenu(
                                        expanded = capacidadeDropdownExpanded,
                                        onDismissRequest = { capacidadeDropdownExpanded = false },
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp)),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        listOf("9000", "12000", "18000", "24000", "30000", "36000", "48000", "60000").forEach { cap ->
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Default.Thermostat, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                                text = { Text("$cap BTU/h", fontWeight = FontWeight.Medium) },
                                                onClick = {
                                                    capacidade = cap
                                                    capacidadeDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Card 2: Ambiente / Localização
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(inputBorderWidth, if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "AMBIENTE / LOCALIZAÇÃO",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Column {
                                Text(
                                    text = "Ambiente Instalado",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = selectedAmbiente?.nome ?: "Sem ambiente",
                                        onValueChange = {},
                                        readOnly = true,
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.MeetingRoom,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                            )
                                        },
                                        trailingIcon = {
                                            Icon(
                                                Icons.Default.ArrowDropDown,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        textStyle = LocalTextStyle.current.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 14.sp
                                        ),
                                        colors = modernTextFieldColors,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .clickable { selectAmbDropdownExpanded = true }
                                    )
                                    DropdownMenu(
                                        expanded = selectAmbDropdownExpanded,
                                        onDismissRequest = { selectAmbDropdownExpanded = false },
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp)),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(18.dp)) },
                                            text = { Text("Sem ambiente", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                            onClick = {
                                                selectedAmbiente = null
                                                selectAmbDropdownExpanded = false
                                            }
                                        )
                                        if (ambientes.isNotEmpty()) {
                                            HorizontalDivider()
                                            ambientes.forEach { amb ->
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Default.MeetingRoom, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                                    text = { Text(amb.nome, fontWeight = FontWeight.Medium) },
                                                    onClick = {
                                                        selectedAmbiente = amb
                                                        ambError = false
                                                        selectAmbDropdownExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { showQuickAmbienteDialog = true },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Cadastrar novo ambiente",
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

                // Card 3: Especificações Técnicas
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
                                text = "ESPECIFICAÇÕES TÉCNICAS",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Número de Série
                            Column {
                                Text(
                                    text = "Número de Série / Chassi",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = serial,
                                    onValueChange = { serial = it },
                                    placeholder = { Text("Ex: S/N 847293-A", fontSize = 12.sp) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = modernTextFieldColors,
                                    singleLine = true
                                )
                            }

                            // Potência & Tensão
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Potência (Watts)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = potenciaW,
                                        onValueChange = { potenciaW = it },
                                        placeholder = { Text("Ex: 1080W", fontSize = 12.sp) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = modernTextFieldColors,
                                        singleLine = true
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Tensão *",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = tensao,
                                        onValueChange = { tensao = it },
                                        placeholder = { Text("Ex: 220V", fontSize = 12.sp) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = modernTextFieldColors,
                                        singleLine = true
                                    )
                                }
                            }

                            // Gás
                            SelectableBadgeRow(
                                title = "Gás Refrigerante *",
                                options = listOf("R-410A", "R-32", "R-22"),
                                selectedValue = fluido,
                                onSelected = { fluido = it },
                                activeColor = MaterialTheme.colorScheme.primary,
                                textColor = MaterialTheme.colorScheme.onPrimary
                            )

                            // Ciclo
                            SelectableBadgeRow(
                                title = "Ciclo de Funcionamento *",
                                options = listOf("Frio", "Quente", "Quente/Frio"),
                                selectedValue = ciclo,
                                onSelected = { ciclo = it },
                                activeColor = MaterialTheme.colorScheme.primary,
                                textColor = MaterialTheme.colorScheme.onPrimary
                            )

                            // Tecnologia
                            SelectableBadgeRow(
                                title = "Tecnologia (Compressor) *",
                                options = listOf("Inverter", "Convencional"),
                                selectedValue = sistema,
                                onSelected = { sistema = it },
                                activeColor = MaterialTheme.colorScheme.primary,
                                textColor = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                // Card 4: Detalhes Adicionais & Status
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
                                text = "DETALHES ADICIONAIS & STATUS",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Data de Instalação
                            Column {
                                Text(
                                    text = "Data de Instalação",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = dataInstalacao,
                                        onValueChange = { dataInstalacao = it },
                                        readOnly = true,
                                        placeholder = { Text("Selecione a data de instalação", fontSize = 12.sp) },
                                        trailingIcon = {
                                            IconButton(onClick = { datePickerDialog.show() }) {
                                                Icon(
                                                    Icons.Default.CalendarToday,
                                                    contentDescription = "Selecionar data",
                                                    tint = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        textStyle = LocalTextStyle.current.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 14.sp
                                        ),
                                        colors = modernTextFieldColors,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .clickable { datePickerDialog.show() }
                                    )
                                }
                            }

                            // Observações Gerais
                            Column {
                                Text(
                                    text = "Observações Gerais",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = observacoes,
                                    onValueChange = { observacoes = it },
                                    placeholder = { Text("Insira o histórico rápido, acesso ou restrição", fontSize = 12.sp) },
                                    colors = modernTextFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(100.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    maxLines = 4
                                )
                            }

                            // Status Geral
                            SelectableBadgeRow(
                                title = "Status do Equipamento *",
                                options = listOf("Ativo", "Inativo", "Manutenção"),
                                selectedValue = status,
                                onSelected = { status = it },
                                activeColor = when (status) {
                                    "Ativo" -> Color(0xFF047857)
                                    "Inativo" -> Color(0xFF991B1B)
                                    else -> Color(0xFFF59E0B)
                                },
                                textColor = Color.White
                            )
                        }
                    }
                }

                // Card 5: Fotos do Equipamento
                item {
                    EtiquetasEquipamentoFormCard(
                        fotos = fotosEquipamento,
                        onFotosChanged = { fotosEquipamento = it },
                        isPremium = premiumAtivo,
                        onPremiumRequired = {
                            viewModel.triggerLimitation("Limite do Plano FREE! O anexo de fotos nos Equipamentos é exclusivo do plano PREMIUM.")
                        }
                    )
                }

                // Salvar Button
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { salvar() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Salvar Equipamento", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    } else {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = cliente.nome,
                    subtitle = "${equipamentos.size} ${if (equipamentos.size == 1) "máquina" else "máquinas"} • ${ambientes.size} ${if (ambientes.size == 1) "ambiente" else "ambientes"}",
                    applyStatusBarPadding = true,
                    onBackClick = onBack,
                    actions = {
                        Box {
                            IconButton(
                                onClick = { showMenu = !showMenu },
                                modifier = Modifier.size(36.dp)
                            ) {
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
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Ficha do Cliente") },
                                    leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        isShowingFullProfilePage = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Ordens de Serviço") },
                                    leadingIcon = { Icon(Icons.Default.Assignment, contentDescription = null) },
                                    modifier = Modifier.testTag("menu_item_ordens_cliente"),
                                    onClick = {
                                        showMenu = false
                                        isShowingClientOrdens = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Ficha em PDF") },
                                    leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        val reportFile = ReportUtils.generateClientFullReportPdf(
                                            context = context,
                                            cliente = cliente,
                                            ambientes = ambientes,
                                            equipamentos = equipamentos,
                                            ordens = ordens
                                        )
                                        if (reportFile != null) {
                                            ReportUtils.sharePdf(context, reportFile)
                                        } else {
                                            Toast.makeText(context, "Erro ao gerar relatório", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Relatórios de serviços") },
                                    leadingIcon = { Icon(Icons.Default.Summarize, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        isShowingRelatorioServicos = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("QR Codes") },
                                    leadingIcon = { Icon(Icons.Default.QrCode2, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        if (!viewModel.premiumAtivo.value) {
                                            viewModel.triggerLimitation("Limite do Plano FREE! A geração e gerenciamento de QR Codes é exclusiva para membros do plano PREMIUM.")
                                        } else {
                                            isShowingQrCodesScreen = true
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Acesso do Cliente") },
                                    leadingIcon = { Icon(Icons.Default.VpnKey, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        if (!viewModel.premiumAtivo.value) {
                                            viewModel.triggerLimitation("Limite do Plano FREE! A ativação e gerenciamento do Acesso do Cliente é exclusiva para membros do plano PREMIUM.")
                                        } else {
                                            isShowingConfigAcessoCliente = true
                                        }
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Excluir Cliente", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        showMenu = false
                                        showDeleteConfirmDialog = true
                                    }
                                )
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = innerPadding.calculateTopPadding(),
                    bottom = 0.dp,
                    start = innerPadding.calculateStartPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                    end = innerPadding.calculateEndPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
            ) {
            // Tabs: Máquinas (primeiro / padrão) e Ambientes
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = Color(0xFF0189FB)
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("Máquinas (${equipamentos.size})") }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text("Ambientes (${ambientes.size})") }
                )
            }

            // Tab contents
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .padding(16.dp)
            ) {
                if (selectedTabIndex == 0) {
                    // Equipamentos list
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Máquinas do Cliente", fontWeight = FontWeight.Bold)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Hold5sCameraIconButton(
                                    onClick = { startCameraCapture() },
                                    onFiveSecondHold = { showLabelModeDialog = true },
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Button(
                                    onClick = { resetEquipmentForm(null); showAddEquipamentoDialog = true },
                                    modifier = Modifier.height(36.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Máquina", fontSize = 12.sp)
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))

                        if (equipamentos.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Nenhum equipamento registrado.", color = Color.Gray)
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(equipamentos) { equipamento ->
                                    // Match corresponding environment name if possible
                                    val localAmbNome = if (equipamento.ambienteId.isBlank()) "Sem ambiente" else (ambientes.find { it.id == equipamento.ambienteId }?.nome ?: "Sem ambiente")
                                    
                                    Box {
                                        Card(
                                            modifier = Modifier.fillMaxWidth()
                                                .combinedClickable(
                                                    onClick = { onNavigateToEquipamentoDetails(equipamento.id) },
                                                    onLongClick = { selectedEquipamentoForMenu = equipamento }
                                                ),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${equipamento.marca} • ${equipamento.capacidadeBtu} BTU/h",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 15.sp,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Surface(
                                                            color = MaterialTheme.colorScheme.primaryContainer,
                                                            shape = RoundedCornerShape(4.dp)
                                                        ) {
                                                            Text(equipamento.tag, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                                        }
                                                        Text("Gás: ${equipamento.fluidoRefrigerante}", fontSize = 12.sp, color = Color.Gray)
                                                    }
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text("Local: $localAmbNome", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                                                }
                                                
                                                // Interactive Status Badge on the right
                                                val badgeColor = when (equipamento.status.lowercase()) {
                                                    "ativo" -> Color(0xFFECFDF5) to Color(0xFF047857)
                                                    "inativo" -> Color(0xFFF8FAFC) to Color(0xFF0F172A)
                                                    "manutenção", "manutencao" -> Color(0xFFFEF7E0) to Color(0xFF92400E)
                                                    else -> Color(0xFFECFDF5) to Color(0xFF047857)
                                                }
                                                
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(badgeColor.first)
                                                        .clickable {
                                                            val nextStatus = when (equipamento.status.lowercase()) {
                                                                "ativo" -> "Inativo"
                                                                "inativo" -> "Manutenção"
                                                                else -> "Ativo"
                                                            }
                                                            viewModel.salvarEquipamento(equipamento.copy(status = nextStatus))
                                                            Toast.makeText(context, "Status alterado para $nextStatus", Toast.LENGTH_SHORT).show()
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(badgeColor.second))
                                                        Text(
                                                            text = equipamento.status.uppercase(),
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = badgeColor.second
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        DropdownMenu(
                                            expanded = (selectedEquipamentoForMenu == equipamento),
                                            onDismissRequest = { selectedEquipamentoForMenu = null }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Duplicar Equipamento") },
                                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                onClick = {
                                                    val duplicated = equipamento.copy(
                                                        id = com.priorizedev.brizza.data.model.generateRandomId(),
                                                        tag = "${equipamento.tag} - Cópia",
                                                        status = "Ativo"
                                                    )
                                                    viewModel.salvarEquipamento(duplicated)
                                                    selectedEquipamentoForMenu = null
                                                    Toast.makeText(context, "Equipamento duplicado com sucesso!", Toast.LENGTH_LONG).show()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Add Ordem de Serviço") },
                                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                onClick = {
                                                    selectedEquipamentoForMenu = null
                                                    onNavigateToOrdemForm(equipamento.id)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Editar Equipamento") },
                                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                onClick = {
                                                    selectedEquipamentoForMenu = null
                                                    onNavigateToEquipamentoDetails(equipamento.id)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (selectedTabIndex == 1) {
                    // Ambientes list
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Ambientes Cadastrados", fontWeight = FontWeight.Bold)
                            Button(
                                onClick = { showAddAmbienteDialog = true },
                                modifier = Modifier.height(36.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ambiente", fontSize = 12.sp)
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))

                        if (ambientes.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Nenhum ambiente registrado.", color = Color.Gray)
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ambientes) { ambiente ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onNavigateToAmbienteDetails(ambiente.id) },
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.HomeWork,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(end = 12.dp).size(24.dp)
                                                )
                                                Column {
                                                    Text(ambiente.nome, fontWeight = FontWeight.Bold)
                                                    Text("Área: ${ambiente.areaM2} m² | Carga: ${ambiente.cargaTermicaBtu} BTU/h", fontSize = 12.sp, color = Color.Gray)
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.Default.ChevronRight,
                                                contentDescription = "Ver Detalhes",
                                                tint = Color.Gray,
                                                modifier = Modifier.size(20.dp)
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

            // Custom elegant notification bar overlay at top center of ClienteDetalhesScreen
            AnimatedVisibility(
                visible = elegantNotificationMessage != null,
                enter = androidx.compose.animation.slideInVertically(initialOffsetY = { -it }) + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.slideOutVertically(targetOffsetY = { -it }) + androidx.compose.animation.fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                    .zIndex(100f)
            ) {
                val isDarkBanner = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDarkBanner) Color(0xFF161E2E) else Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isDarkBanner) Color(0xFF10B981).copy(alpha = 0.45f) else Color(0xFF10B981).copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 500.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .fillMaxHeight()
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        listOf(Color(0xFF10B981), Color(0xFF059669))
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(
                                        Color(0xFF10B981).copy(alpha = if (isDarkBanner) 0.2f else 0.12f),
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isDarkBanner) Color(0xFF34D399) else Color(0xFF059669),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Sucesso",
                                    color = if (isDarkBanner) Color(0xFF34D399) else Color(0xFF059669),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.5.sp,
                                    letterSpacing = 0.4.sp
                                )
                                Text(
                                    text = elegantNotificationMessage ?: "",
                                    color = if (isDarkBanner) Color.White else Color(0xFF0F172A),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    lineHeight = 18.sp
                                )
                            }
                            IconButton(
                                onClick = { elegantNotificationMessage = null },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Fechar",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Redirecionado para visualização em página inteira

    // Dialog Novo Equipamento (Desativado - Redirecionado para visualização em página inteira)
    if (false && showAddEquipamentoDialog) {
        val nextIndex = (equipamentos.size + 1)
        var tag by remember { mutableStateOf("AC-${nextIndex.toString().padStart(2, '0')}") }
        var tipo by remember { mutableStateOf("Split") }
        var marca by remember { mutableStateOf("") }
        var modelo by remember { mutableStateOf("") }
        var capacidade by remember { mutableStateOf("12000") }
        var dataInstalacao by remember { mutableStateOf("") }
        var serial by remember { mutableStateOf("") }
        var observacoes by remember { mutableStateOf("") }
        var status by remember { mutableStateOf("Ativo") }
        
        // Tecnicas
        var potenciaW by remember { mutableStateOf("") }
        var tensao by remember { mutableStateOf("220") }
        var sistema by remember { mutableStateOf("Inverter") }
        var fluido by remember { mutableStateOf("R-410A") }
        var ciclo by remember { mutableStateOf("Frio") }

        var selectedAmbiente by remember { mutableStateOf<Ambiente?>(null) }

        // Dropdowns states
        var tipoDropdownExpanded by remember { mutableStateOf(false) }
        var marcaDropdownExpanded by remember { mutableStateOf(false) }
        var capacidadeDropdownExpanded by remember { mutableStateOf(false) }
        var statusDropdownExpanded by remember { mutableStateOf(false) }
        var selectAmbDropdownExpanded by remember { mutableStateOf(false) }

        var tagError by remember { mutableStateOf(false) }
        var ambError by remember { mutableStateOf(false) }

        val borderColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color(0xFFCBD5E1),
            unfocusedBorderColor = Color(0xFFE2E8F0),
            disabledBorderColor = Color(0xFFE2E8F0),
            errorBorderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
            focusedLabelColor = Color.Gray,
            unfocusedLabelColor = Color.Gray,
            disabledLabelColor = Color.Gray,
            disabledTextColor = MaterialTheme.colorScheme.onSurface,
            disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val fieldTextStyle = LocalTextStyle.current.copy(fontSize = 13.sp)

        val scrollState = rememberLazyListState()
        val kbController = LocalSoftwareKeyboardController.current
        val focManager = LocalFocusManager.current

        LaunchedEffect(scrollState.isScrollInProgress) {
            if (scrollState.isScrollInProgress) {
                kbController?.hide()
                focManager.clearFocus()
            }
        }

        val datePickerDialog = android.app.DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                dataInstalacao = String.format("%02d/%02d/%d", dayOfMonth, month + 1, year)
            },
            java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
            java.util.Calendar.getInstance().get(java.util.Calendar.MONTH),
            java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH)
        )

        Dialog(
            onDismissRequest = { showAddEquipamentoDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        indication = null,
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    ) {
                        focManager.clearFocus()
                        kbController?.hide()
                    },
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 24.dp)
                        .imePadding()
                        .fillMaxWidth()
                        .clickable(
                            indication = null,
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        ) {
                            focManager.clearFocus()
                            kbController?.hide()
                        },
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Header with gradient
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        colors = listOf(Color(0xFF3F51B5), Color(0xFF00BCD4))
                                    ),
                                    shape = RoundedCornerShape(topStart = 23.dp, topEnd = 23.dp)
                                )
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color.White.copy(alpha = 0.25f), shape = CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AcUnit,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Cadastrar Equipamento",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { showAddEquipamentoDialog = false },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(Color.White.copy(alpha = 0.15f), shape = CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Fechar",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        // Form Scrollable
                        LazyColumn(
                            state = scrollState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 440.dp)
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // SEÇÃO 1: INFORMAÇÕES BÁSICAS
                            item {
                                HighlightedSectionHeader(
                                    title = "Informações Básicas",
                                    icon = Icons.Default.Info,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            // Field Tipo
                            item {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = tipo,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Tipo de Equipamento*", fontSize = 11.sp) },
                                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { tipoDropdownExpanded = true },
                                        enabled = false,
                                        textStyle = fieldTextStyle,
                                        colors = borderColors,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    DropdownMenu(
                                        expanded = tipoDropdownExpanded,
                                        onDismissRequest = { tipoDropdownExpanded = false }
                                    ) {
                                        listOf("Split", "Janela", "Central", "Fan Coil", "Cassete", "Piso Teto", "Chiller").forEach { t ->
                                            DropdownMenuItem(
                                                text = { Text(t) },
                                                onClick = {
                                                    tipo = t
                                                    tipoDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Field Marca
                            item {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = marca,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Marca*", fontSize = 11.sp) },
                                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { marcaDropdownExpanded = true },
                                        enabled = false,
                                        textStyle = fieldTextStyle,
                                        colors = borderColors,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    DropdownMenu(
                                        expanded = marcaDropdownExpanded,
                                        onDismissRequest = { marcaDropdownExpanded = false }
                                    ) {
                                        listOf("LG", "Samsung", "Daikin", "Carrier", "Midea", "Gree", "Fujitsu", "Elgin", "Consul", "Springer").forEach { m ->
                                            DropdownMenuItem(
                                                text = { Text(m) },
                                                onClick = {
                                                    marca = m
                                                    marcaDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Field Modelo
                            item {
                                OutlinedTextField(
                                    value = modelo,
                                    onValueChange = { modelo = it },
                                    label = { Text("Modelo", fontSize = 11.sp) },
                                    placeholder = { Text("Ex: ASNW09GDSH0") },
                                    textStyle = fieldTextStyle,
                                    colors = borderColors,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    singleLine = true
                                )
                            }

                            // Field Capacidade (BTU/h)
                            item {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = "$capacidade BTU/h",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Capacidade Térmica (BTU/h)*", fontSize = 11.sp) },
                                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { capacidadeDropdownExpanded = true },
                                        enabled = false,
                                        textStyle = fieldTextStyle,
                                        colors = borderColors,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    DropdownMenu(
                                        expanded = capacidadeDropdownExpanded,
                                        onDismissRequest = { capacidadeDropdownExpanded = false }
                                    ) {
                                        listOf("9000", "12000", "18000", "24000", "30000", "36000", "48000", "60000").forEach { cap ->
                                            DropdownMenuItem(
                                                text = { Text("$cap BTU/h") },
                                                onClick = {
                                                    capacidade = cap
                                                    capacidadeDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // SEÇÃO 2: LOCALIZAÇÃO
                            item {
                                HighlightedSectionHeader(
                                    title = "Localização",
                                    icon = Icons.Default.LocationOn,
                                    color = Color(0xFF8B5CF6)
                                )
                            }
                            // Select Ambiente dropdown
                            item {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = selectedAmbiente?.nome ?: "Selecionar Ambiente*",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Ambiente Vinculado*", fontSize = 11.sp, color = Color(0xFF8B5CF6)) },
                                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color(0xFF8B5CF6)) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectAmbDropdownExpanded = true },
                                        enabled = false,
                                        isError = ambError,
                                        textStyle = fieldTextStyle.copy(color = if (selectedAmbiente != null) MaterialTheme.colorScheme.onSurface else Color(0xFF8B5CF6)),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            disabledTextColor = if (selectedAmbiente != null) MaterialTheme.colorScheme.onSurface else Color(0xFF8B5CF6),
                                            disabledBorderColor = if (ambError) MaterialTheme.colorScheme.error else Color(0xFFCC99FF),
                                            disabledLabelColor = Color(0xFF8B5CF6),
                                            disabledTrailingIconColor = Color(0xFF8B5CF6)
                                        ),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    DropdownMenu(
                                        expanded = selectAmbDropdownExpanded,
                                        onDismissRequest = { selectAmbDropdownExpanded = false }
                                    ) {
                                        if (ambientes.isEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text("Nenhum ambiente cadastrado. Cadastre primeiro.") },
                                                onClick = { selectAmbDropdownExpanded = false }
                                            )
                                        } else {
                                            ambientes.forEach { amb ->
                                                DropdownMenuItem(
                                                    text = { Text(amb.nome) },
                                                    onClick = {
                                                        selectedAmbiente = amb
                                                        ambError = false
                                                        selectAmbDropdownExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // SEÇÃO 3: INSTALAÇÃO & DATA
                            item {
                                HighlightedSectionHeader(
                                    title = "Instalação",
                                    icon = Icons.Default.CalendarMonth,
                                    color = Color(0xFFE28743)
                                )
                            }

                            // Field Data Instalacao (abrir calendario native)
                            item {
                                OutlinedTextField(
                                    value = dataInstalacao,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Data da Instalação", fontSize = 11.sp) },
                                    placeholder = { Text("Selecione no calendário...") },
                                    trailingIcon = {
                                        IconButton(onClick = { datePickerDialog.show() }) {
                                            Icon(imageVector = Icons.Default.DateRange, contentDescription = "Selecionar data")
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { datePickerDialog.show() },
                                    enabled = false,
                                    textStyle = fieldTextStyle,
                                    colors = borderColors,
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }

                            // Field Numero de Serie
                            item {
                                OutlinedTextField(
                                    value = serial,
                                    onValueChange = { serial = it },
                                    label = { Text("Número de Série / Chapa", fontSize = 11.sp) },
                                    placeholder = { Text("Ex: SN-1823901-X") },
                                    textStyle = fieldTextStyle,
                                    colors = borderColors,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    singleLine = true
                                )
                            }

                            // Field Observacoes
                            item {
                                OutlinedTextField(
                                    value = observacoes,
                                    onValueChange = { observacoes = it },
                                    label = { Text("Observações Técnicas / Notas", fontSize = 11.sp) },
                                    placeholder = { Text("Ex: Fica próximo à janela, sol a tarde...") },
                                    textStyle = fieldTextStyle,
                                    colors = borderColors,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    maxLines = 3
                                )
                            }

                            // SEÇÃO 4: STATUS
                            item {
                                HighlightedSectionHeader(
                                    title = "Status de Operação",
                                    icon = Icons.Default.SettingsSuggest,
                                    color = Color(0xFF047857)
                                )
                            }
                            item {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = status,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Status", fontSize = 11.sp) },
                                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { statusDropdownExpanded = true },
                                        enabled = false,
                                        textStyle = fieldTextStyle,
                                        colors = borderColors,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    DropdownMenu(
                                        expanded = statusDropdownExpanded,
                                        onDismissRequest = { statusDropdownExpanded = false }
                                    ) {
                                        listOf("Ativo", "Em Manutenção", "Desativado").forEach { st ->
                                            DropdownMenuItem(
                                                text = { Text(st) },
                                                onClick = {
                                                    status = st
                                                    statusDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // SEÇÃO 5: INFORMAÇÕES TÉCNICAS
                            item {
                                HighlightedSectionHeader(
                                    title = "Informações Técnicas",
                                    icon = Icons.Default.Settings,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            // Field Potencia (W)
                            item {
                                OutlinedTextField(
                                    value = potenciaW,
                                    onValueChange = { potenciaW = it },
                                    label = { Text("Potência (Watts)", fontSize = 11.sp) },
                                    placeholder = { Text("Ex: 1080") },
                                    textStyle = fieldTextStyle,
                                    colors = borderColors,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    singleLine = true
                                )
                            }

                            // Field Tensao (110, 220, 380)
                            item {
                                Text("Tensão de Alimentação", style = MaterialTheme.typography.bodySmall, color = Color.Gray, modifier = Modifier.padding(start = 4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("110", "220", "380").forEach { v ->
                                        val selected = tensao == v
                                        val containerColor = if (selected) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                        val contentColor = if (selected) MaterialTheme.colorScheme.error else Color.Gray
                                        val borderColor = if (selected) MaterialTheme.colorScheme.error else Color.Transparent
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                                                .background(containerColor)
                                                .clickable { tensao = v },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(v, fontWeight = FontWeight.Bold, color = contentColor, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }

                            // Field Sistema (Convencional, Inverter)
                            item {
                                Text("Sistema de Compressor", style = MaterialTheme.typography.bodySmall, color = Color.Gray, modifier = Modifier.padding(start = 4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Convencional", "Inverter").forEach { s ->
                                        val selected = sistema == s
                                        val containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                        val contentColor = if (selected) MaterialTheme.colorScheme.primary else Color.Gray
                                        val borderColor = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                                                .background(containerColor)
                                                .clickable { sistema = s },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(s, fontWeight = FontWeight.Bold, color = contentColor, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }

                            // Field Gas refrigerante (R-22, R-410A, R-32)
                            item {
                                Text("Gás Refrigerante", style = MaterialTheme.typography.bodySmall, color = Color.Gray, modifier = Modifier.padding(start = 4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("R-22", "R-410A", "R-32").forEach { g ->
                                        val selected = fluido == g
                                        val containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                        val contentColor = if (selected) MaterialTheme.colorScheme.secondary else Color.Gray
                                        val borderColor = if (selected) MaterialTheme.colorScheme.secondary else Color.Transparent
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                                                .background(containerColor)
                                                .clickable { fluido = g },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(g, fontWeight = FontWeight.Bold, color = contentColor, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }

                            // Field Ciclo (Frio, Quente-frio, quente)
                            item {
                                Text("Ciclo de Operação", style = MaterialTheme.typography.bodySmall, color = Color.Gray, modifier = Modifier.padding(start = 4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Frio", "Quente-Frio", "Quente").forEach { c ->
                                        val selected = ciclo == c
                                        val containerColor = if (selected) Color(0xFFE0F7FA) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                        val contentColor = if (selected) Color(0xFF006064) else Color.Gray
                                        val borderColor = if (selected) Color(0xFF006064) else Color.Transparent
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                                                .background(containerColor)
                                                .clickable { ciclo = c },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(c, fontWeight = FontWeight.Bold, color = contentColor, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }

                            // TAG / Identificacao
                            item {
                                OutlinedTextField(
                                    value = tag,
                                    onValueChange = { 
                                        tag = it
                                        if (it.isNotEmpty()) tagError = false
                                    },
                                    label = { Text("TAG / Identificação da Máquina *", fontSize = 11.sp) },
                                    placeholder = { Text("Ex: TAC-01, SPLIT-05") },
                                    isError = tagError,
                                    supportingText = if (tagError) {
                                        { Text("A identificação TAG é obrigatória!", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error) }
                                    } else null,
                                    textStyle = fieldTextStyle,
                                    colors = borderColors,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    singleLine = true
                                )
                            }
                        }

                        Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // Dialog Confirm / Dismiss Actions
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { showAddEquipamentoDialog = false },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Cancelar", fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    val finalAmb = selectedAmbiente
                                    if (tag.isBlank()) {
                                        tagError = true
                                        Toast.makeText(context, "⚠️ A TAG do equipamento é obrigatória!", Toast.LENGTH_SHORT).show()
                                    } else if (finalAmb == null) {
                                        ambError = true
                                        Toast.makeText(context, "⚠️ Selecione um ambiente para a máquina!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        viewModel.salvarEquipamento(
                                            Equipamento(
                                                clienteId = clienteId,
                                                ambienteId = finalAmb.id,
                                                tag = tag.trim().uppercase(),
                                                marca = marca,
                                                modelo = modelo.trim(),
                                                numeroSerie = serial.trim(),
                                                tipo = tipo,
                                                capacidadeBtu = capacidade.toIntOrNull() ?: 9000,
                                                fluidoRefrigerante = fluido,
                                                status = status,
                                                dataInstalacao = dataInstalacao,
                                                observacoes = observacoes.trim(),
                                                potenciaW = potenciaW.trim(),
                                                tensao = tensao,
                                                sistema = sistema,
                                                ciclo = ciclo
                                            )
                                        )
                                        Toast.makeText(context, "Módulos de ar condicionado '${tag.trim().uppercase()}' salvo com sucesso!", Toast.LENGTH_LONG).show()
                                        showAddEquipamentoDialog = false
                                    }
                                },
                                modifier = Modifier.weight(1.2f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3F51B5))
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Salvar", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (isShowingFullProfilePage && !isShowingConfigAcessoCliente) {
        androidx.activity.compose.BackHandler {
            isShowingFullProfilePage = false
        }
        val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
        val isDark = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)
        val fineBorder = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0))
        val fineDividerColor = if (isDark) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFFE2E8F0)
        val phoneDigits = cliente.telefone.filter { it.isDigit() }

        var showFichaMenu by remember { mutableStateOf(false) }

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Ficha do Cliente",
                    subtitle = cliente.nome,
                    applyStatusBarPadding = true,
                    onBackClick = { isShowingFullProfilePage = false },
                    actions = {
                        Box {
                            IconButton(onClick = { showFichaMenu = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Mais opções",
                                    tint = Color.White
                                )
                            }
                            DropdownMenu(
                                expanded = showFichaMenu,
                                onDismissRequest = { showFichaMenu = false },
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Gerar PDF") },
                                    leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                                    onClick = {
                                        showFichaMenu = false
                                        val reportFile = ReportUtils.generateClientFullReportPdf(
                                            context = context,
                                            cliente = cliente,
                                            ambientes = ambientes,
                                            equipamentos = equipamentos,
                                            ordens = ordens
                                        )
                                        if (reportFile != null) {
                                            ReportUtils.sharePdf(context, reportFile)
                                        } else {
                                            Toast.makeText(context, "Erro ao gerar PDF", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Editar") },
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                    onClick = {
                                        showFichaMenu = false
                                        isShowingFullProfilePage = false
                                        showEditClienteDialog = true
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Excluir", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        showFichaMenu = false
                                        showDeleteConfirmDialog = true
                                    }
                                )
                            }
                        }
                    }
                )
            }
        ) { pad ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
                    .background(MaterialTheme.colorScheme.background)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // PROFILE HEADER CARD (Remodelado e mais compacto)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = fineBorder
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Container das iniciais menor
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0189FB).copy(alpha = 0.10f))
                                    .border(BorderStroke(1.dp, Color(0xFF0189FB).copy(alpha = 0.25f)), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cliente.nome.take(2).uppercase(),
                                    color = Color(0xFF0189FB),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = cliente.nome,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                if (cliente.nomeCompleto.isNotBlank() && cliente.nomeCompleto != cliente.nome) {
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = cliente.nomeCompleto,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                // Modern Pill Badge for Client Type
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF0189FB).copy(alpha = 0.08f),
                                    border = BorderStroke(0.8.dp, Color(0xFF0189FB).copy(alpha = 0.22f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (cliente.tipoPessoa == "Física") Icons.Default.Person else Icons.Default.Business,
                                            contentDescription = null,
                                            tint = Color(0xFF0189FB),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = if (cliente.tipoPessoa == "Física") "PESSOA FÍSICA" else "PESSOA JURÍDICA",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0189FB),
                                            letterSpacing = 0.3.sp
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = fineDividerColor)
                        Spacer(modifier = Modifier.height(12.dp))

                        // Quick Action Buttons Row (Apenas WhatsApp e Ligar)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // WhatsApp
                            Surface(
                                onClick = {
                                    if (phoneDigits.isNotEmpty()) {
                                        try {
                                            val phoneWithCountry = if (phoneDigits.length in 10..11 && !phoneDigits.startsWith("55")) "55$phoneDigits" else phoneDigits
                                            val waIntent = android.content.Intent(
                                                android.content.Intent.ACTION_VIEW,
                                                Uri.parse("https://wa.me/$phoneWithCountry")
                                            )
                                            context.startActivity(waIntent)
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Não foi possível abrir o WhatsApp", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        Toast.makeText(context, "Telefone não informado", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.25f)),
                                modifier = Modifier.weight(1f).height(38.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Chat,
                                        contentDescription = null,
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "WhatsApp",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF10B981),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Ligar
                            Surface(
                                onClick = {
                                    if (phoneDigits.isNotEmpty()) {
                                        try {
                                            val dialIntent = android.content.Intent(
                                                android.content.Intent.ACTION_DIAL,
                                                Uri.parse("tel:$phoneDigits")
                                            )
                                            context.startActivity(dialIntent)
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Não foi possível abrir discador", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        Toast.makeText(context, "Telefone não informado", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF0189FB).copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, Color(0xFF0189FB).copy(alpha = 0.25f)),
                                modifier = Modifier.weight(1f).height(38.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Phone,
                                        contentDescription = null,
                                        tint = Color(0xFF0189FB),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Ligar",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0189FB),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                    }
                }

                // INFORMAÇÕES DE CONTATO CARD
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = fineBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(Color(0xFF0189FB).copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContactPage,
                                    contentDescription = null,
                                    tint = Color(0xFF0189FB),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "Dados Cadastrais & Contato",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        HorizontalDivider(color = fineDividerColor)

                        if (cliente.documento.isNotBlank()) {
                            ProfileDetailRow(
                                label = if (cliente.tipoPessoa == "Física") "CPF" else "CNPJ",
                                value = cliente.documento,
                                icon = Icons.Default.Badge,
                                onCopy = {
                                    clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(cliente.documento))
                                    Toast.makeText(context, "Documento copiado!", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }

                        if (cliente.telefone.isNotBlank()) {
                            ProfileDetailRow(
                                label = "Telefone para Contato",
                                value = cliente.telefone,
                                icon = Icons.Default.Phone,
                                onCopy = {
                                    clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(cliente.telefone))
                                    Toast.makeText(context, "Telefone copiado!", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }

                        if (cliente.email.isNotBlank()) {
                            ProfileDetailRow(
                                label = "E-mail",
                                value = cliente.email,
                                icon = Icons.Default.Email,
                                onCopy = {
                                    clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(cliente.email))
                                    Toast.makeText(context, "E-mail copiado!", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }

                        if (cliente.endereco.isNotBlank()) {
                            ProfileDetailRow(
                                label = "Endereço Operacional",
                                value = cliente.endereco,
                                icon = Icons.Default.LocationOn,
                                onCopy = {
                                    clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(cliente.endereco))
                                    Toast.makeText(context, "Endereço copiado!", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }

                        if (cliente.documento.isBlank() && cliente.telefone.isBlank() && cliente.email.isBlank() && cliente.endereco.isBlank()) {
                            Text(
                                text = "Nenhuma informação adicional cadastrada.",
                                fontSize = 13.sp,
                                color = Color.Gray,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                // MÉTRICAS / RESUMO OPERACIONAL CARD
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = fineBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(Color(0xFF0189FB).copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Analytics,
                                    contentDescription = null,
                                    tint = Color(0xFF0189FB),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "Resumo Operacional",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        HorizontalDivider(color = fineDividerColor)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatWidget(
                                label = "Ambientes",
                                count = ambientes.size,
                                icon = Icons.Default.Domain,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                            StatWidget(
                                label = "Máquinas",
                                count = equipamentos.size,
                                icon = Icons.Default.AcUnit,
                                color = Color(0xFF06B6D4),
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                            StatWidget(
                                label = "O.S. Atendidas",
                                count = ordens.count { it.clienteId == cliente.id },
                                icon = Icons.Default.AssignmentTurnedIn,
                                color = Color(0xFF10B981),
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    }
                }

                // ACESSO DO CLIENTE (PORTAL) CARD NA FICHA DO CLIENTE
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = fineBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(Color(0xFF0189FB).copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VpnKey,
                                        contentDescription = null,
                                        tint = Color(0xFF0189FB),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Acesso do Cliente",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (cliente.acessoAtivo) {
                                    Color(0xFF10B981).copy(alpha = 0.14f)
                                } else {
                                    if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (cliente.acessoAtivo) {
                                        Color(0xFF10B981).copy(alpha = 0.4f)
                                    } else {
                                        if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
                                    }
                                )
                            ) {
                                Text(
                                    text = if (cliente.acessoAtivo) "ATIVO" else "INATIVO",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (cliente.acessoAtivo) {
                                        Color(0xFF059669)
                                    } else {
                                        if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = fineDividerColor)

                        val emailAcessoDisplay = cliente.emailAcesso.ifBlank { cliente.email }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AlternateEmail,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (emailAcessoDisplay.isNotBlank()) emailAcessoDisplay else "Nenhum e-mail de acesso configurado",
                                    fontSize = 13.sp,
                                    color = if (emailAcessoDisplay.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (emailAcessoDisplay.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (!viewModel.premiumAtivo.value) {
                                    viewModel.triggerLimitation("Limite do Plano FREE! A ativação e gerenciamento do Acesso do Cliente é exclusiva para membros do plano PREMIUM.")
                                } else {
                                    isShowingConfigAcessoCliente = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("open_config_acesso_cliente_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF0189FB).copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.ManageAccounts,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = Color(0xFF0189FB)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Configurar Acesso do Cliente",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0189FB)
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val reportFile = ReportUtils.generateClientFullReportPdf(
                            context = context,
                            cliente = cliente,
                            ambientes = ambientes,
                            equipamentos = equipamentos,
                            ordens = ordens
                        )
                        if (reportFile != null) {
                            ReportUtils.sharePdf(context, reportFile)
                        } else {
                            Toast.makeText(context, "Erro ao gerar PDF", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Gerar Relatório Completo PDF", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        isShowingFullProfilePage = false
                        isShowingRelatorioServicos = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Icon(imageVector = Icons.Default.Summarize, contentDescription = null, modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Relatório de Serviços do Cliente", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    // TELA DEDICADA: CONFIGURAÇÕES DO ACESSO PARA CLIENTES
    if (isShowingConfigAcessoCliente) {
        androidx.activity.compose.BackHandler {
            isShowingConfigAcessoCliente = false
        }
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val isDark = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)
        val fineBorder = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0))
        val fineDividerColor = if (isDark) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFFE2E8F0)

        var acessoAtivo by remember(cliente.id) {
            mutableStateOf(cliente.acessoAtivo)
        }
        var emailAcesso by remember(cliente.id) {
            mutableStateOf(cliente.emailAcesso.ifBlank { cliente.email })
        }

        // Herda automaticamente o e-mail cadastrado no cliente caso o campo de acesso esteja vazio
        LaunchedEffect(cliente.id, cliente.emailAcesso, cliente.email) {
            if (emailAcesso.isBlank()) {
                val herdado = cliente.emailAcesso.ifBlank { cliente.email }
                if (herdado.isNotBlank()) {
                    emailAcesso = herdado
                }
            }
        }

        val salvarConfigAcesso = {
            if (acessoAtivo && !viewModel.premiumAtivo.value) {
                viewModel.triggerLimitation("Limite do Plano FREE! A ativação e gerenciamento do Acesso do Cliente é exclusiva para membros do plano PREMIUM.")
            } else {
                val cleanEmail = emailAcesso.trim().ifBlank { cliente.email.trim() }
                if (acessoAtivo && cleanEmail.isBlank()) {
                    Toast.makeText(
                        context,
                        "Informe o e-mail para acesso antes de salvar com o acesso ativado.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else if (cleanEmail.isNotBlank() && (!cleanEmail.contains("@") || !cleanEmail.contains("."))) {
                    Toast.makeText(
                        context,
                        "Informe um endereço de e-mail válido para o acesso.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    emailAcesso = cleanEmail
                    val updatedCliente = cliente.copy(
                        acessoAtivo = acessoAtivo,
                        emailAcesso = cleanEmail,
                        email = if (cliente.email.isBlank() && cleanEmail.isNotBlank()) cleanEmail else cliente.email
                    )
                    viewModel.salvarCliente(updatedCliente)
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    Toast.makeText(
                        context,
                        if (acessoAtivo) "Acesso ativado e salvo no banco com sucesso!" else "Acesso desativado e salvo com sucesso!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Configurações de Acesso",
                    subtitle = "Acesso exclusivo ao Portal do Cliente",
                    applyStatusBarPadding = true,
                    onBackClick = { isShowingConfigAcessoCliente = false },
                    actions = {
                        HeaderSaveSquareButton(
                            onClick = { salvarConfigAcesso() },
                            containerColor = Color.White.copy(alpha = 0.16f),
                            borderColor = Color.White.copy(alpha = 0.28f),
                            sizeDp = 36.dp,
                            cornerRadiusDp = 10.dp
                        )
                    }
                )
            }
        ) { pad ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
                    .background(MaterialTheme.colorScheme.background)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // CARD 1: IDENTIFICAÇÃO DO CLIENTE (STATUS REFLETE O VALOR SALVO NO BANCO: cliente.acessoAtivo)
                val statusSalvoNoBanco = cliente.acessoAtivo
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = fineBorder
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0189FB).copy(alpha = 0.10f))
                                .border(BorderStroke(1.dp, Color(0xFF0189FB).copy(alpha = 0.25f)), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cliente.nome.take(2).uppercase(),
                                color = Color(0xFF0189FB),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cliente.nome,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (cliente.documento.isNotBlank()) "${if (cliente.tipoPessoa == "Física") "CPF" else "CNPJ"}: ${cliente.documento}" else "Cliente ${cliente.tipoPessoa}",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (statusSalvoNoBanco) {
                                Color(0xFF10B981).copy(alpha = 0.14f)
                            } else {
                                if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (statusSalvoNoBanco) {
                                    Color(0xFF10B981).copy(alpha = 0.4f)
                                } else {
                                    if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
                                }
                            )
                        ) {
                            Text(
                                text = if (statusSalvoNoBanco) "ATIVO" else "INATIVO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (statusSalvoNoBanco) {
                                    Color(0xFF059669)
                                } else {
                                    if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // CARD 2: ATIVAR / DESATIVAR ACESSO DO CLIENTE
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = fineBorder
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(Color(0xFF0189FB).copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = Color(0xFF0189FB),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "Controle de Acesso",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        HorizontalDivider(color = fineDividerColor)

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (acessoAtivo) {
                                Color(0xFF10B981).copy(alpha = 0.08f)
                            } else {
                                if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (acessoAtivo) {
                                    Color(0xFF10B981).copy(alpha = 0.35f)
                                } else {
                                    if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (!acessoAtivo && !viewModel.premiumAtivo.value) {
                                        viewModel.triggerLimitation("Limite do Plano FREE! A ativação e gerenciamento do Acesso do Cliente é exclusiva para membros do plano PREMIUM.")
                                    } else {
                                        acessoAtivo = !acessoAtivo
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (acessoAtivo) "Acesso ao Portal Ativado" else "Acesso ao Portal Desativado",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (acessoAtivo) Color(0xFF059669) else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "Permite que o cliente acesse apenas seus próprios ambientes, equipamentos, ordens de serviço e solicite atendimento.",
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Switch(
                                    checked = acessoAtivo,
                                    onCheckedChange = { novoEstado ->
                                        if (novoEstado && !viewModel.premiumAtivo.value) {
                                            viewModel.triggerLimitation("Limite do Plano FREE! A ativação e gerenciamento do Acesso do Cliente é exclusiva para membros do plano PREMIUM.")
                                        } else {
                                            acessoAtivo = novoEstado
                                        }
                                    },
                                    modifier = Modifier.testTag("switch_acesso_cliente"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = Color(0xFF10B981),
                                        checkedBorderColor = Color(0xFF10B981),
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1),
                                        uncheckedBorderColor = if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)
                                    )
                                )
                            }
                        }
                    }
                }

                // CARD 3: E-MAIL PARA ACESSO
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = fineBorder
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(Color(0xFF0189FB).copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = null,
                                    tint = Color(0xFF0189FB),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Credencial de Acesso",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Defina o e-mail que o cliente utilizará para entrar",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = fineDividerColor)

                        OutlinedTextField(
                            value = emailAcesso,
                            onValueChange = { emailAcesso = it },
                            label = { Text("E-mail para Acesso *") },
                            placeholder = { Text("exemplo@cliente.com.br") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.AlternateEmail,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (emailAcesso.isNotEmpty()) {
                                    IconButton(onClick = { emailAcesso = "" }) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Limpar",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_email_acesso_cliente"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0),
                                focusedContainerColor = if (isDark) Color(0xFF0B0F19).copy(alpha = 0.5f) else Color(0xFFF8FAFC),
                                unfocusedContainerColor = if (isDark) Color(0xFF0B0F19).copy(alpha = 0.5f) else Color(0xFFF8FAFC)
                            )
                        )

                        if (cliente.email.isNotBlank() && !emailAcesso.equals(cliente.email, ignoreCase = true)) {
                            Surface(
                                onClick = { emailAcesso = cliente.email },
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF0189FB).copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, Color(0xFF0189FB).copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoFixHigh,
                                        contentDescription = null,
                                        tint = Color(0xFF0189FB),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Usar e-mail do cadastro (${cliente.email})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF0189FB)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                            border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Ao entrar no aplicativo com este e-mail, o sistema identificará automaticamente o perfil de cliente e exibirá apenas os ambientes e equipamentos vinculados a ${cliente.nome}.",
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = { salvarConfigAcesso() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_config_acesso_cliente_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Salvar Configurações de Acesso", fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
        return
    }

    var onTriggerGerarPdf by remember { mutableStateOf<(() -> Unit)?>(null) }

    if (isShowingRelatorioServicos) {
        androidx.activity.compose.BackHandler {
            isShowingRelatorioServicos = false
        }
        var showReportMenu by remember { mutableStateOf(false) }
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Relatórios de Serviços",
                    subtitle = cliente.nome,
                    applyStatusBarPadding = true,
                    onBackClick = { isShowingRelatorioServicos = false },
                    actions = {
                        Box {
                            IconButton(onClick = { showReportMenu = !showReportMenu }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Mais opções",
                                    tint = Color.White
                                )
                            }
                            DropdownMenu(
                                expanded = showReportMenu,
                                onDismissRequest = { showReportMenu = false },
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), RoundedCornerShape(16.dp)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Gerar relatório em PDF") },
                                    leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                                    onClick = {
                                        showReportMenu = false
                                        onTriggerGerarPdf?.invoke()
                                    }
                                )
                            }
                        }
                    }
                )
            }
        ) { pad ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = pad.calculateTopPadding(),
                        bottom = 0.dp,
                        start = pad.calculateStartPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                        end = pad.calculateEndPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)
                    )
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 16.dp)
            ) {
                RelatorioServicosExecutadosContent(
                    cliente = cliente,
                    ambientes = ambientes,
                    equipamentos = equipamentos,
                    ordens = ordens.filter { it.clienteId == clienteId },
                    tecnicos = tecnicos,
                    onNavigateToOrdemForm = onNavigateToOrdemForm,
                    onGerarPdfReady = { onTriggerGerarPdf = it }
                )
            }
        }
    }

    if (isShowingClientOrdens) {
        androidx.activity.compose.BackHandler {
            isShowingClientOrdens = false
        }
        var searchOrdemQuery by remember { mutableStateOf("") }
        var selectedOrdemStatus by remember { mutableStateOf("Todas") }
        val ordensDoCliente = remember(ordens, clienteId, searchOrdemQuery, selectedOrdemStatus, equipamentos, ambientes, tecnicos) {
            ordens.filter { os ->
                if (os.clienteId != clienteId) return@filter false
                val matchesStatus = when (selectedOrdemStatus) {
                    "Todas" -> true
                    "Pendente" -> os.status.equals("Pendente", true) || os.status.equals("Em Andamento", true)
                    else -> os.status.equals(selectedOrdemStatus, true)
                }
                if (!matchesStatus) return@filter false
                if (searchOrdemQuery.isBlank()) return@filter true
                val q = searchOrdemQuery.trim()
                val eq = equipamentos.find { it.id == os.equipamentoId }
                val amb = ambientes.find { it.id == eq?.ambienteId }
                val tec = tecnicos.find { it.id == os.tecnicoId }
                os.numeroOrdem.contains(q, ignoreCase = true) ||
                    os.tipoServico.contains(q, ignoreCase = true) ||
                    os.atividadeEspecifica.contains(q, ignoreCase = true) ||
                    os.descricao.contains(q, ignoreCase = true) ||
                    (eq?.tag?.contains(q, ignoreCase = true) == true) ||
                    (eq?.marca?.contains(q, ignoreCase = true) == true) ||
                    (amb?.nome?.contains(q, ignoreCase = true) == true) ||
                    (tec?.nome?.contains(q, ignoreCase = true) == true)
            }.sortedByDescending { it.dataCriacao }
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                HeaderModel8ElegantBlueGradient(
                    title = "Ordens de Serviço",
                    subtitle = cliente.nome,
                    applyStatusBarPadding = true,
                    backButtonTestTag = "client_ordens_back_button",
                    onBackClick = { isShowingClientOrdens = false }
                )
            }
        ) { pad ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchOrdemQuery,
                    onValueChange = { searchOrdemQuery = it },
                    placeholder = { Text("Buscar por nº OS, máquina, serviço...", fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (searchOrdemQuery.isNotEmpty()) {
                            IconButton(onClick = { searchOrdemQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpar busca")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_ordens_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Todas", "Aberta", "Programada", "Pendente", "Concluída", "Cancelada").forEach { st ->
                        val isSelected = selectedOrdemStatus == st
                        val statusColor = when (st) {
                            "Aberta" -> Color(0xFF0189FB)
                            "Programada" -> Color(0xFF8B5CF6)
                            "Pendente" -> Color(0xFFF59E0B)
                            "Concluída" -> Color(0xFF10B981)
                            "Cancelada" -> Color(0xFFEF4444)
                            else -> MaterialTheme.colorScheme.primary
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedOrdemStatus = st },
                            label = {
                                Text(
                                    text = st,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = statusColor.copy(alpha = 0.14f),
                                selectedLabelColor = statusColor
                            )
                        )
                    }
                }

                if (ordensDoCliente.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AssignmentLate,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                            )
                            Text(
                                text = "Nenhuma Ordem de Serviço encontrada",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "As ordens de serviço vinculadas a ${cliente.nome} aparecerão aqui.",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(ordensDoCliente, key = { it.id }) { os ->
                            val eq = equipamentos.find { it.id == os.equipamentoId }
                            val amb = ambientes.find { it.id == eq?.ambienteId }
                            val tecnicoName = tecnicos.find { it.id == os.tecnicoId }?.nome ?: "Técnico não definido"
                            val statusIndicatorColor = when (os.status) {
                                "Aberta" -> Color(0xFF0189FB)
                                "Programada" -> Color(0xFF8B5CF6)
                                "Em Andamento", "Em andamento", "Pendente" -> Color(0xFFF59E0B)
                                "Concluída", "Concluida" -> Color(0xFF10B981)
                                "Cancelada" -> Color(0xFFEF4444)
                                else -> Color(0xFF64748B)
                            }
                            val cleanTipo = when {
                                os.tipoServico.uppercase() == "PROGRAMADA" -> "Programada"
                                os.tipoServico.contains(" - ") -> os.tipoServico.substringBefore(" - ").trim()
                                os.tipoServico.contains(" • ") -> os.tipoServico.substringBefore(" • ").trim()
                                else -> os.tipoServico.trim().ifBlank { "Manutenção" }
                            }
                            val isCompleted = os.status.lowercase() in listOf("concluída", "concluida")
                            val dateLabel = if (isCompleted) "Fim:" else "Visita:"
                            val dateValue = if (isCompleted) {
                                os.dataAgendada.ifBlank { os.dataChamado }
                            } else {
                                os.dataChamado.ifBlank { os.dataAgendada }
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("client_ordem_card_${os.id}")
                                    .clickable { onNavigateToOrdemDetails(os.id) },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, statusIndicatorColor.copy(alpha = 0.22f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(5.dp)
                                            .fillMaxHeight()
                                            .background(statusIndicatorColor)
                                    )
                                    Column(
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = cleanTipo,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp,
                                                color = if (cleanTipo == "Programada") Color(0xFF8B5CF6) else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            StatusBadge(status = os.status)
                                        }

                                        Text(
                                            text = "OS: #${os.numeroOrdem}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )

                                        if (eq != null) {
                                            val btuFormatted = if (eq.capacidadeBtu > 0) {
                                                " " + String.format(Locale.getDefault(), "%,d BTU/h", eq.capacidadeBtu).replace(",", ".")
                                            } else ""
                                            val ambLabel = amb?.nome ?: "Geral"
                                            Text(
                                                text = "${eq.tag} • ${eq.marca}$btuFormatted • $ambLabel",
                                                fontSize = 11.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else if (amb != null) {
                                            Text(
                                                text = amb.nome,
                                                fontSize = 11.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (dateValue.isNotBlank()) "$dateLabel $dateValue" else "Sem data",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Handyman,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(11.dp),
                                                    tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                                                )
                                                Text(
                                                    text = tecnicoName,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.widthIn(max = 150.dp)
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
    }

    if (isShowingQrCodesScreen) {
        ClienteQrCodesScreen(
            cliente = cliente,
            viewModel = viewModel,
            onBack = { isShowingQrCodesScreen = false }
        )
    }

    if (false) {
        var nomeCompleto by remember { mutableStateOf(cliente.nomeCompleto) }
        var nomeExibicaoByUsr by remember { mutableStateOf(cliente.nome) }
        var tipoPessoa by remember { mutableStateOf(cliente.tipoPessoa) } // "Física" or "Jurídica"
        var documentoRaw by remember { mutableStateOf(cliente.documento) }
        var telefoneRaw by remember { mutableStateOf(cliente.telefone) }
        var email by remember { mutableStateOf(cliente.email) }
        var endereco by remember { mutableStateOf(cliente.endereco) }

        var showNameError by remember { mutableStateOf(false) }

        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current

        val listState = rememberLazyListState()
        LaunchedEffect(listState.isScrollInProgress) {
            if (listState.isScrollInProgress) {
                focusManager.clearFocus()
                keyboardController?.hide()
            }
        }

        val screenHeight = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp
        val maxDialogHeight = screenHeight - 64.dp

        Dialog(
            onDismissRequest = { showEditClienteDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    },
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 24.dp)
                        .heightIn(max = maxDialogHeight)
                        .fillMaxWidth()
                        .widthIn(max = 500.dp)
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        },
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Header with vibrant premium gradient background
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary
                                        )
                                    ),
                                    shape = RoundedCornerShape(topStart = 23.dp, topEnd = 23.dp)
                                )
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color.White.copy(alpha = 0.2f), shape = CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Editar Cliente",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Atualize os dados cadastrais",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                                IconButton(
                                    onClick = { showEditClienteDialog = false },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(Color.White.copy(alpha = 0.15f), shape = CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Fechar2",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        // Form fields list
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null
                                ) {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Fields group: Identificação
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Badge,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "DADOS DE IDENTIFICAÇÃO",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }

                            // Nome para Exibição (Obrigatório)
                            item {
                                OutlinedTextField(
                                    value = nomeExibicaoByUsr,
                                    onValueChange = { 
                                        if (it.length <= 30) {
                                            nomeExibicaoByUsr = it
                                            if (it.isNotEmpty()) showNameError = false
                                        }
                                    },
                                    label = { Text("Nome para Exibição *") },
                                    isError = showNameError,
                                    supportingText = {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            if (showNameError) {
                                                Text("O nome para exibição é obrigatório!", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                            } else {
                                                Text("Máximo 30 caracteres", style = MaterialTheme.typography.bodySmall)
                                            }
                                            Text("${nomeExibicaoByUsr.length}/30", style = MaterialTheme.typography.bodySmall)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            // Nome Completo / Razão Social (Opcional)
                            item {
                                OutlinedTextField(
                                    value = nomeCompleto,
                                    onValueChange = { nomeCompleto = it },
                                    label = { Text("Nome Completo / Razão Social") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            // Tipo de Pessoa: Física ou Jurídica
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tipo de Cliente *",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable { 
                                            tipoPessoa = "Física"
                                            documentoRaw = ""
                                        }
                                    ) {
                                        RadioButton(
                                            selected = tipoPessoa == "Física",
                                            onClick = { 
                                                tipoPessoa = "Física"
                                                documentoRaw = ""
                                            }
                                        )
                                        Text("Física", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable { 
                                            tipoPessoa = "Jurídica"
                                            documentoRaw = ""
                                        }
                                    ) {
                                        RadioButton(
                                            selected = tipoPessoa == "Jurídica",
                                            onClick = { 
                                                tipoPessoa = "Jurídica"
                                                documentoRaw = ""
                                            }
                                        )
                                        Text("Jurídica", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            // CPF or CNPJ formatado
                            item {
                                val labelText = if (tipoPessoa == "Física") "CPF" else "CNPJ"
                                val placeholderText = if (tipoPessoa == "Física") "Ex: 000.000.000-00" else "Ex: 00.000.000/0000-00"

                                OutlinedTextField(
                                    value = documentoRaw,
                                    onValueChange = { input ->
                                        val digitsOnly = input.filter { it.isDigit() }
                                        documentoRaw = if (tipoPessoa == "Física") {
                                            formatCpf(digitsOnly)
                                        } else {
                                            formatCnpj(digitsOnly)
                                        }
                                    },
                                    label = { Text(labelText) },
                                    placeholder = { Text(placeholderText) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            // Contato & Localização Header
                            item {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.HomeWork,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "CONTATO & LOCALIZAÇÃO",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }

                            // Telefone formatado
                            item {
                                OutlinedTextField(
                                    value = telefoneRaw,
                                    onValueChange = { input ->
                                        val digitsOnly = input.filter { it.isDigit() }
                                        telefoneRaw = formatPhone(digitsOnly)
                                    },
                                    label = { Text("Número para Contato") },
                                    placeholder = { Text("Ex: (99) 99999-9999") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            // E-mail
                            item {
                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it },
                                    label = { Text("E-mail para Contato") },
                                    placeholder = { Text("Ex: duto@refrigeracao.com") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            // Cidade e Endereço
                            item {
                                OutlinedTextField(
                                    value = endereco,
                                    onValueChange = { endereco = it },
                                    label = { Text("Cidade e Endereço") },
                                    placeholder = { Text("Ex: Porto Alegre, Rua das Flores, 450") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        // Footer Action Buttons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { showEditClienteDialog = false },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Cancelar", fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    if (nomeExibicaoByUsr.isBlank()) {
                                        showNameError = true
                                    } else {
                                        viewModel.atualizarCliente(
                                            cliente.copy(
                                                nome = nomeExibicaoByUsr.trim(),
                                                documento = documentoRaw.trim(),
                                                telefone = telefoneRaw.trim(),
                                                email = email.trim(),
                                                endereco = endereco.trim(),
                                                nomeCompleto = nomeCompleto.trim(),
                                                tipoPessoa = tipoPessoa
                                            )
                                        ) {
                                            showEditClienteDialog = false
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1.2f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Salvar", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirmDialog) {
        var confirmationText by remember { mutableStateOf("") }
        val isConfirmEnabled = confirmationText.trim() == "EXCLUIR"

        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Excluir Cliente?", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Esta ação é irreversível e excluirá permanentemente todos os ambientes, equipamentos e ordens associadas a este cliente (${cliente.nome}).",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Para confirmar, digite as letras maiúsculas EXCLUIR abaixo:",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedTextField(
                        value = confirmationText,
                        onValueChange = { confirmationText = it },
                        placeholder = { Text("EXCLUIR") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isConfirmEnabled) {
                            viewModel.excluirCliente(cliente)
                            showDeleteConfirmDialog = false
                            onBack()
                        }
                    },
                    enabled = isConfirmEnabled,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Excluir Permanentemente")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
}

@Composable
fun CounterField(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(end = 8.dp)
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
            ) {
                IconButton(
                    onClick = { if (value > 0) onValueChange(value - 1) },
                    modifier = Modifier.size(36.dp),
                    enabled = value > 0
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Diminuir",
                        modifier = Modifier.size(18.dp),
                        tint = if (value > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
                Text(
                    text = value.toString(),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.widthIn(min = 32.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = { onValueChange(value + 1) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Aumentar",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightedSectionHeader(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = color
        )
    }
}

private fun formatCpf(digits: String): String {
    val clean = digits.take(11)
    val sb = StringBuilder()
    for (i in clean.indices) {
        sb.append(clean[i])
        if (i == 2 || i == 5) {
            sb.append(".")
        } else if (i == 8) {
            sb.append("-")
        }
    }
    return sb.toString()
}

private fun formatCnpj(digits: String): String {
    val clean = digits.take(14)
    val sb = StringBuilder()
    for (i in clean.indices) {
        sb.append(clean[i])
        if (i == 1 || i == 4) {
            sb.append(".")
        } else if (i == 7) {
            sb.append("/")
        } else if (i == 11) {
            sb.append("-")
        }
    }
    return sb.toString()
}

private fun formatPhone(digits: String): String {
    val clean = digits.take(11)
    val sb = StringBuilder()
    if (clean.isNotEmpty()) {
        sb.append("(")
        for (i in clean.indices) {
            if (i == 2) {
                sb.append(") ")
            } else if (i == 7 && clean.length > 10) {
                sb.append("-")
            } else if (i == 6 && clean.length <= 10) {
                sb.append("-")
            }
            sb.append(clean[i])
        }
    }
    return sb.toString()
}

@Composable
private fun ProfileDetailRow(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onCopy: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), shape = RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
            Text(
                text = value,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (onCopy != null) {
            IconButton(
                onClick = onCopy,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copiar",
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun StatWidget(
    label: String,
    count: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.04f)
        ),
        border = BorderStroke(1.dp, color.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(color.copy(alpha = 0.1f), shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = color
            )
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SelectableBadgeRow(
    title: String,
    options: List<String>,
    selectedValue: String,
    onSelected: (String) -> Unit,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 0.5.sp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { option ->
                val isSelected = selectedValue == option
                val displayColor = if (isSelected) {
                    when (option) {
                        "Ativo" -> Color(0xFF047857)
                        "Inativo" -> Color(0xFF991B1B)
                        "Manutenção" -> Color(0xFFF59E0B)
                        else -> activeColor
                    }
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                }

                val contentColor = if (isSelected) {
                    if (option in listOf("Ativo", "Inativo", "Manutenção")) Color.White else textColor
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                }

                val border = if (isSelected) {
                    BorderStroke(1.5.dp, displayColor)
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }

                val icon = when (option) {
                    "Ativo" -> Icons.Default.CheckCircle
                    "Inativo" -> Icons.Default.Cancel
                    "Manutenção" -> Icons.Default.Build
                    "Frio" -> Icons.Default.AcUnit
                    "Quente" -> Icons.Default.WbSunny
                    "Quente/Frio" -> Icons.Default.Thermostat
                    "Inverter" -> Icons.Default.Bolt
                    "Convencional" -> Icons.Default.Settings
                    "R-410A", "R-32", "R-22", "R-407C" -> Icons.Default.Opacity
                    else -> null
                }

                Surface(
                    onClick = { onSelected(option) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) displayColor.copy(alpha = 0.15f) else displayColor,
                    contentColor = if (isSelected) displayColor else contentColor,
                    border = border,
                    modifier = Modifier.height(38.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (isSelected) displayColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                        Text(
                            text = option,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelatorioServicosExecutadosContent(
    cliente: Cliente,
    ambientes: List<Ambiente>,
    equipamentos: List<Equipamento>,
    ordens: List<OrdemServico>,
    tecnicos: List<Tecnico>,
    onNavigateToOrdemForm: (String) -> Unit,
    onGerarPdfReady: (((() -> Unit)) -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isDark = false

    // Filtros de Data
    var filtroRapidoData by remember { mutableStateOf("Todas") }
    var dataInicio by remember { mutableStateOf("") }
    var dataFim by remember { mutableStateOf("") }

    // Opção de Anexar Ordens Individuais
    var anexarOrdensIndividuais by remember { mutableStateOf(false) }

    // Filtro de Status
    var filtroStatus by remember { mutableStateOf("Todos") }

    // Estado de geração do PDF
    var isGerandoPdf by remember { mutableStateOf(false) }

    val calendar = remember { java.util.Calendar.getInstance() }
    val sdf = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }

    fun abrirDatePicker(dataAtual: String, onSelecionado: (String) -> Unit) {
        var a = calendar.get(java.util.Calendar.YEAR)
        var m = calendar.get(java.util.Calendar.MONTH)
        var d = calendar.get(java.util.Calendar.DAY_OF_MONTH)
        if (dataAtual.isNotBlank()) {
            val partes = dataAtual.split("/")
            if (partes.size == 3) {
                d = partes[0].toIntOrNull() ?: d
                m = (partes[1].toIntOrNull() ?: (m + 1)) - 1
                a = partes[2].toIntOrNull() ?: a
            }
        }
        android.app.DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val fmt = String.format(Locale.getDefault(), "%02d/%02d/%04d", dayOfMonth, month + 1, year)
                onSelecionado(fmt)
            },
            a, m, d
        ).show()
    }

    fun aplicarFiltroRapido(opcao: String) {
        filtroRapidoData = opcao
        val hoje = java.util.Calendar.getInstance()
        val dataHojeStr = sdf.format(hoje.time)

        when (opcao) {
            "Todas" -> {
                dataInicio = ""
                dataFim = ""
            }
            "30 Dias" -> {
                val pass = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, -30) }
                dataInicio = sdf.format(pass.time)
                dataFim = dataHojeStr
            }
            "90 Dias" -> {
                val pass = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, -90) }
                dataInicio = sdf.format(pass.time)
                dataFim = dataHojeStr
            }
            "Este Ano" -> {
                val ano = hoje.get(java.util.Calendar.YEAR)
                dataInicio = "01/01/$ano"
                dataFim = "31/12/$ano"
            }
        }
    }

    // Filtragem das ordens
    val ordensFiltradas = remember(ordens, dataInicio, dataFim, filtroStatus) {
        val startM: Long? = try {
            if (dataInicio.isNotBlank()) sdf.parse(dataInicio.trim())?.time else null
        } catch (e: Exception) { null }
        val endM: Long? = try {
            if (dataFim.isNotBlank()) {
                val d = sdf.parse(dataFim.trim())
                if (d != null) d.time + 86399999L else null
            } else null
        } catch (e: Exception) { null }

        ordens.filter { os ->
            var pass = true
            val osDateMillis: Long = try {
                if (os.dataChamado.isNotBlank()) sdf.parse(os.dataChamado.trim())?.time ?: os.dataCriacao else os.dataCriacao
            } catch (e: Exception) {
                os.dataCriacao
            }
            if (startM != null && osDateMillis < startM) pass = false
            if (endM != null && osDateMillis > endM) pass = false

            if (filtroStatus != "Todos") {
                val st = os.status.lowercase()
                when (filtroStatus) {
                    "Concluídas" -> if (!st.contains("conclu")) pass = false
                    "Pendentes" -> if (!st.contains("andamento") && !st.contains("abert") && !st.contains("pend")) pass = false
                    "Canceladas" -> if (!st.contains("cancel")) pass = false
                }
            }
            pass
        }.sortedByDescending { os ->
            try {
                if (os.dataChamado.isNotBlank()) sdf.parse(os.dataChamado.trim())?.time ?: os.dataCriacao else os.dataCriacao
            } catch (e: Exception) {
                os.dataCriacao
            }
        }
    }

    val totalCount = ordensFiltradas.size
    val concluidasCount = ordensFiltradas.count { it.status.equals("concluída", true) || it.status.equals("concluida", true) }
    val pendentesCount = ordensFiltradas.count { it.status.equals("aberta", true) || it.status.equals("em andamento", true) || it.status.equals("pendente", true) }
    val canceladasCount = ordensFiltradas.count { it.status.equals("cancelada", true) }

    val pctConc = if (totalCount > 0) (concluidasCount * 100.0 / totalCount) else 0.0
    val pctPend = if (totalCount > 0) (pendentesCount * 100.0 / totalCount) else 0.0
    val pctCanc = if (totalCount > 0) (canceladasCount * 100.0 / totalCount) else 0.0

    val totalMaoObra = ordensFiltradas.sumOf { it.valorServico }
    val totalPecas = ordensFiltradas.sumOf { os ->
        deserializeSelectedPecas(os.pecasTrocadas).sumOf { it.preco * it.quantidade }
    }
    val totalGeral = totalMaoObra + totalPecas

    val textoIntervaloDatas = remember(dataInicio, dataFim) {
        when {
            dataInicio.isNotBlank() && dataFim.isNotBlank() -> {
                if (dataInicio == dataFim) "Período exibido: $dataInicio"
                else "Período exibido: $dataInicio até $dataFim"
            }
            dataInicio.isNotBlank() -> "Período exibido: A partir de $dataInicio"
            dataFim.isNotBlank() -> "Período exibido: Até $dataFim"
            else -> "Período exibido: Todas as datas"
        }
    }

    fun dispararGeracaoPdf() {
        if (isGerandoPdf) return
        isGerandoPdf = true
        coroutineScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val file = ReportUtils.generateRelatorioServicosExecutadosPdf(
                    context = context,
                    cliente = cliente,
                    ordens = ordensFiltradas,
                    equipamentos = equipamentos,
                    ambientes = ambientes,
                    tecnicos = tecnicos,
                    dataInicioStr = dataInicio.ifBlank { null },
                    dataFimStr = dataFim.ifBlank { null },
                    anexarOrdensIndividuais = anexarOrdensIndividuais
                )
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    isGerandoPdf = false
                    if (file != null) {
                        ReportUtils.sharePdf(context, file)
                        Toast.makeText(context, "Relatório executivo gerado com sucesso!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Erro ao gerar PDF do relatório.", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    isGerandoPdf = false
                    Toast.makeText(context, "Falha: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        onGerarPdfReady?.invoke { dispararGeracaoPdf() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 32.dp)
    ) {
        // 1. CABEÇALHO DO TÍTULO MODERNO E ELEGANTE
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Linha 1: Título moderno
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    Text(
                        text = "Relatórios de Serviços",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        letterSpacing = (-0.5).sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                // Linha 2: Ícone em box moderna com descrição refinada
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = Color(0xFF0189FB).copy(alpha = if (isDark) 0.2f else 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Analytics,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF35A2FF) else Color(0xFF0189FB),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Text(
                        text = "Resumo gerencial com métricas, histórico e indicadores das ordens realizadas",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 17.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. FILTRO DE INTERVALO DE DATAS (Sem opção 'Personalizado', pois ao alterar datas é automático)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.6f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.DateRange, contentDescription = null, tint = if (isDark) Color(0xFF35A2FF) else Color(0xFF0189FB), modifier = Modifier.size(20.dp))
                            Text("Intervalo de Datas", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                        if (dataInicio.isNotBlank() || dataFim.isNotBlank()) {
                            TextButton(
                                onClick = { aplicarFiltroRapido("Todas") },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("Limpar", fontSize = 11.5.sp, color = if (isDark) Color(0xFF35A2FF) else Color(0xFF0189FB))
                            }
                        }
                    }

                    // Atalhos rápidos: "Todas", "30 Dias", "90 Dias", "Este Ano" (sem "Personalizado")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Todas", "30 Dias", "90 Dias", "Este Ano").forEach { op ->
                            val sel = filtroRapidoData == op
                            FilterChip(
                                selected = sel,
                                onClick = { aplicarFiltroRapido(op) },
                                label = { Text(op, fontSize = 11.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (isDark) Color(0xFF0189FB).copy(alpha = 0.25f) else Color(0xFFEBF5FF),
                                    selectedLabelColor = if (isDark) Color(0xFF35A2FF) else Color(0xFF0189FB),
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = sel,
                                    borderColor = if (sel) (if (isDark) Color(0xFF35A2FF) else Color(0xFF0189FB)) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.4f else 0.7f),
                                    selectedBorderColor = if (isDark) Color(0xFF35A2FF) else Color(0xFF0189FB)
                                )
                            )
                        }
                    }

                    // Seletores de data inicial e final (ao escolher, personaliza automaticamente)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Data Início
                        OutlinedCard(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    abrirDatePicker(dataInicio) {
                                        dataInicio = it
                                        filtroRapidoData = "" // Personalizado automaticamente
                                    }
                                },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (dataInicio.isNotBlank()) (if (isDark) Color(0xFF35A2FF) else Color(0xFF0189FB)) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.4f else 1f))
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text("Data Inicial", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = dataInicio.ifBlank { "Selecionar" },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (dataInicio.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp), tint = if (isDark) Color(0xFF35A2FF) else Color(0xFF0189FB))
                                }
                            }
                        }

                        // Data Fim
                        OutlinedCard(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    abrirDatePicker(dataFim) {
                                        dataFim = it
                                        filtroRapidoData = "" // Personalizado automaticamente
                                    }
                                },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (dataFim.isNotBlank()) (if (isDark) Color(0xFF35A2FF) else Color(0xFF0189FB)) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.4f else 1f))
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text("Data Final", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = dataFim.ifBlank { "Selecionar" },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (dataFim.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp), tint = if (isDark) Color(0xFF35A2FF) else Color(0xFF0189FB))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. TEXTO INDICATIVO DO INTERVALO DE DATAS (Acima do Status)
        item {
            Surface(
                color = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) else Color(0xFFF1F5F9),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f) else Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Event,
                        contentDescription = null,
                        tint = if (isDark) Color(0xFF35A2FF) else Color(0xFF0189FB),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = textoIntervaloDatas,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDark) MaterialTheme.colorScheme.onSurface else Color(0xFF334155)
                    )
                }
            }
        }

        // 4. FILTRO DE STATUS (Dentro de uma seção elegante, abaixo do texto de datas)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Filtrar por Status",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("Todos", "Concluídas", "Pendentes", "Canceladas").forEach { st ->
                            val sel = filtroStatus == st
                            val (chipBg, chipFg) = when (st) {
                                "Concluídas" -> if (isDark) Color(0xFF047857).copy(alpha = 0.25f) to Color(0xFF81C995) else Color(0xFFECFDF5) to Color(0xFF047857)
                                "Pendentes" -> if (isDark) Color(0xFF92400E).copy(alpha = 0.25f) to Color(0xFFFBBF24) else Color(0xFFFEF7E0) to Color(0xFF92400E)
                                "Canceladas" -> if (isDark) Color(0xFF991B1B).copy(alpha = 0.25f) to Color(0xFFEF4444) else Color(0xFFFEE2E2) to Color(0xFF991B1B)
                                else -> if (isDark) Color(0xFF0189FB).copy(alpha = 0.25f) to Color(0xFF35A2FF) else Color(0xFFEBF5FF) to Color(0xFF0189FB)
                            }
                            FilterChip(
                                selected = sel,
                                onClick = { filtroStatus = st },
                                label = { Text(st, fontSize = 11.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = chipBg,
                                    selectedLabelColor = chipFg,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = sel,
                                    borderColor = if (sel) chipFg else MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.4f else 0.7f),
                                    selectedBorderColor = chipFg
                                )
                            )
                        }
                    }
                }
            }
        }

        // 5. RESUMO EXECUTIVO (GRADE 2x2 MODERNA E ELEGANTE, SEM CORTAR NENHUM TEXTO)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.6f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Resumo dos Indicadores e Quantidades",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Linha 1 do Resumo: TOTAL e CONCLUÍDAS (com amplo espaço para nunca cortar)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Total OS Card
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF0189FB).copy(alpha = 0.15f) else Color(0xFFEBF5FF)),
                            border = BorderStroke(1.dp, Color(0xFF0189FB).copy(alpha = if (isDark) 0.35f else 0.25f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("TOTAL OS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFF35A2FF) else Color(0xFF003D70))
                                    Surface(
                                        color = if (isDark) Color(0xFF0189FB).copy(alpha = 0.3f) else Color(0xFF0189FB).copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text("100%", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFF35A2FF) else Color(0xFF003D70), modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                    }
                                }
                                Text("$totalCount", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFFEBF5FF) else Color(0xFF003D70))
                            }
                        }

                        // Concluídas Card
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF047857).copy(alpha = 0.18f) else Color(0xFFECFDF5)),
                            border = BorderStroke(1.dp, Color(0xFF047857).copy(alpha = if (isDark) 0.35f else 0.25f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("CONCLUÍDAS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFF81C995) else Color(0xFF047857))
                                    Surface(
                                        color = if (isDark) Color(0xFF047857).copy(alpha = 0.3f) else Color(0xFF047857).copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text("${String.format(Locale.getDefault(), "%.0f", pctConc)}%", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFF81C995) else Color(0xFF047857), modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                    }
                                }
                                Text("$concluidasCount", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFFECFDF5) else Color(0xFF047857))
                            }
                        }
                    }

                    // Linha 2 do Resumo: PENDENTES e CANCELADAS (com amplo espaço)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Pendentes Card
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF92400E).copy(alpha = 0.18f) else Color(0xFFFEF7E0)),
                            border = BorderStroke(1.dp, Color(0xFF92400E).copy(alpha = if (isDark) 0.35f else 0.25f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("PENDENTES", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFFFBBF24) else Color(0xFF92400E))
                                    Surface(
                                        color = if (isDark) Color(0xFF92400E).copy(alpha = 0.3f) else Color(0xFF92400E).copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text("${String.format(Locale.getDefault(), "%.0f", pctPend)}%", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFFFBBF24) else Color(0xFF92400E), modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                    }
                                }
                                Text("$pendentesCount", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFFFEF3C7) else Color(0xFF92400E))
                            }
                        }

                        // Canceladas Card
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF991B1B).copy(alpha = 0.18f) else Color(0xFFFEE2E2)),
                            border = BorderStroke(1.dp, Color(0xFF991B1B).copy(alpha = if (isDark) 0.35f else 0.25f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("CANCELADAS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFFEF4444) else Color(0xFF991B1B))
                                    Surface(
                                        color = if (isDark) Color(0xFF991B1B).copy(alpha = 0.3f) else Color(0xFF991B1B).copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text("${String.format(Locale.getDefault(), "%.0f", pctCanc)}%", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFFEF4444) else Color(0xFF991B1B), modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                    }
                                }
                                Text("$canceladasCount", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFFFFEBEE) else Color(0xFF991B1B))
                            }
                        }
                    }

                    // Resumo Financeiro em destaque
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("VALOR TOTAL DOS SERVIÇOS", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text("R$ ${String.format(Locale.getDefault(), "%.2f", totalGeral)}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFF35A2FF) else Color(0xFF0189FB))
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Mão de Obra:", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("R$ ${String.format(Locale.getDefault(), "%.2f", totalMaoObra)}", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Peças e Materiais:", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("R$ ${String.format(Locale.getDefault(), "%.2f", totalPecas)}", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // 5. SEÇÃO DE EXPORTAÇÃO: ANEXAR ORDENS INDIVIDUAIS E GERAR PDF UNIFICADOS EM UMA SEÇÃO ELEGANTE
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Exportação do Relatório",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Opção de Anexar Ordens (sem ícone)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { anexarOrdensIndividuais = !anexarOrdensIndividuais }
                            .background(
                                color = if (anexarOrdensIndividuais) (if (isDark) Color(0xFF0189FB).copy(alpha = 0.18f) else Color(0xFFEBF5FF)) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Anexar ordens individuais",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (anexarOrdensIndividuais) {
                                    Surface(
                                        color = Color(0xFF0189FB).copy(alpha = if (isDark) 0.3f else 0.15f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = "Tipo B",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isDark) Color(0xFF35A2FF) else Color(0xFF0189FB),
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Inclui a ficha técnica completa de cada ordem no arquivo PDF",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 15.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Switch(
                            checked = anexarOrdensIndividuais,
                            onCheckedChange = { anexarOrdensIndividuais = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF0189FB),
                                uncheckedThumbColor = if (isDark) Color(0xFF94A3B8) else Color.White,
                                uncheckedTrackColor = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
                            )
                        )
                    }

                    // Botão Principal de Gerar PDF dentro da seção
                    Button(
                        onClick = { dispararGeracaoPdf() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0189FB)),
                        enabled = !isGerandoPdf
                    ) {
                        if (isGerandoPdf) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.5.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Gerando Relatório...", fontWeight = FontWeight.Bold, color = Color.White)
                        } else {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("GERAR RELATÓRIO PDF", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = Color.White)
                        }
                    }
                }
            }
        }

        // 7. CABEÇALHO DA LISTAGEM DE ORDENS
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ordens no Relatório ($totalCount)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // 8. LISTA DE ORDENS (TIPO AO LADO DO NÚMERO DA ORDEM)
        if (ordensFiltradas.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Nenhuma ordem encontrada",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tente alterar o intervalo de datas ou os filtros selecionados.",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(ordensFiltradas, key = { it.id }) { os ->
                val eq = equipamentos.find { it.id == os.equipamentoId }
                val amb = ambientes.find { it.id == eq?.ambienteId }

                val statusBadgeColors = when (os.status.lowercase()) {
                    "concluída", "concluida" -> if (isDark) Color(0xFF047857).copy(alpha = 0.25f) to Color(0xFF81C995) else Color(0xFFECFDF5) to Color(0xFF047857)
                    "em andamento", "aberta", "pendente" -> if (isDark) Color(0xFF92400E).copy(alpha = 0.25f) to Color(0xFFFBBF24) else Color(0xFFFEF7E0) to Color(0xFF92400E)
                    "cancelada" -> if (isDark) Color(0xFF991B1B).copy(alpha = 0.25f) to Color(0xFFEF4444) else Color(0xFFFEE2E2) to Color(0xFF991B1B)
                    else -> if (isDark) MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFFF8FAFC) to Color(0xFF0F172A)
                }

                val pecasOs = deserializeSelectedPecas(os.pecasTrocadas)
                val totalOsPecas = pecasOs.sumOf { it.preco * it.quantidade }
                val totalOs = os.valorServico + totalOsPecas

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.6f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Linha Superior: NÚMERO DA ORDEM + TIPO AO LADO + DATA + STATUS
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                // 1. Número da ordem
                                Surface(
                                    color = Color(0xFF0189FB).copy(alpha = if (isDark) 0.2f else 0.12f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "#${os.numeroOrdem}",
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color(0xFF35A2FF) else Color(0xFF003D70)
                                    )
                                }

                                // 2. TIPO AO LADO DO NÚMERO DA ORDEM (solicitado pelo usuário)
                                Surface(
                                    color = if (isDark) Color(0xFF0189FB).copy(alpha = 0.15f) else Color(0xFFEBF5FF),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, Color(0xFF0189FB).copy(alpha = if (isDark) 0.35f else 0.3f))
                                ) {
                                    Text(
                                        text = os.tipoServico.ifBlank { "Preventiva" },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color(0xFF35A2FF) else Color(0xFF0189FB)
                                    )
                                }

                                // 3. Data da ordem
                                Text(
                                    text = os.dataChamado.ifBlank { sdf.format(Date(os.dataCriacao)) },
                                    fontSize = 11.sp,
                                    color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f) else Color.Gray
                                )
                            }

                            // 4. Badge de Status
                            Surface(
                                color = statusBadgeColors.first,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = os.status.uppercase(),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = statusBadgeColors.second
                                )
                            }
                        }

                        // Atividade Específica / Descrição (em cor de texto elegante e legível)
                        val ativStr = if (os.atividadeEspecifica.isNotBlank()) os.atividadeEspecifica else os.descricao
                        Text(
                            text = ativStr.ifBlank { "Atividade padrão" },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Equipamento e Ambiente + Valor Total da OS
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val local = when {
                                eq != null && amb != null -> "${eq.tag} • ${amb.nome}"
                                eq != null -> eq.tag
                                amb != null -> amb.nome
                                else -> "Sem local vinculado"
                            }
                            Text(
                                text = local,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Text(
                                text = "R$ ${String.format(Locale.getDefault(), "%.2f", totalOs)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFF35A2FF) else Color(0xFF0189FB)
                            )
                        }
                    }
                }
            }
        }
    }
}


