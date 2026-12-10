package com.priorizedev.brizza.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priorizedev.brizza.data.model.ServicoRealizado
import com.priorizedev.brizza.data.model.generateRandomId
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import java.util.Locale

@Stable
class ServicosCatalogoState(
    initialFormOpen: Boolean = false
) {
    var searchQuery by mutableStateOf("")
    var isFormOpen by mutableStateOf(initialFormOpen)
    var editingServico by mutableStateOf<ServicoRealizado?>(null)
    var descricaoInput by mutableStateOf("")
    var valorInput by mutableStateOf("")
    var showValidationError by mutableStateOf(false)
    var servicoPendingDelete by mutableStateOf<ServicoRealizado?>(null)
    var selectedServicoForDetails by mutableStateOf<ServicoRealizado?>(null)

    fun openCreateForm() {
        editingServico = null
        descricaoInput = ""
        valorInput = ""
        showValidationError = false
        isFormOpen = true
    }

    fun openEditForm(servico: ServicoRealizado) {
        editingServico = servico
        descricaoInput = servico.descricao
        valorInput = String.format(Locale.US, "%.2f", servico.valor).replace('.', ',')
        showValidationError = false
        isFormOpen = true
    }

    fun closeForm() {
        isFormOpen = false
        editingServico = null
        showValidationError = false
    }

    fun buildAndSaveServico(viewModel: ClimaGestViewModel): ServicoRealizado? {
        val parsedValor = valorInput.trim().replace("R$", "", ignoreCase = true)
            .replace(" ", "")
            .replace(',', '.')
            .toDoubleOrNull()

        if (descricaoInput.isBlank() || parsedValor == null || parsedValor < 0.0) {
            showValidationError = true
            return null
        }

        val currentEditing = editingServico
        val target = currentEditing?.copy(
            descricao = descricaoInput.trim(),
            valor = parsedValor,
            tempoEstimado = ""
        ) ?: ServicoRealizado(
            id = generateRandomId(),
            descricao = descricaoInput.trim(),
            valor = parsedValor,
            tempoEstimado = ""
        )

        viewModel.salvarServicoRealizado(target)
        return target
    }
}

@Composable
fun rememberServicosCatalogoState(initialFormOpen: Boolean = false): ServicosCatalogoState {
    return remember(initialFormOpen) { ServicosCatalogoState(initialFormOpen = initialFormOpen) }
}

@Composable
fun ServicosDeleteDialog(
    state: ServicosCatalogoState,
    viewModel: ClimaGestViewModel
) {
    val context = LocalContext.current
    val itemToDelete = state.servicoPendingDelete ?: return
    AlertDialog(
        onDismissRequest = { state.servicoPendingDelete = null },
        title = {
            Text(
                text = "Excluir Serviço",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text("Deseja remover \"${itemToDelete.descricao}\" da sua lista de serviços salvos?")
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.excluirServicoRealizado(itemToDelete)
                    Toast.makeText(context, "Serviço excluído!", Toast.LENGTH_SHORT).show()
                    state.servicoPendingDelete = null
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Excluir", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = { state.servicoPendingDelete = null }) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun ServicoDetalhesDialog(
    state: ServicosCatalogoState,
    viewModel: ClimaGestViewModel
) {
    val context = LocalContext.current
    val servico = state.selectedServicoForDetails ?: return
    var showMenu by remember { mutableStateOf(false) }
    val ptBr = remember { Locale("pt", "BR") }

    Dialog(onDismissRequest = { state.selectedServicoForDetails = null }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Detalhes do Serviço",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )

                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Opções",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                    RoundedCornerShape(16.dp)
                                ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Editar Serviço") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    state.selectedServicoForDetails = null
                                    state.openEditForm(servico)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Excluir Serviço", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    state.selectedServicoForDetails = null
                                    viewModel.excluirServicoRealizado(servico)
                                    Toast.makeText(context, "${servico.descricao} excluído com sucesso", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column {
                        Text(
                            text = "SERVIÇO REALIZADO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = servico.descricao,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column {
                        Text(
                            text = "VALOR PADRÃO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "R$ " + String.format(ptBr, "%.2f", servico.valor),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { state.selectedServicoForDetails = null },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Fechar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicoCadastroScreen(
    state: ServicosCatalogoState,
    viewModel: ClimaGestViewModel,
    onSelectForBudget: ((ServicoRealizado) -> Unit)? = null
) {
    val context = LocalContext.current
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

    BackHandler { state.closeForm() }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = if (state.editingServico == null) "Cadastrar Novo Serviço" else "Editar Serviço",
                subtitle = if (state.editingServico == null) "Preencha os campos obrigatórios (*)" else "Atualize os dados e clique em Salvar",
                applyStatusBarPadding = true,
                onBackClick = { state.closeForm() }
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = if (isDark) Color(0xFF0F172A) else MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                border = BorderStroke(
                    width = 0.5.dp,
                    color = if (isDark) Color(0xFF1E293B) else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onSelectForBudget != null) {
                        Button(
                            onClick = {
                                val saved = state.buildAndSaveServico(viewModel)
                                if (saved != null) {
                                    Toast.makeText(context, "Serviço salvo e adicionado ao orçamento!", Toast.LENGTH_SHORT).show()
                                    onSelectForBudget.invoke(saved)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("salvar_e_usar_servico_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Salvar e Usar no Orçamento", fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { state.closeForm() },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isDark) Color(0xFF1E293B) else Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            border = BorderStroke(inputBorderWidth, if (isDark) Color(0xFF334155) else inputBorderColor),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cancelar_servico_button")
                        ) {
                            Text("Cancelar", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                val saved = state.buildAndSaveServico(viewModel)
                                if (saved != null) {
                                    Toast.makeText(
                                        context,
                                        if (state.editingServico == null) "Serviço salvo com sucesso!" else "Serviço atualizado com sucesso!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    state.closeForm()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = if (onSelectForBudget != null) {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            } else {
                                ButtonDefaults.buttonColors()
                            },
                            modifier = Modifier
                                .weight(1.5f)
                                .height(48.dp)
                                .testTag("salvar_servico_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.editingServico == null) "Salvar Serviço" else "Atualizar Serviço",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { focusManager.clearFocus() })
                }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card 1: Identificação do Serviço
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    inputBorderWidth,
                    if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "IDENTIFICAÇÃO DO SERVIÇO",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    val isDescError = state.showValidationError && state.descricaoInput.isBlank()
                    Column {
                        Text(
                            text = "Serviço realizado *",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDescError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = state.descricaoInput,
                            onValueChange = {
                                state.descricaoInput = it
                                if (it.isNotBlank() && state.valorInput.replace(",", ".").toDoubleOrNull() != null) {
                                    state.showValidationError = false
                                }
                            },
                            placeholder = { Text("Ex: Higienização Completa de Split 12k BTUs") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.PlaylistAddCheck,
                                    contentDescription = null,
                                    tint = if (isDescError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                )
                            },
                            isError = isDescError,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            shape = RoundedCornerShape(12.dp),
                            colors = modernTextFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("servico_descricao_input")
                        )
                        if (isDescError) {
                            Text(
                                text = "Informe o serviço realizado.",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                            )
                        }
                    }
                }
            }

            // Card 2: Precificação
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    inputBorderWidth,
                    if (isDark) inputBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "PRECIFICAÇÃO DO SERVIÇO",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    val parsedVal = state.valorInput.trim().replace("R$", "", ignoreCase = true)
                        .replace(" ", "")
                        .replace(',', '.')
                        .toDoubleOrNull()
                    val isValorError = state.showValidationError && (parsedVal == null || parsedVal < 0.0)

                    Column {
                        Text(
                            text = "Valor Padrão (R$) *",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isValorError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = state.valorInput,
                            onValueChange = {
                                state.valorInput = it
                                if (state.descricaoInput.isNotBlank() && it.replace(",", ".").toDoubleOrNull() != null) {
                                    state.showValidationError = false
                                }
                            },
                            placeholder = { Text("0,00") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.AttachMoney,
                                    contentDescription = null,
                                    tint = if (isValorError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                )
                            },
                            isError = isValorError,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            colors = modernTextFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("servico_valor_input")
                        )
                        if (isValorError) {
                            Text(
                                text = "Informe um valor válido (ex: 180,00).",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ServicosCatalogoContent(
    viewModel: ClimaGestViewModel,
    state: ServicosCatalogoState,
    modifier: Modifier = Modifier,
    onSelectForBudget: ((ServicoRealizado) -> Unit)? = null
) {
    val servicos by viewModel.servicosRealizadosState.collectAsStateWithLifecycle()
    val isDark = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)
    val ptBr = remember { Locale("pt", "BR") }

    val filteredServicos = remember(servicos, state.searchQuery) {
        val base = servicos.sortedBy { it.descricao.lowercase() }
        if (state.searchQuery.isBlank()) base
        else base.filter {
            it.descricao.contains(state.searchQuery, ignoreCase = true)
        }
    }

    ServicosDeleteDialog(state = state, viewModel = viewModel)
    ServicoDetalhesDialog(state = state, viewModel = viewModel)

    Column(modifier = modifier.fillMaxSize()) {
        // Search Field - Minimalist pill style matching Peças
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = { state.searchQuery = it },
            placeholder = { Text("Buscar por serviços..", fontSize = 14.sp) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("servicos_search_input"),
            shape = RoundedCornerShape(24.dp),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Buscar serviço",
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { state.searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Limpar busca",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Mostrando ${filteredServicos.size} item(ns)",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (onSelectForBudget != null) {
                Text(
                    text = "Toque em \"Usar\" para preencher",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (filteredServicos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        modifier = Modifier.size(80.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PlaylistAddCheck,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (state.searchQuery.isBlank()) "Nenhum serviço cadastrado" else "Nenhum resultado encontrado",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (state.searchQuery.isBlank()) {
                            "Adicione novos serviços clicando no botão para agilizar seus orçamentos."
                        } else {
                            "Tente buscar por termos diferentes."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredServicos, key = { it.id }) { servico ->
                    var showCardMenu by remember(servico.id) { mutableStateOf(false) }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (onSelectForBudget != null) {
                                    onSelectForBudget.invoke(servico)
                                } else {
                                    state.selectedServicoForDetails = servico
                                }
                            }
                            .testTag("servico_card_${servico.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF161E2E) else Color.White
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF161E2E) else Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = servico.descricao,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "R$ " + String.format(ptBr, "%.2f", servico.valor),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (onSelectForBudget != null) {
                                    OutlinedButton(
                                        onClick = { onSelectForBudget.invoke(servico) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("usar_servico_${servico.id}")
                                    ) {
                                        Text("Usar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Box {
                                    IconButton(
                                        onClick = { showCardMenu = true },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("menu_servico_${servico.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "Mais opções",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showCardMenu,
                                        onDismissRequest = { showCardMenu = false },
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(
                                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                                RoundedCornerShape(16.dp)
                                            ),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Editar", fontWeight = FontWeight.Medium) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                showCardMenu = false
                                                state.openEditForm(servico)
                                            },
                                            modifier = Modifier.testTag("editar_servico_${servico.id}")
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "Excluir",
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                showCardMenu = false
                                                state.servicoPendingDelete = servico
                                            },
                                            modifier = Modifier.testTag("excluir_servico_${servico.id}")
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicosCatalogoScreen(
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit,
    onSelectForBudget: ((ServicoRealizado) -> Unit)? = null,
    openAddFormInitially: Boolean = false
) {
    val state = rememberServicosCatalogoState(initialFormOpen = openAddFormInitially)

    if (state.isFormOpen) {
        ServicoCadastroScreen(
            state = state,
            viewModel = viewModel,
            onSelectForBudget = onSelectForBudget
        )
        return
    }

    BackHandler { onBack() }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Serviços Salvos",
                subtitle = "Catálogo reutilizável em orçamentos",
                applyStatusBarPadding = true,
                backButtonTestTag = "servicos_back_button",
                onBackClick = onBack
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { state.openCreateForm() },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Adicionar Serviço", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("novo_servico_fab")
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        ServicosCatalogoContent(
            viewModel = viewModel,
            state = state,
            modifier = Modifier.padding(paddingValues),
            onSelectForBudget = onSelectForBudget
        )
    }
}
