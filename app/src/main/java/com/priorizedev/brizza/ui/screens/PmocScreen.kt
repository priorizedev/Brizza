package com.priorizedev.brizza.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.PmocEquipamento
import com.priorizedev.brizza.data.model.PmocReport
import com.priorizedev.brizza.data.model.Tecnico
import com.priorizedev.brizza.data.model.generateRandomId
import com.priorizedev.brizza.ui.components.SignaturePad
import com.priorizedev.brizza.ui.viewmodel.ClimaGestViewModel
import com.priorizedev.brizza.util.PmocResponsabilidadeTecnica
import com.priorizedev.brizza.util.PmocRotinaItem
import com.priorizedev.brizza.util.PmocRotinasHelper
import com.priorizedev.brizza.util.ReportUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PmocScreen(
    viewModel: ClimaGestViewModel,
    onNavigateToDetails: (String) -> Unit,
    onNavigateToCreate: () -> Unit,
    onBack: () -> Unit
) {
    val pmocs by viewModel.pmocReportsState.collectAsStateWithLifecycle()
    val clientes by viewModel.clientesState.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "PMOC • Planos de Controle",
                applyStatusBarPadding = true,
                onBackClick = onBack
            )
        },
        floatingActionButton = {
            if (clientes.isNotEmpty()) {
                FloatingActionButton(
                    onClick = {
                        if (!viewModel.premiumAtivo.value) {
                            viewModel.triggerLimitation("Limite do Plano FREE! A criação e geração de relatórios de PMOC é exclusiva do plano PREMIUM.")
                        } else {
                            onNavigateToCreate()
                        }
                    },
                    modifier = Modifier.testTag("pmoc_fab_novo"),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Gerar Novo PMOC")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PmocCanvasBg)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (pmocs.isNotEmpty()) {
                CompactOutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Buscar por número do PMOC ou cliente...",
                    leadingIcon = Icons.Default.Search,
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Limpar busca",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val filteredPmocs = remember(pmocs, clientes, searchQuery) {
                if (searchQuery.isBlank()) {
                    pmocs
                } else {
                    pmocs.filter { pmoc ->
                        val cliName = clientes.find { it.id == pmoc.clienteId }?.nome ?: ""
                        pmoc.numeroPmoc.contains(searchQuery, ignoreCase = true) ||
                            cliName.contains(searchQuery, ignoreCase = true) ||
                            pmoc.mesRef.contains(searchQuery, ignoreCase = true)
                    }
                }
            }

            if (filteredPmocs.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, PmocSlateBorder)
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
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(PmocIceBlueBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (pmocs.isEmpty()) "Nenhum relatório PMOC gerado" else "Nenhum PMOC encontrado",
                            color = PmocSlateTextDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                clientes.isEmpty() -> "Cadastre um cliente primeiro para operar a central PMOC."
                                pmocs.isEmpty() -> "Toque no botão '+' abaixo para gerar seu primeiro plano mensal."
                                else -> "Tente buscar com outro termo."
                            },
                            fontSize = 12.5.sp,
                            color = PmocSlateTextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filteredPmocs, key = { it.id }) { pmoc ->
                        val clientName = clientes.find { it.id == pmoc.clienteId }?.nome ?: "Cliente Excluído"
                        val isSigned = pmoc.assinaturaDigitalTecnico.isNotEmpty() && pmoc.assinaturaDigitalCliente.isNotEmpty()
                        val statusColor = if (isSigned) PmocEmeraldTextDark else PmocAmberText
                        val statusBg = if (isSigned) PmocEmeraldBg else PmocAmberBg
                        val stripeColor = if (isSigned) Color(0xFF10B981) else MaterialTheme.colorScheme.primary

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToDetails(pmoc.id) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, PmocSlateBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .fillMaxHeight()
                                        .background(stripeColor)
                                )
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = pmoc.numeroPmoc,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.5.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Surface(
                                                color = statusBg,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = if (isSigned) "Assinado" else "Pendente",
                                                    color = statusColor,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = clientName,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PmocSlateTextDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Ref: ${pmoc.mesRef} • Emissão: ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(pmoc.dataGeracao))}",
                                            fontSize = 11.5.sp,
                                            color = PmocSlateTextMuted
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(PmocIceBlueBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = "Ver Detalhes",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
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
fun PmocCreateWizard(
    viewModel: ClimaGestViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val clientes by viewModel.clientesState.collectAsStateWithLifecycle()
    val tecnicos by viewModel.tecnicosState.collectAsStateWithLifecycle()
    val allEquipamentos by viewModel.equipamentosState.collectAsStateWithLifecycle()

    var step by remember { mutableIntStateOf(1) }
    val listState = rememberLazyListState()

    LaunchedEffect(step) {
        listState.scrollToItem(0)
    }

    BackHandler {
        if (step > 1) step-- else onBack()
    }

    // Step 1: Base info & dynamic equipment selection
    var selectedCliente by remember { mutableStateOf<Cliente?>(null) }
    var dropdownCliExpanded by remember { mutableStateOf(false) }
    var selectedTecnico by remember { mutableStateOf<Tecnico?>(null) }
    var dropdownTecExpanded by remember { mutableStateOf(false) }

    val defaultYear = remember { SimpleDateFormat("yyyy", Locale.getDefault()).format(Date()) }
    val defaultMesRef = remember {
        SimpleDateFormat("MMMM/yyyy", Locale("pt", "BR")).format(Date()).replaceFirstChar { it.uppercase() }
    }
    var mesRef by remember { mutableStateOf(defaultMesRef) }
    var numeroPmoc by remember { mutableStateOf("PMOC-$defaultYear-${(1000..9999).random()}") }
    var showEditNumeroDialog by remember { mutableStateOf(false) }
    var tempNumeroPrefix by remember { mutableStateOf("PMOC-$defaultYear-") }
    var tempNumeroDigits by remember { mutableStateOf("") }

    val validClientes = remember(clientes) {
        clientes.filter {
            !it.id.startsWith("AVULSO_") &&
                !it.documento.startsWith("AVULSO_") &&
                !it.nome.startsWith("Cliente Avulso") &&
                it.nome.isNotBlank()
        }.distinctBy { it.id }.sortedBy { it.nome.lowercase() }
    }

    val clientEquipments = remember(selectedCliente, allEquipamentos) {
        if (selectedCliente != null) {
            allEquipamentos.filter { it.clienteId == selectedCliente!!.id }
        } else {
            emptyList()
        }
    }

    val selectedEquipmentsSet = remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(selectedCliente) {
        if (selectedCliente != null) {
            val equips = viewModel.equipamentosState.value.filter { it.clienteId == selectedCliente!!.id }
            selectedEquipmentsSet.value = equips.map { it.id }.toSet()
        } else {
            selectedEquipmentsSet.value = emptySet()
        }
    }

    val ambientesListState = remember(selectedCliente) {
        if (selectedCliente != null) {
            viewModel.getAmbientesPorClienteFlow(selectedCliente!!.id)
        } else {
            kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val selectedClientEquips = remember(clientEquipments, selectedEquipmentsSet.value) {
        clientEquipments.filter { it.id in selectedEquipmentsSet.value }
    }

    // Step 2: Individual routines & periodicities per equipment
    val periodicitiesList = remember { PmocRotinasHelper.periodicidadesPadrao }
    val routinesByEquipment = remember { mutableStateMapOf<String, SnapshotStateList<Pair<String, String>>>() }
    var expandedEquipId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedEquipmentsSet.value, allEquipamentos) {
        selectedEquipmentsSet.value.forEach { eqId ->
            if (!routinesByEquipment.containsKey(eqId)) {
                val eqType = allEquipamentos.find { it.id == eqId }?.tipo ?: "Split"
                routinesByEquipment[eqId] = PmocRotinasHelper.defaultRoutinesPairs(eqType).toMutableStateList()
            }
        }
        if (expandedEquipId != null && expandedEquipId !in selectedEquipmentsSet.value) {
            expandedEquipId = selectedEquipmentsSet.value.firstOrNull()
        }
    }

    LaunchedEffect(step, selectedClientEquips) {
        if (step == 2 && (expandedEquipId == null || selectedClientEquips.none { it.id == expandedEquipId })) {
            expandedEquipId = selectedClientEquips.firstOrNull()?.id
        }
    }

    var showAddRoutineDialog by remember { mutableStateOf(false) }
    var addRoutineTargetEquipId by remember { mutableStateOf<String?>(null) }
    var addRoutineApplyToAll by remember { mutableStateOf(false) }
    var newRoutineTitle by remember { mutableStateOf("") }
    var newRoutinePeriodicity by remember { mutableStateOf("Mensal") }

    // Step 3: Operational Procedures
    val opsList = remember {
        mutableStateListOf(
            Pair("1. Acionamento e desligamento", "O sistema de climatização deve ser acionado mediante o controle remoto ou painel de operação do equipamento, observando as seguintes orientações:\n\n- Acionar o equipamento somente quando o ambiente estiver ocupado ou com antecedência máxima de 30 minutos antes da ocupação.\n- Desligar o equipamento ao final do expediente ou quando o ambiente permanecer desocupado por período superior a [X] horas.\n- Aguardar no mínimo 3 (três) minutos entre o desligamento e um novo acionamento, a fim de proteger o compressor.\n- Em caso de queda de energia, aguardar o restabelecimento e somente religar após intervalo mínimo de 3 minutos."),
            Pair("2. Setpoint e faixas de operação", "A operação do sistema deve respeitar as faixas de temperatura e umidade estabelecidas pela NBR 16.401-2 e recomendadas pelo Ministério da Saúde:\n\n- Temperatura de bulbo seco: entre 23°C e 26°C no período de verão; entre 21°C e 23°C no período de inverno (quando aplicável).\n- Umidade relativa do ar: entre 40% e 65%.\n- Renovação de ar: garantir entrada mínima de ar externo conforme especificado no projeto do sistema.\n\nÉ vedado o ajuste de temperatura abaixo de 20°C ou acima de 28°C, salvo orientação expressa do responsável técnico."),
            Pair("3. Ventilação e renovação de ar", "Para garantir a qualidade do ar interno e o correto funcionamento do sistema:\n\n- Manter portas e janelas fechadas durante o funcionamento do equipamento de climatização.\n- Não obstruir as grelhas de insuflamento, retorno de ar ou tomadas de ar externo com móveis, equipamentos ou objetos.\n- Verificar periodicamente se as entradas de ar externo estão desobstruídas e limpas.\n- Em ambientes com alta ocupação, garantir que a renovação de ar mínima prevista em projeto esteja sendo cumprida."),
            Pair("4. Responsabilidades de operação", "A operação cotidiana do sistema de climatização é de responsabilidade de:\n\n- Operador(es) habilitado(s): [Nome(s) do(s) operador(es)]\n- Cargo/função: [Cargo]\n- Contato: [Telefone / e-mail]\n\nQualquer anormalidade observada durante a operação — ruídos, odores, vazamentos ou falhas — deve ser comunicada imediatamente ao responsável técnico antes de qualquer tentativa de intervention.\n\n- Responsável técnico (RT): [Nome do RT]\n- Registro: [CREA/CFT nº]\n- Contato em horário comercial: [Telefone]"),
            Pair("5. Programação de horários", "O sistema de climatização deve operar dentro dos seguintes horários, ajustados conforme a ocupação do estabelecimento:\n\n- Dias úteis: [Horário de início] às [Horário de término]\n- Sábados: [Horário de início] às [Horário de término] / Não opera\n- Domingos e feriados: [Horário de início] às [Horário de término] / Não opera\n\nQuando disponível, utilizar o temporizador (timer) do próprio equipamento para automatizar o desligamento ao final do expediente. Alterações na programação devem ser comunicadas ao RT."),
            Pair("6. Registro de funcionamento", "O operador responsável deve registrar mensalmente as seguintes informações no logbook do PMOC:\n\n- Temperatura medida no ambiente (bulbo seco) e comparação com o setpoint programado.\n- Ocorrências de desligamento automático, alarmes ou falhas observadas.\n- Qualquer alteração nas condições de operação (mudança de layout, aumento de ocupação, obras no local).\n- Data e nome do operador que realizou o registro.\n\nO registro deve ser mantido disponível no local de instalação para fins de fiscalização pela Vigilância Sanitária, conforme exigência da Portaria MS nº 3.523/98 e Lei nº 13.589/2018.")
        )
    }
    var expandedOpIndex by remember { mutableStateOf<Int?>(null) }

    // Step 4: Emergency Procedures
    val emsList = remember {
        mutableStateListOf(
            Pair("E1. Vazamento de água (condensado)", "Situação: Água gotejando da unidade interna, acúmulo no piso ou manchas de umidade próximas ao equipamento.\n\nAção imediata:\n\n- Desligar o equipamento pelo controle remoto ou pelo disjuntor dedicado.\n- Proteger equipamentos elétricos e documentos próximos ao vazamento.\n- Acionar imediatamente o responsável técnico: [Nome do RT] — [Telefone]\n- Não religar o equipamento até que a causa do vazamento seja identificada e corrigida pelo RT.\n- Registrar a ocorrência no logbook, informando data, hora e condições observadas."),
            Pair("E2. Odor, fumaça ou superaquecimento", "Situação: Cheiro de queimado, fumaça visível ou equipamento com temperatura superficial anormalmente elevada.\n\nAção imediata:\n\n- Desligar o equipamento imediatamente pelo disjuntor (não pelo controle remoto).\n- Se houver fumaça ou risco de incêndio, evacuar o ambiente e acionar o Corpo de Bombeiros: 193.\n- Não utilizar extintores de água em equipamentos elétricos energizados.\n- Acionar o responsável técnico: [Nome do RT] — [Telefone]\n- Não religar o equipamento sob nenhuma hipótese antes da inspeção técnica.\n- Registrar a ocorrência no logbook."),
            Pair("E3. Falha elétrica ou desligamento automático", "Situação: O equipamento desliga sozinho, exibe código de erro no display ou não responde ao acionamento.\n\nAção imediata:\n\n- Anotar o código de erro exibido no display (se houver).\n- Aguardar mínimo de 3 minutos e tentar um novo acionamento.\n- Se o equipamento desligar novamente ou não ligar, acionar o responsável técnico: [Nome do RT] — [Telefone]\n- Não forçar o funcionamento por meios alternativos (bypass de proteção, reset forçado).\n- Em caso de queda geral de energia, aguardar o restabelecimento e observar o intervalo mínimo de 3 minutos antes de religar.\n- Registrar a ocorrência no logbook."),
            Pair("E4. Suspeita de vazamento de gás refrigerante", "Situação: Cheiro adocicado ou levemente étereo próximo ao equipamento; formação de gelo na tubulação; perda de capacidade de refrigeração sem causa aparente.\n\nAção imediata:\n\n- Desligar o equipamento pelo disjuntor — não pelo controle remoto.\n- Ventilar o ambiente abrindo portas e janelas imediatamente.\n- Não acionar interruptores, tomadas ou qualquer equipamento elétrico no ambiente (risco de ignição).\n- Evacuar o ambiente e aguardar a ventilação completa.\n- Acionar com urgência o responsável técnico habilitado: [Nome do RT] — [Telefone]\n- Não religar o equipamento até inspeção, identificação e correção do vazamento por profissional habilitado com equipamento adequado (detector eletrônico).\n- Registrar a ocorrência no logbook.\n\nAtenção: a recarga de gás refrigerante só pode ser realizada por técnico habilitado com certificação junto ao IBAMA (Lei nº 12.187/2009)."),
            Pair("E5. Qualidade do ar comprometida", "Situação: Ocupantes do ambiente apresentam sintomas como tosse persistente, irritação nas vias aéreas, alergias, tontura ou mal-estar sem causa aparente; odor desagradável proveniente do equipamento.\n\nAção imediata:\n\n- Interromper o funcionamento do sistema de climatização.\n- Ventilar o ambiente naturalmente abrindo portas e janelas.\n- Remover os ocupantes que apresentem sintomas e, se necessário, acionar o SAMU: 192.\n- Acionar o responsável técnico para inspeção microbiológica urgente: [Nome do RT] — [Telefone]\n- Não religar o sistema antes de inspeção completa, limpeza e higienização por profissional habilitado.\n- Registrar todos os sintomas relatados, número de pessoas afetadas, data e hora no logbook.\n\nEsta situação pode caracterizar a \"Síndrome do Edifício Doente\", prevista na Portaria MS nº 3.523/98. A omissão pode gerar responsabilidade civil e sanitária ao proprietário ou gestor do imóvel."),
            Pair("E6. Contatos de emergência", "Os contatos abaixo devem estar afixados próximos ao painel de operação ou em local de fácil acesso a todos os ocupantes:\n\n- Responsável técnico (RT): [Nome do RT] — [Telefone]\n- Empresa de manutenção: [Nome da empresa] — [Telefone]\n- SAMU: 192\n- Corpo de Bombeiros: 193\n- Defesa Civil: 199\n- Vigilância Sanitária Municipal: [Telefone]")
        )
    }
    var expandedEmIndex by remember { mutableStateOf<Int?>(null) }

    // Step 4: Responsabilidade Técnica (Nenhum / ART / TRT) & Step 5: Assinaturas
    var responsabilidadeTecnica by remember { mutableStateOf(PmocResponsabilidadeTecnica()) }
    var sigTecbase64 by remember { mutableStateOf("") }
    var sigClibase64 by remember { mutableStateOf("") }

    fun advanceStep() {
        focusManager.clearFocus()
        when (step) {
            1 -> {
                if (selectedCliente == null || selectedTecnico == null || mesRef.isBlank() || numeroPmoc.isBlank()) {
                    Toast.makeText(context, "Preencha todos os campos obrigatórios primeiro!", Toast.LENGTH_SHORT).show()
                } else if (selectedEquipmentsSet.value.isEmpty()) {
                    Toast.makeText(context, "Selecione ao menos um equipamento para o controle de PMOC!", Toast.LENGTH_LONG).show()
                } else {
                    step = 2
                }
            }
            2, 3 -> step++
            4 -> {
                if ((responsabilidadeTecnica.isArt || responsabilidadeTecnica.isTrt) && responsabilidadeTecnica.numero.isBlank()) {
                    val label = if (responsabilidadeTecnica.isArt) "da ART" else "do TRT"
                    Toast.makeText(context, "Informe o número $label ou selecione Nenhum!", Toast.LENGTH_SHORT).show()
                } else {
                    step = 5
                }
            }
        }
    }

    fun generateAndSavePmoc() {
        focusManager.clearFocus()
        if (selectedCliente == null || selectedTecnico == null) {
            Toast.makeText(context, "Dados do cliente ou técnico incompletos.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!viewModel.premiumAtivo.value) {
            viewModel.triggerLimitation("Limite do Plano FREE! A geração de relatórios de PMOC é exclusiva do plano PREMIUM.")
            return
        }

        val now = System.currentTimeMillis()
        val pmocId = generateRandomId()
        val selectedIdsList = selectedEquipmentsSet.value
        val equips = viewModel.equipamentosState.value.filter { it.id in selectedIdsList }
        val eqIdsString = equips.joinToString(",") { it.id }
        val opsJson = PmocRotinasHelper.encodeProcedimentos(opsList.toList())
        val emsJson = PmocRotinasHelper.encodeProcedimentos(emsList.toList())
        val formattedArtTrt = PmocRotinasHelper.formatResponsabilidadeDisplay(responsabilidadeTecnica)
        val respTecnicaJson = PmocRotinasHelper.encodeResponsabilidadeTecnica(responsabilidadeTecnica)

        val finalPmoc = PmocReport(
            id = pmocId,
            numeroPmoc = numeroPmoc.trim(),
            clienteId = selectedCliente!!.id,
            tecnicoId = selectedTecnico!!.id,
            dataGeracao = now,
            mesRef = mesRef.trim(),
            artTrt = formattedArtTrt,
            tipoResponsabilidade = responsabilidadeTecnica.tipo,
            responsabilidadeTecnicaJson = respTecnicaJson,
            assinaturaDigitalTecnico = sigTecbase64,
            assinaturaDigitalCliente = sigClibase64,
            equipamentosSelecionadosIds = eqIdsString,
            procedimentosOperacionaisJson = opsJson,
            procedimentosEmergenciaisJson = emsJson
        )

        val pmocEquipamentosList = equips.map { eq ->
            val eqRoutinesPairs = routinesByEquipment[eq.id]?.toList()
                ?: PmocRotinasHelper.defaultRoutinesPairs(eq.tipo)
            val rotinasComDatas = PmocRotinasHelper.buildRotinasList(
                pairs = eqRoutinesPairs,
                mesRef = mesRef.trim(),
                baseTimestamp = now
            )
            val ambienteNome = ambientesListState.value.firstOrNull { it.id == eq.ambienteId }?.nome ?: ""
            val eqNome = buildString {
                append(eq.marca.trim())
                if (eq.capacidadeBtu > 0) {
                    if (isNotEmpty()) append(" ")
                    append("${eq.capacidadeBtu} BTU")
                }
            }.ifBlank { eq.modelo.ifBlank { eq.tipo } }

            PmocEquipamento(
                id = "${pmocId}_${eq.id}",
                pmocId = pmocId,
                numeroPmoc = numeroPmoc.trim(),
                equipamentoId = eq.id,
                equipamentoTag = eq.tag,
                equipamentoNome = eqNome,
                ambienteNome = ambienteNome,
                rotinasJson = PmocRotinasHelper.encodeRotinas(rotinasComDatas)
            )
        }

        viewModel.salvarPmocComEquipamentos(finalPmoc, pmocEquipamentosList)

        val file = ReportUtils.generatePmocPdf(
            context = context,
            pmoc = finalPmoc,
            cliente = selectedCliente!!,
            tecnico = selectedTecnico,
            ambientes = ambientesListState.value,
            equipamentos = equips,
            pmocEquipamentos = pmocEquipamentosList
        )

        if (file != null) {
            ReportUtils.sharePdf(context, file)
            onBack()
        } else {
            Toast.makeText(context, "Erro ao gerar PDF do PMOC.", Toast.LENGTH_SHORT).show()
        }
    }

    if (showEditNumeroDialog) {
        PmocEditNumeroDialog(
            prefix = tempNumeroPrefix,
            digits = tempNumeroDigits,
            onDigitsChange = { tempNumeroDigits = it },
            onDismiss = { showEditNumeroDialog = false },
            onConfirm = {
                val digits = tempNumeroDigits.filter { it.isDigit() }
                if (digits.length == 4) {
                    numeroPmoc = "$tempNumeroPrefix$digits"
                    showEditNumeroDialog = false
                } else {
                    Toast.makeText(context, "Informe os 4 últimos dígitos!", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (showAddRoutineDialog) {
        val activeEquip = selectedClientEquips.find { it.id == addRoutineTargetEquipId }
            ?: selectedClientEquips.find { it.id == expandedEquipId }
            ?: selectedClientEquips.firstOrNull()
        val currentEquipLabel = activeEquip?.let { eq ->
            val btuStr = if (eq.capacidadeBtu > 0) " ${eq.capacidadeBtu} BTU" else ""
            listOfNotNull(
                eq.tag.takeIf { it.isNotBlank() },
                "${eq.marca}$btuStr".trim().takeIf { it.isNotBlank() }
            ).joinToString(" • ")
        } ?: "Equipamento selecionado"

        PmocAddRoutineDialog(
            routineTitle = newRoutineTitle,
            onRoutineTitleChange = { newRoutineTitle = it },
            periodicity = newRoutinePeriodicity,
            periodicities = periodicitiesList,
            onPeriodicityChange = { newRoutinePeriodicity = it },
            currentEquipmentLabel = currentEquipLabel,
            totalEquipmentsCount = selectedClientEquips.size,
            applyToAllEquipments = addRoutineApplyToAll,
            onApplyToAllChange = { addRoutineApplyToAll = it },
            onDismiss = {
                showAddRoutineDialog = false
                newRoutineTitle = ""
            },
            onConfirm = {
                val trimmedTitle = newRoutineTitle.trim()
                if (trimmedTitle.isBlank()) {
                    Toast.makeText(context, "Informe a descrição da rotina!", Toast.LENGTH_SHORT).show()
                    return@PmocAddRoutineDialog
                }
                val newPair = Pair(trimmedTitle, newRoutinePeriodicity)
                if (addRoutineApplyToAll) {
                    selectedClientEquips.forEach { eq ->
                        val list = routinesByEquipment.getOrPut(eq.id) {
                            PmocRotinasHelper.defaultRoutinesPairs(eq.tipo).toMutableStateList()
                        }
                        list.add(0, newPair)
                    }
                    Toast.makeText(
                        context,
                        "Rotina adicionada em todos os ${selectedClientEquips.size} equipamentos!",
                        Toast.LENGTH_SHORT
                    ).show()
                } else if (activeEquip != null) {
                    val list = routinesByEquipment.getOrPut(activeEquip.id) {
                        PmocRotinasHelper.defaultRoutinesPairs(activeEquip.tipo).toMutableStateList()
                    }
                    list.add(0, newPair)
                    expandedEquipId = activeEquip.id
                    Toast.makeText(
                        context,
                        "Rotina adicionada em ${activeEquip.tag.ifBlank { activeEquip.marca }}!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                newRoutineTitle = ""
                showAddRoutineDialog = false
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HeaderModel8ElegantBlueGradient(
                title = "Novo PMOC",
                applyStatusBarPadding = true,
                onBackClick = {
                    focusManager.clearFocus()
                    if (step > 1) step-- else onBack()
                },
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        if (step > 1) {
                            IconButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    step--
                                },
                                modifier = Modifier.testTag("pmoc_header_prev_step")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Etapa anterior",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        if (step < 5) {
                            IconButton(
                                onClick = { advanceStep() },
                                modifier = Modifier.testTag("pmoc_header_next_step")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Próxima etapa",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .background(PmocCanvasBg)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { focusManager.clearFocus() })
                }
        ) {
            PmocWizardStepperHeader(
                currentStep = step,
                numeroPmoc = numeroPmoc
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step == 1) {
                    // Number Banner matching Orçamentos Step 1
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(PmocIceBlueBg, MaterialTheme.colorScheme.surface)
                                        )
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ReceiptLong,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "NÚMERO DE REGISTRO PMOC",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.6.sp,
                                            color = PmocSlateTextMuted
                                        )
                                        Text(
                                            text = "#$numeroPmoc",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            numeroPmoc = "PMOC-$defaultYear-${(1000..9999).random()}"
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.surface)
                                                .border(1.dp, PmocSlateBorder, RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Shuffle,
                                                contentDescription = "Gerar Número Aleatório",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            val lastDash = numeroPmoc.lastIndexOf('-')
                                            if (lastDash >= 0) {
                                                tempNumeroPrefix = numeroPmoc.substring(0, lastDash + 1)
                                                tempNumeroDigits = numeroPmoc.substring(lastDash + 1).filter { it.isDigit() }.take(4)
                                            } else {
                                                tempNumeroPrefix = "PMOC-$defaultYear-"
                                                tempNumeroDigits = numeroPmoc.filter { it.isDigit() }.takeLast(4)
                                            }
                                            showEditNumeroDialog = true
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.surface)
                                                .border(1.dp, PmocSlateBorder, RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Personalizar Número",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Identification & Technician Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, PmocSlateBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                OrcamentoCardHeader(
                                    title = "Identificação & Responsável",
                                    icon = Icons.Default.Assignment
                                )

                                // Cliente Selector
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OrcamentoSelectorField(
                                        label = "Cliente Proprietário *",
                                        value = selectedCliente?.nome ?: "",
                                        placeholder = "Selecionar cliente da lista",
                                        leadingIcon = Icons.Default.Person,
                                        modifier = Modifier.testTag("pmoc_cliente_selector"),
                                        onClick = { dropdownCliExpanded = true }
                                    )
                                    DropdownMenu(
                                        expanded = dropdownCliExpanded,
                                        onDismissRequest = { dropdownCliExpanded = false },
                                        modifier = Modifier
                                            .widthIn(min = 260.dp, max = 360.dp)
                                            .heightIn(max = 260.dp)
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(
                                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                                RoundedCornerShape(16.dp)
                                            ),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        if (validClientes.isEmpty()) {
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                },
                                                text = { Text("Nenhum cliente cadastrado", fontSize = 13.sp) },
                                                onClick = { dropdownCliExpanded = false }
                                            )
                                        } else {
                                            validClientes.forEach { cli ->
                                                DropdownMenuItem(
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Default.PersonOutline,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    },
                                                    text = {
                                                        Column {
                                                            Text(cli.nome, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                            val sub = cli.documento.ifBlank { cli.telefone.ifBlank { cli.email } }
                                                            if (sub.isNotBlank()) {
                                                                Text(sub, fontSize = 11.sp, color = PmocSlateTextMuted)
                                                            }
                                                        }
                                                    },
                                                    onClick = {
                                                        selectedCliente = cli
                                                        dropdownCliExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Técnico Selector
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OrcamentoSelectorField(
                                        label = "Técnico Responsável *",
                                        value = selectedTecnico?.nome ?: "",
                                        placeholder = "Selecionar técnico responsável",
                                        leadingIcon = Icons.Default.Engineering,
                                        modifier = Modifier.testTag("pmoc_tecnico_selector"),
                                        onClick = { dropdownTecExpanded = true }
                                    )
                                    DropdownMenu(
                                        expanded = dropdownTecExpanded,
                                        onDismissRequest = { dropdownTecExpanded = false },
                                        modifier = Modifier
                                            .widthIn(min = 260.dp, max = 360.dp)
                                            .heightIn(max = 260.dp)
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(
                                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                                RoundedCornerShape(16.dp)
                                            ),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        if (tecnicos.isEmpty()) {
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                },
                                                text = { Text("Sem técnicos cadastrados. Crie um perfil primeiro!", fontSize = 13.sp) },
                                                onClick = { dropdownTecExpanded = false }
                                            )
                                        } else {
                                            tecnicos.forEach { tec ->
                                                DropdownMenuItem(
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Default.Engineering,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    },
                                                    text = {
                                                        Column {
                                                            Text(tec.nome, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                            val sub = tec.creaCft.ifBlank { tec.email }
                                                            if (sub.isNotBlank()) {
                                                                Text(sub, fontSize = 11.sp, color = PmocSlateTextMuted)
                                                            }
                                                        }
                                                    },
                                                    onClick = {
                                                        selectedTecnico = tec
                                                        dropdownTecExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Mês de Referência *",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PmocSlateTextLabel
                                    )
                                    CompactOutlinedTextField(
                                        value = mesRef,
                                        onValueChange = { mesRef = it },
                                        placeholder = "Ex: Novembro/2026",
                                        leadingIcon = Icons.Default.CalendarMonth,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // Equipment Selection Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, PmocSlateBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        OrcamentoCardHeader(
                                            title = "Equipamentos Sob Controle",
                                            icon = Icons.Default.AcUnit
                                        )
                                    }
                                }

                                if (selectedCliente == null) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = PmocSlateTrack,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, PmocSlateBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Info,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Selecione um cliente proprietário acima para carregar os equipamentos vinculados ao PMOC.",
                                                fontSize = 12.5.sp,
                                                color = PmocSlateTextMuted
                                            )
                                        }
                                    }
                                } else if (clientEquipments.isEmpty()) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = PmocSlateTrack,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, PmocSlateBorder)
                                    ) {
                                        Text(
                                            text = "Este cliente não possui equipamentos cadastrados. Cadastre equipamentos na ficha do cliente antes de gerar o PMOC.",
                                            fontSize = 12.5.sp,
                                            color = PmocSlateTextMuted,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                } else {
                                    val allSelected = clientEquipments.isNotEmpty() && selectedEquipmentsSet.value.size == clientEquipments.size

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(PmocSlateTrack)
                                            .clickable {
                                                selectedEquipmentsSet.value = if (allSelected) {
                                                    emptySet()
                                                } else {
                                                    clientEquipments.map { it.id }.toSet()
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(
                                                checked = allSelected,
                                                onCheckedChange = { checked ->
                                                    selectedEquipmentsSet.value = if (checked == true) {
                                                        clientEquipments.map { it.id }.toSet()
                                                    } else {
                                                        emptySet()
                                                    }
                                                }
                                            )
                                            Text(
                                                text = if (allSelected) "Desmarcar Todos" else "Marcar Todos",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PmocSlateTextDark
                                            )
                                        }

                                        Surface(
                                            color = PmocIceBlueBg,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "${selectedEquipmentsSet.value.size}/${clientEquipments.size} sel.",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    if (selectedEquipmentsSet.value.isEmpty()) {
                                        Surface(
                                            color = PmocDangerBg,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, PmocDangerBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.WarningAmber,
                                                    contentDescription = null,
                                                    tint = PmocDangerText,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Selecione ao menos um equipamento para incluir no PMOC.",
                                                    color = PmocDangerTextDeep,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        clientEquipments.forEach { eq ->
                                            val ambientName = ambientesListState.value.firstOrNull { it.id == eq.ambienteId }?.nome ?: "Ambiente não informado"
                                            val isChecked = selectedEquipmentsSet.value.contains(eq.id)
                                            val eqStripe = if (isChecked) MaterialTheme.colorScheme.primary else PmocSlateBorderStrong

                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable {
                                                        selectedEquipmentsSet.value = if (isChecked) {
                                                            selectedEquipmentsSet.value - eq.id
                                                        } else {
                                                            selectedEquipmentsSet.value + eq.id
                                                        }
                                                    },
                                                color = if (isChecked) PmocIceBlueBg.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isChecked) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else PmocSlateBorder
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(IntrinsicSize.Min),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(4.dp)
                                                            .fillMaxHeight()
                                                            .background(eqStripe)
                                                    )
                                                    Row(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .padding(start = 10.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        Checkbox(
                                                            checked = isChecked,
                                                            onCheckedChange = null
                                                        )
                                                        Column(
                                                            modifier = Modifier.weight(1f),
                                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                            ) {
                                                                Surface(
                                                                    color = PmocIceBlueBg,
                                                                    shape = RoundedCornerShape(6.dp)
                                                                ) {
                                                                    Text(
                                                                        text = eq.tag.ifBlank { "EQ" },
                                                                        fontSize = 10.5.sp,
                                                                        fontWeight = FontWeight.ExtraBold,
                                                                        color = MaterialTheme.colorScheme.primary,
                                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                    )
                                                                }
                                                                val btuLabel = if (eq.capacidadeBtu > 0) " ${eq.capacidadeBtu}" else ""
                                                                Text(
                                                                    text = "${eq.marca}$btuLabel".trim(),
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 13.5.sp,
                                                                    color = PmocSlateTextDark,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                            Text(
                                                                text = listOfNotNull(
                                                                    eq.tipo.takeIf { it.isNotBlank() },
                                                                    ambientName.takeIf { it.isNotBlank() }
                                                                ).joinToString(" • "),
                                                                fontSize = 11.5.sp,
                                                                color = PmocSlateTextMuted,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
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

                } else if (step == 2) {
                    // STEP 2: Individual Routines & Periodicities per Equipment
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(PmocIceBlueBg, MaterialTheme.colorScheme.surface)
                                        )
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FactCheck,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "ROTINAS POR EQUIPAMENTO",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.6.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${selectedClientEquips.size} ${if (selectedClientEquips.size == 1) "equipamento" else "equipamentos"} • Edite individualmente",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PmocSlateTextMuted
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        addRoutineTargetEquipId = expandedEquipId ?: selectedClientEquips.firstOrNull()?.id
                                        addRoutineApplyToAll = false
                                        newRoutineTitle = ""
                                        showAddRoutineDialog = true
                                    },
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("pmoc_open_add_routine_dialog"),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Criar rotina",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (selectedClientEquips.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = PmocSlateTrack,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, PmocSlateBorder)
                            ) {
                                Text(
                                    text = "Volte à Etapa 1 e selecione ao menos um equipamento para configurar suas rotinas.",
                                    fontSize = 13.sp,
                                    color = PmocSlateTextMuted,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(selectedClientEquips, key = { it.id }) { eq ->
                            val isExpanded = expandedEquipId == eq.id
                            val eqRoutines = routinesByEquipment.getOrPut(eq.id) {
                                PmocRotinasHelper.defaultRoutinesPairs(eq.tipo).toMutableStateList()
                            }
                            val ambientName = ambientesListState.value.firstOrNull { it.id == eq.ambienteId }?.nome ?: "Ambiente não informado"
                            val btuLabel = if (eq.capacidadeBtu > 0) " ${eq.capacidadeBtu} BTU" else ""
                            val stripeColor = if (isExpanded) MaterialTheme.colorScheme.primary else PmocSlateBorderStrong

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pmoc_step2_equip_card_${eq.id}"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else PmocSlateBorder
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .fillMaxHeight()
                                            .background(stripeColor)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    expandedEquipId = if (isExpanded) null else eq.id
                                                }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Surface(
                                                        color = if (isExpanded) MaterialTheme.colorScheme.primary else PmocIceBlueBg,
                                                        shape = RoundedCornerShape(7.dp)
                                                    ) {
                                                        Text(
                                                            text = eq.tag.ifBlank { "EQ" },
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = if (isExpanded) Color.White else MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = "${eq.marca}$btuLabel".trim().ifBlank { eq.modelo.ifBlank { "Equipamento" } },
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.5.sp,
                                                        color = PmocSlateTextDark,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                val routinesCountLabel = "${eqRoutines.size} ${if (eqRoutines.size == 1) "rotina" else "rotinas"}"
                                                Text(
                                                    text = listOfNotNull(
                                                        eq.tipo.takeIf { it.isNotBlank() },
                                                        ambientName.takeIf { it.isNotBlank() },
                                                        routinesCountLabel
                                                    ).joinToString(" • "),
                                                    fontSize = 11.5.sp,
                                                    color = PmocSlateTextMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Icon(
                                                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                contentDescription = if (isExpanded) "Recolher rotinas" else "Expandir rotinas",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .padding(start = 8.dp)
                                                    .size(22.dp)
                                            )
                                        }

                                        AnimatedVisibility(
                                            visible = isExpanded,
                                            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                                            exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                HorizontalDivider(color = PmocSlateTrack)

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "ROTINAS DESTE EQUIPAMENTO",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 0.6.sp,
                                                        color = PmocSlateTextMuted
                                                    )
                                                    Surface(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                addRoutineTargetEquipId = eq.id
                                                                addRoutineApplyToAll = false
                                                                newRoutineTitle = ""
                                                                showAddRoutineDialog = true
                                                            },
                                                        color = PmocIceBlueBg,
                                                        shape = RoundedCornerShape(8.dp),
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Add,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = "Criar rotina",
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    }
                                                }

                                                if (eqRoutines.isEmpty()) {
                                                    Surface(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        color = PmocSlateTrack,
                                                        shape = RoundedCornerShape(12.dp),
                                                        border = BorderStroke(1.dp, PmocSlateBorder)
                                                    ) {
                                                        Text(
                                                            text = "Nenhuma rotina cadastrada para este equipamento. Toque em \"Criar rotina\" para adicionar.",
                                                            fontSize = 12.sp,
                                                            color = PmocSlateTextMuted,
                                                            modifier = Modifier.padding(12.dp)
                                                        )
                                                    }
                                                } else {
                                                    eqRoutines.forEachIndexed { rIndex, routinePair ->
                                                        PmocRoutineItemCard(
                                                            title = routinePair.first,
                                                            periodicity = routinePair.second,
                                                            periodicities = periodicitiesList,
                                                            onPeriodicityChange = { newPeriod ->
                                                                eqRoutines[rIndex] = Pair(routinePair.first, newPeriod)
                                                            },
                                                            onRemove = {
                                                                eqRoutines.removeAt(rIndex)
                                                            }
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

                } else if (step == 3) {
                    // STEP 3: Procedimentos Operacionais + Procedimentos Emergenciais (unificados)
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(PmocIceBlueBg, MaterialTheme.colorScheme.surface)
                                        )
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "PROCEDIMENTOS OPERACIONAIS",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.6.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${opsList.size} instruções • Toque para editar",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PmocSlateTextMuted
                                        )
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            opsList.add(Pair("${opsList.size + 1}. Novo procedimento operacional", ""))
                                            expandedOpIndex = opsList.lastIndex
                                        },
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, PmocSlateBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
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
                        }
                    }

                    itemsIndexed(opsList) { index, item ->
                        PmocProcedureCard(
                            codeBadge = "OP ${index + 1}",
                            title = item.first,
                            description = item.second,
                            isEmergency = false,
                            isExpanded = expandedOpIndex == index,
                            onToggleExpand = {
                                expandedOpIndex = if (expandedOpIndex == index) null else index
                            },
                            onTitleChange = { newTitle ->
                                opsList[index] = Pair(newTitle, item.second)
                            },
                            onDescriptionChange = { newDesc ->
                                opsList[index] = Pair(item.first, newDesc)
                            },
                            onRemove = if (opsList.size > 1) {
                                {
                                    opsList.removeAt(index)
                                    if (expandedOpIndex == index) expandedOpIndex = null
                                }
                            } else null
                        )
                    }

                    // Seção Procedimentos Emergenciais (integrada na Etapa 3)
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, PmocDangerBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(PmocDangerBg, MaterialTheme.colorScheme.surface)
                                        )
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFFEF4444).copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WarningAmber,
                                            contentDescription = null,
                                            tint = PmocDangerText,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "PROCEDIMENTOS EMERGENCIAIS",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.6.sp,
                                            color = PmocDangerText
                                        )
                                        Text(
                                            text = "${emsList.size} protocolos • Toque para editar",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PmocSlateTextMuted
                                        )
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            emsList.add(Pair("E${emsList.size + 1}. Novo protocolo emergencial", ""))
                                            expandedEmIndex = emsList.lastIndex
                                        },
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, PmocSlateBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            tint = PmocDangerText,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Novo",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PmocDangerText
                                        )
                                    }
                                }
                            }
                        }
                    }

                    itemsIndexed(emsList) { index, item ->
                        PmocProcedureCard(
                            codeBadge = "E${index + 1}",
                            title = item.first,
                            description = item.second,
                            isEmergency = true,
                            isExpanded = expandedEmIndex == index,
                            onToggleExpand = {
                                expandedEmIndex = if (expandedEmIndex == index) null else index
                            },
                            onTitleChange = { newTitle ->
                                emsList[index] = Pair(newTitle, item.second)
                            },
                            onDescriptionChange = { newDesc ->
                                emsList[index] = Pair(item.first, newDesc)
                            },
                            onRemove = if (emsList.size > 1) {
                                {
                                    emsList.removeAt(index)
                                    if (expandedEmIndex == index) expandedEmIndex = null
                                }
                            } else null
                        )
                    }

                } else if (step == 4) {
                    // STEP 4: Responsabilidade Técnica (Nenhum / ART / TRT)
                    item {
                        PmocResponsabilidadeTecnicaContent(
                            responsabilidade = responsabilidadeTecnica,
                            onChange = { responsabilidadeTecnica = it },
                            tecnicoNome = selectedTecnico?.nome.orEmpty(),
                            tecnicoRegistroDefault = selectedTecnico?.creaCft.orEmpty(),
                            totalBtus = selectedClientEquips.sumOf { it.capacidadeBtu }
                        )
                    }

                } else if (step == 5) {
                    // STEP 5: Final Review & Digital Signatures (matching Orçamento Step 4)
                    val isBothSigned = sigTecbase64.isNotEmpty() && sigClibase64.isNotEmpty()

                    item {
                        val statusBg = if (isBothSigned) PmocEmeraldBg else PmocAmberBg
                        val statusText = if (isBothSigned) PmocEmeraldTextDark else PmocAmberText
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, PmocSlateBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(PmocIceBlueBg, PmocCanvasBg)
                                            )
                                        )
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = numeroPmoc,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 17.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Referência: $mesRef",
                                            fontSize = 12.sp,
                                            color = PmocSlateTextMuted,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    Surface(
                                        color = statusBg,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, statusText.copy(alpha = 0.25f))
                                    ) {
                                        Text(
                                            text = if (isBothSigned) "Assinado" else "Pendente",
                                            color = statusText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                HorizontalDivider(color = PmocSlateBorder)

                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    // Cliente
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "CLIENTE / CONTRATANTE",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                            letterSpacing = 0.7.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(PmocIceBlueBg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = selectedCliente?.nome ?: "Nenhum",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.5.sp,
                                                    color = PmocSlateTextDark
                                                )
                                                val address = selectedCliente?.endereco?.takeIf { it.isNotBlank() }
                                                if (address != null) {
                                                    Text(
                                                        text = address,
                                                        fontSize = 12.sp,
                                                        color = PmocSlateTextMuted
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = PmocSlateTrack)

                                    // Técnico
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "RESPONSÁVEL TÉCNICO",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                            letterSpacing = 0.7.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(PmocIceBlueBg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Engineering,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = selectedTecnico?.nome ?: "Nenhum",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    color = PmocSlateTextDark
                                                )
                                                val respSummary = PmocRotinasHelper.formatResponsabilidadeDisplay(responsabilidadeTecnica)
                                                val meta = listOfNotNull(
                                                    selectedTecnico?.creaCft?.takeIf { it.isNotBlank() }?.let { "CREA/CFT: $it" },
                                                    respSummary.takeIf { it.isNotBlank() }
                                                ).joinToString(" • ")
                                                if (meta.isNotBlank()) {
                                                    Text(
                                                        text = meta,
                                                        fontSize = 12.sp,
                                                        color = PmocSlateTextMuted
                                                    )
                                                }
                                                if (!responsabilidadeTecnica.isNenhum) {
                                                    val extraResp = listOfNotNull(
                                                        responsabilidadeTecnica.dataEmissao.trim().takeIf { it.isNotBlank() }?.let { "Emissão: $it" },
                                                        responsabilidadeTecnica.validade.trim().takeIf { it.isNotBlank() }?.let { "Validade: $it" }
                                                    ).joinToString(" • ")
                                                    if (extraResp.isNotBlank()) {
                                                        Text(
                                                            text = extraResp,
                                                            fontSize = 11.5.sp,
                                                            color = PmocSlateTextMuted
                                                        )
                                                    }
                                                } else {
                                                    Text(
                                                        text = "Responsabilidade Técnica: Nenhum (sem ART/TRT)",
                                                        fontSize = 11.5.sp,
                                                        color = PmocSlateTextMuted
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = PmocSlateTrack)

                                    // Resumo do Escopo
                                    val totalRoutinesAllEquips = selectedClientEquips.sumOf { eq ->
                                        routinesByEquipment[eq.id]?.size ?: PmocRotinasHelper.defaultRoutinesPairs(eq.tipo).size
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "ESCOPO DO PLANO",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                            letterSpacing = 0.7.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            PmocScopeMetricTile(
                                                label = "Equipamentos",
                                                value = "${selectedEquipmentsSet.value.size}",
                                                modifier = Modifier.weight(1f)
                                            )
                                            PmocScopeMetricTile(
                                                label = "Rotinas",
                                                value = "$totalRoutinesAllEquips",
                                                modifier = Modifier.weight(1f)
                                            )
                                            PmocScopeMetricTile(
                                                label = "Protocolos",
                                                value = "${opsList.size + emsList.size}",
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Digital Signatures Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, PmocSlateBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OrcamentoCardHeader(
                                    title = "Assinaturas Digitais",
                                    icon = Icons.Default.Draw
                                )

                                SignaturePad(
                                    labelText = "Assinatura do Responsável Técnico*",
                                    onSignatureCaptured = { sigTecbase64 = it }
                                )

                                HorizontalDivider(color = PmocSlateTrack)

                                SignaturePad(
                                    labelText = "Assinatura do Cliente Autorizado*",
                                    onSignatureCaptured = { sigClibase64 = it }
                                )
                            }
                        }
                    }
                }
            }

            val (summaryLabel, summaryValue) = when (step) {
                1 -> "Equipamentos selecionados" to "${selectedEquipmentsSet.value.size} de ${clientEquipments.size}"
                2 -> "" to ""
                3 -> "Procedimentos" to "${opsList.size} operac. • ${emsList.size} emerg."
                4 -> "" to ""
                else -> {
                    val signedCount = (if (sigTecbase64.isNotEmpty()) 1 else 0) + (if (sigClibase64.isNotEmpty()) 1 else 0)
                    "Assinaturas digitais" to "$signedCount de 2"
                }
            }

            PmocBottomBar(
                step = step,
                summaryLabel = summaryLabel,
                summaryValue = summaryValue,
                onBackOrCancel = {
                    focusManager.clearFocus()
                    if (step > 1) step-- else onBack()
                },
                onNextOrSave = {
                    if (step < 5) advanceStep() else generateAndSavePmoc()
                }
            )
        }
    }
}

@Composable
private fun PmocScopeMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = PmocIceBlueBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                fontWeight = FontWeight.Black,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = PmocSlateTextLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

