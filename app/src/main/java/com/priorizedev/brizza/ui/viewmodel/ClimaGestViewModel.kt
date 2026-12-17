package com.priorizedev.brizza.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.Tecnico
import com.priorizedev.brizza.data.model.OrdemServico
import com.priorizedev.brizza.data.model.PmocReport
import com.priorizedev.brizza.data.model.PmocEquipamento
import com.priorizedev.brizza.data.model.Laudo
import com.priorizedev.brizza.data.model.ServicoRealizado
import com.priorizedev.brizza.data.model.Orcamento
import com.priorizedev.brizza.data.model.AppConfig
import com.priorizedev.brizza.data.model.Usuario
import com.priorizedev.brizza.data.model.RelatorioErro
import com.priorizedev.brizza.data.model.UserActionLogEntry
import com.priorizedev.brizza.data.model.isManualPremium
import com.priorizedev.brizza.data.repository.AppRepository
import com.priorizedev.brizza.data.api.toUsuario
import com.priorizedev.brizza.data.api.SupabaseUsuario
import com.priorizedev.brizza.data.api.isManualPremium
import com.priorizedev.brizza.BuildConfig
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ClimaGestViewModel(private val repository: AppRepository, private val context: android.content.Context) : ViewModel() {

    private val sharedPrefs = context.getSharedPreferences("climagest_prefs", android.content.Context.MODE_PRIVATE)

    private fun getDeletedIdsFromPrefs(): Set<String> {
        return sharedPrefs.getStringSet("tracked_deleted_ids", emptySet()) ?: emptySet()
    }

    private fun addDeletedIdToPrefs(table: String, id: String) {
        val currentSet = getDeletedIdsFromPrefs().toMutableSet()
        currentSet.add("$table:$id")
        sharedPrefs.edit().putStringSet("tracked_deleted_ids", currentSet).apply()
    }

    private fun removeDeletedIdFromPrefs(entry: String) {
        val currentSet = getDeletedIdsFromPrefs().toMutableSet()
        if (currentSet.remove(entry)) {
            sharedPrefs.edit().putStringSet("tracked_deleted_ids", currentSet).apply()
        }
    }

    private suspend fun syncDeletedRecordsToSupabase() {
        val deletedEntries = getDeletedIdsFromPrefs()
        if (deletedEntries.isEmpty()) return
        val entriesToProcess = deletedEntries.toList()
        entriesToProcess.forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val table = parts[0]
                val id = parts[1]
                val success = try {
                    when (table) {
                        "clientes" -> com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteCliente(id)
                        "ambientes" -> com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteAmbiente(id)
                        "equipamentos" -> com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteEquipamento(id)
                        "tecnicos" -> com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteTecnico(id)
                        "ordens_servico" -> com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteOrdemServico(id)
                        "pmoc_reports" -> com.priorizedev.brizza.data.api.SupabaseSyncClient.deletePmocReport(id)
                        "pecas" -> com.priorizedev.brizza.data.api.SupabaseSyncClient.deletePeca(id)
                        "programas_preventivos" -> com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteProgramaPreventivo(id)
                        "marcas_equipamentos" -> com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteMarcaEquipamento(id)
                        "orcamentos" -> com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteOrcamento(id)
                        "servicos_realizados" -> com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteServicoRealizado(id)
                        "laudos_tecnicos" -> com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteLaudoTecnico(id)
                        else -> false
                    }
                } catch (e: Exception) {
                    android.util.Log.e("ClimaGestViewModel", "Erro ao deletar remoto de $table: $id: ${e.message}")
                    false
                }
                if (success) {
                    removeDeletedIdFromPrefs(entry)
                }
            }
        }
    }

    // Theme state: false = Claro, true = Escuro, null = Sistema
    private val _themeState = MutableStateFlow<Boolean?>(null)
    val themeState: StateFlow<Boolean?> = _themeState.asStateFlow()

    // Aviso e pré-preenchimento de e-mail quando sessão antiga sem JWT exige novo login
    private val _reloginNoticeMessage = MutableStateFlow<String?>(null)
    val reloginNoticeMessage: StateFlow<String?> = _reloginNoticeMessage.asStateFlow()

    private val _prefillLoginEmail = MutableStateFlow("")
    val prefillLoginEmail: StateFlow<String> = _prefillLoginEmail.asStateFlow()

    fun clearReloginNotice() {
        _reloginNoticeMessage.value = null
    }

    private fun handleMissingOrExpiredJwtSession(emailToPrefill: String = _userEmail.value) {
        val cleanEmail = emailToPrefill.trim()
        if (cleanEmail.isNotBlank()) {
            _prefillLoginEmail.value = cleanEmail
        }
        _reloginNoticeMessage.value = "Sua sessão de segurança expirou. Faça login novamente para continuar sincronizando seus dados na nuvem."
        com.priorizedev.brizza.data.api.SupabaseSyncClient.clearAuthSession()
        sharedPrefs.edit().remove("logged_in_email").apply()
        _isLoggedIn.value = false
    }

    private fun loadSavedThemeMode(): Boolean? {
        return when (sharedPrefs.getString("theme_mode", null)) {
            "light" -> false
            "dark" -> true
            "system" -> null
            else -> null
        }
    }

    fun updateTheme(isDark: Boolean?) {
        _themeState.value = isDark
        val modeValue = when (isDark) {
            false -> "light"
            true -> "dark"
            null -> "system"
        }
        sharedPrefs.edit()
            .putString("theme_mode", modeValue)
            .putBoolean("is_dark_theme", isDark ?: false)
            .apply()

        val currentEmail = _userEmail.value.ifBlank {
            sharedPrefs.getString("logged_in_email", null).orEmpty()
        }.trim()

        if (currentEmail.isNotBlank()) {
            val darkModeBool = isDark ?: false
            viewModelScope.launch {
                try {
                    // 1. Atualiza Room localmente
                    val user = repository.getUsuarioByEmail(currentEmail)
                    if (user != null) {
                        val updatedUser = user.copy(isDarkMode = darkModeBool)
                        repository.insertUsuario(updatedUser)
                    }

                    // 2. Atualiza imediatamente a coluna is_dark_mode no Supabase via PATCH direto (sem sobrescrever plano)
                    com.priorizedev.brizza.data.api.SupabaseSyncClient.updateUsuarioTheme(currentEmail, darkModeBool)
                } catch (e: Exception) {
                    android.util.Log.e("ClimaGestViewModel", "Erro ao salvar tema no usuário/Supabase: ${e.message}", e)
                }
            }
        }
    }

    // User Profile state
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _premiumAtivo = MutableStateFlow(false)
    val premiumAtivo: StateFlow<Boolean> = _premiumAtivo.asStateFlow()

    private val _jaFoiPremium = MutableStateFlow(false)
    val jaFoiPremium: StateFlow<Boolean> = _jaFoiPremium.asStateFlow()

    private val _historicoAssinaturas = MutableStateFlow<List<com.priorizedev.brizza.data.model.HistoricoAssinatura>>(emptyList())
    val historicoAssinaturas: StateFlow<List<com.priorizedev.brizza.data.model.HistoricoAssinatura>> = _historicoAssinaturas.asStateFlow()

    private val _isLoadingHistoricoAssinaturas = MutableStateFlow(false)
    val isLoadingHistoricoAssinaturas: StateFlow<Boolean> = _isLoadingHistoricoAssinaturas.asStateFlow()

    private val _userPlan = MutableStateFlow("FREE")
    val userPlan: StateFlow<String> = _userPlan.asStateFlow()

    private val _syncState = MutableStateFlow("Pendente")
    val syncState: StateFlow<String> = _syncState.asStateFlow()

    private val _lastSyncError = MutableStateFlow<String?>(null)
    val lastSyncError: StateFlow<String?> = _lastSyncError.asStateFlow()

    fun clearSyncError() {
        _lastSyncError.value = null
    }

    // Histórico rolante das últimas 30 ações/eventos do usuário no aplicativo para diagnóstico de erros
    private val MAX_ACTION_LOGS = 30
    private val _userActionLogs = MutableStateFlow<List<UserActionLogEntry>>(emptyList())
    val userActionLogs: StateFlow<List<UserActionLogEntry>> = _userActionLogs.asStateFlow()

    private fun loadPersistedActionLogs(): List<UserActionLogEntry> {
        val raw = sharedPrefs.getString("user_action_logs_json", null) ?: return emptyList()
        return try {
            val arr = org.json.JSONArray(raw)
            val list = mutableListOf<UserActionLogEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    UserActionLogEntry(
                        timestamp = obj.optString("timestamp", ""),
                        acao = obj.optString("acao", ""),
                        detalhes = obj.optString("detalhes", ""),
                        isErro = obj.optBoolean("is_erro", false)
                    )
                )
            }
            list.take(MAX_ACTION_LOGS)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private val recentAutoErrorTimes = java.util.concurrent.ConcurrentHashMap<String, Long>()

    private fun inferErrorCategory(acao: String): String {
        val lower = acao.lowercase()
        return when {
            lower.contains("sincroniz") || lower.contains("download") || lower.contains("supabase") -> "Sincronização"
            lower.contains("upload") || lower.contains("foto") -> "Upload de Mídia"
            lower.contains("stripe") || lower.contains("assinatura") -> "Assinatura / Pagamento"
            lower.contains("login") || lower.contains("senha") || lower.contains("cadastr") -> "Autenticação"
            lower.contains("crash") || lower.contains("fatal") -> "Crash do Aplicativo"
            else -> "Erro do Aplicativo"
        }
    }

    fun registrarLogAcao(acao: String, detalhes: String = "", isErro: Boolean = false) {
        try {
            val sdf = java.text.SimpleDateFormat("dd/MM HH:mm:ss", java.util.Locale.getDefault())
            val entry = UserActionLogEntry(
                timestamp = sdf.format(java.util.Date()),
                acao = acao,
                detalhes = detalhes,
                isErro = isErro
            )
            val updated = (listOf(entry) + _userActionLogs.value).take(MAX_ACTION_LOGS)
            _userActionLogs.value = updated

            val arr = org.json.JSONArray()
            updated.forEach { item ->
                val obj = org.json.JSONObject()
                obj.put("timestamp", item.timestamp)
                obj.put("acao", item.acao)
                obj.put("detalhes", item.detalhes)
                obj.put("is_erro", item.isErro)
                arr.put(obj)
            }
            sharedPrefs.edit().putString("user_action_logs_json", arr.toString()).apply()

            if (isErro) {
                val isNonBugEvent = acao.startsWith("Bloqueio Plano FREE", ignoreCase = true) ||
                    acao.startsWith("Limite do plano FREE", ignoreCase = true) ||
                    acao.equals("Reporte salvo localmente", ignoreCase = true) ||
                    acao.startsWith("Bloqueio OS", ignoreCase = true)
                if (!isNonBugEvent) {
                    reportarErroAutomatico(
                        categoria = inferErrorCategory(acao),
                        titulo = acao,
                        descricao = detalhes.ifBlank { acao }
                    )
                }
            }
        } catch (_: Exception) {}
    }

    // Central de Versões e Manutenção (app_config)
    private val _appConfig = MutableStateFlow<AppConfig?>(null)
    val appConfig: StateFlow<AppConfig?> = _appConfig.asStateFlow()

    private val _isMaintenanceActive = MutableStateFlow(false)
    val isMaintenanceActive: StateFlow<Boolean> = _isMaintenanceActive.asStateFlow()

    private val _isUpdateDialogVisible = MutableStateFlow(false)
    val isUpdateDialogVisible: StateFlow<Boolean> = _isUpdateDialogVisible.asStateFlow()

    private val _isCheckingVersionOrMaintenance = MutableStateFlow(false)
    val isCheckingVersionOrMaintenance: StateFlow<Boolean> = _isCheckingVersionOrMaintenance.asStateFlow()

    private var _hasCheckedStartupConfig = false

    fun dismissUpdateDialog() {
        _isUpdateDialogVisible.value = false
    }

    private fun isNetworkAvailable(): Boolean {
        return try {
            val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (e: Exception) {
            false
        }
    }

    private fun isNewerVersion(installed: String, server: String): Boolean {
        try {
            val cleanInst = installed.replace(Regex("[^0-9.]"), "").trim()
            val cleanServ = server.replace(Regex("[^0-9.]"), "").trim()
            if (cleanInst.isEmpty() || cleanServ.isEmpty() || cleanInst == cleanServ) return false

            val instParts = cleanInst.split(".").map { it.toIntOrNull() ?: 0 }
            val servParts = cleanServ.split(".").map { it.toIntOrNull() ?: 0 }

            val maxLen = maxOf(instParts.size, servParts.size)
            for (i in 0 until maxLen) {
                val pInst = instParts.getOrElse(i) { 0 }
                val pServ = servParts.getOrElse(i) { 0 }
                if (pServ > pInst) return true
                if (pServ < pInst) return false
            }
            return false
        } catch (e: Exception) {
            return false
        }
    }

    /**
     * Executa a checagem apenas na abertura do aplicativo.
     * Não reexecuta quando o usuário navega ou volta à tela inicial.
     */
    fun checkAppVersionAndMaintenance(force: Boolean = false) {
        if (_hasCheckedStartupConfig && !force) return
        _hasCheckedStartupConfig = true

        viewModelScope.launch {
            _isCheckingVersionOrMaintenance.value = true
            try {
                if (!isNetworkAvailable()) {
                    android.util.Log.d("ClimaGestViewModel", "Sem internet ao abrir o app. Checagem de versão adiada.")
                    _isCheckingVersionOrMaintenance.value = false
                    return@launch
                }

                val config = com.priorizedev.brizza.data.api.SupabaseSyncClient.fetchAppConfig()
                if (config != null) {
                    _appConfig.value = config

                    // 1. Verificar Manutenção
                    if (config.maintenanceEnabled) {
                        _isMaintenanceActive.value = true
                        _isUpdateDialogVisible.value = false
                    } else {
                        _isMaintenanceActive.value = false

                        // 2. Verificar se versão do servidor é maior que a versão instalada
                        val currentVersion = BuildConfig.VERSION_NAME
                        if (isNewerVersion(currentVersion, config.latestVersion)) {
                            _isUpdateDialogVisible.value = true
                        } else {
                            _isUpdateDialogVisible.value = false
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("ClimaGestViewModel", "Aviso ao verificar versão/manutenção: ${e.message}")
            } finally {
                _isCheckingVersionOrMaintenance.value = false
            }
        }
    }

    private val _shouldOpenNewOrderFlow = MutableStateFlow(false)
    val shouldOpenNewOrderFlow: StateFlow<Boolean> = _shouldOpenNewOrderFlow.asStateFlow()

    private val _preselectedEquipamentoForNewOrder = MutableStateFlow<com.priorizedev.brizza.data.model.Equipamento?>(null)
    val preselectedEquipamentoForNewOrder: StateFlow<com.priorizedev.brizza.data.model.Equipamento?> = _preselectedEquipamentoForNewOrder.asStateFlow()

    fun requestNewOrderFlow(equipamento: com.priorizedev.brizza.data.model.Equipamento?) {
        _preselectedEquipamentoForNewOrder.value = equipamento
        _shouldOpenNewOrderFlow.value = true
    }

    fun clearNewOrderFlow() {
        _shouldOpenNewOrderFlow.value = false
        _preselectedEquipamentoForNewOrder.value = null
    }

    private val _deepLinkEquipamentoId = MutableStateFlow<String?>(null)
    val deepLinkEquipamentoId: StateFlow<String?> = _deepLinkEquipamentoId.asStateFlow()

    fun setDeepLinkEquipamentoId(id: String?) {
        _deepLinkEquipamentoId.value = id
    }

    fun clearDeepLinkEquipamentoId() {
        _deepLinkEquipamentoId.value = null
    }

    private val _resetPasswordToken = MutableStateFlow<String?>(null)
    val resetPasswordToken: StateFlow<String?> = _resetPasswordToken.asStateFlow()

    private val _resetPasswordEmail = MutableStateFlow<String?>(null)
    val resetPasswordEmail: StateFlow<String?> = _resetPasswordEmail.asStateFlow()

    private val _pendingDeepLinkNavigation = MutableStateFlow<String?>(null)
    val pendingDeepLinkNavigation: StateFlow<String?> = _pendingDeepLinkNavigation.asStateFlow()

    private val _navigationEvents = kotlinx.coroutines.flow.MutableSharedFlow<String>(replay = 0, extraBufferCapacity = 5)
    val navigationEvents: kotlinx.coroutines.flow.SharedFlow<String> = _navigationEvents.asSharedFlow()

    fun setResetPasswordData(token: String?, email: String? = null) {
        _resetPasswordToken.value = token
        val emailToUse = if (!email.isNullOrBlank()) {
            email
        } else {
            _resetPasswordEmail.value ?: sharedPrefs.getString("pending_reset_email", null)
        }
        if (!emailToUse.isNullOrBlank()) {
            _resetPasswordEmail.value = emailToUse
            sharedPrefs.edit().putString("pending_reset_email", emailToUse).apply()
        }
    }

    fun setResetPasswordToken(token: String?) {
        _resetPasswordToken.value = token
    }

    fun clearResetPasswordToken() {
        _resetPasswordToken.value = null
        _resetPasswordEmail.value = null
        sharedPrefs.edit().remove("pending_reset_email").apply()
    }

    fun setPendingDeepLinkNavigation(route: String?) {
        _pendingDeepLinkNavigation.value = route
        if (!route.isNullOrBlank()) {
            _navigationEvents.tryEmit(route)
        }
    }

    fun clearPendingDeepLinkNavigation() {
        _pendingDeepLinkNavigation.value = null
    }

    private val _userName = MutableStateFlow("")
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _userEmail = MutableStateFlow("")
    val userEmail: StateFlow<String> = _userEmail.asStateFlow()

    private val _userId = MutableStateFlow("")
    val userId: StateFlow<String> = _userId.asStateFlow()

    private val _dataRegistro = MutableStateFlow("")
    val dataRegistro: StateFlow<String> = _dataRegistro.asStateFlow()

    private val _ultimoAcesso = MutableStateFlow<String?>(null)
    val ultimoAcesso: StateFlow<String?> = _ultimoAcesso.asStateFlow()

    private val _userSignature = MutableStateFlow<String>("")
    val userSignature: StateFlow<String> = _userSignature.asStateFlow()

    private val _userAccountType = MutableStateFlow(sharedPrefs.getString("user_account_type", "TECNICO") ?: "TECNICO")
    val userAccountType: StateFlow<String> = _userAccountType.asStateFlow()

    private val _configPlano = MutableStateFlow<com.priorizedev.brizza.data.model.ConfigPlano?>(null)
    val configPlano: StateFlow<com.priorizedev.brizza.data.model.ConfigPlano?> = _configPlano.asStateFlow()

    private val _customerId = MutableStateFlow<String?>(null)
    val customerId: StateFlow<String?> = _customerId.asStateFlow()

    private val _stripeSubscriptionId = MutableStateFlow<String?>(null)
    val stripeSubscriptionId: StateFlow<String?> = _stripeSubscriptionId.asStateFlow()

    private val _faturamentoData = MutableStateFlow<String?>(null)
    val faturamentoData: StateFlow<String?> = _faturamentoData.asStateFlow()

    private val _cartaoFinal = MutableStateFlow<String?>(null)
    val cartaoFinal: StateFlow<String?> = _cartaoFinal.asStateFlow()

    private val _cartaoBandeira = MutableStateFlow<String?>(null)
    val cartaoBandeira: StateFlow<String?> = _cartaoBandeira.asStateFlow()

    private val _metodoPagamento = MutableStateFlow<String?>(null)
    val metodoPagamento: StateFlow<String?> = _metodoPagamento.asStateFlow()

    private val _renovacaoAtiva = MutableStateFlow(true)
    val renovacaoAtiva: StateFlow<Boolean> = _renovacaoAtiva.asStateFlow()

    fun carregarConfigPlano() {
        viewModelScope.launch {
            try {
                val config = com.priorizedev.brizza.data.api.SupabaseSyncClient.fetchConfigPlanos()
                if (config != null) {
                    _configPlano.value = config
                    android.util.Log.i("ClimaGestViewModel", "Configurações de planos carregadas com sucesso: $config")
                }
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha ao carregar configurações de planos", e)
                reportarErroAutomatico(
                    categoria = "Configuração / API",
                    titulo = "Falha ao carregar configurações de planos",
                    descricao = e.localizedMessage ?: e.message ?: "Exceção desconhecida"
                )
            }
        }
    }

    // Company Settings
    private val _companyName = MutableStateFlow(sharedPrefs.getString("company_name", "Ar Control Climatização") ?: "Ar Control Climatização")
    val companyName: StateFlow<String> = _companyName.asStateFlow()

    private val _companyCnpj = MutableStateFlow(sharedPrefs.getString("company_cnpj", "") ?: "")
    val companyCnpj: StateFlow<String> = _companyCnpj.asStateFlow()

    private val _companyPhone = MutableStateFlow(sharedPrefs.getString("company_phone", "") ?: "")
    val companyPhone: StateFlow<String> = _companyPhone.asStateFlow()

    private val _companyEmail = MutableStateFlow(sharedPrefs.getString("company_email", "") ?: "")
    val companyEmail: StateFlow<String> = _companyEmail.asStateFlow()

    private val _companySlogan = MutableStateFlow(sharedPrefs.getString("company_slogan", "") ?: "")
    val companySlogan: StateFlow<String> = _companySlogan.asStateFlow()

    private val _companyCidade = MutableStateFlow(sharedPrefs.getString("company_cidade", "") ?: "")
    val companyCidade: StateFlow<String> = _companyCidade.asStateFlow()

    private val _companyUf = MutableStateFlow(sharedPrefs.getString("company_uf", "") ?: "")
    val companyUf: StateFlow<String> = _companyUf.asStateFlow()

    private val _companyColor = MutableStateFlow(sharedPrefs.getString("company_color", "#0284C7") ?: "#0284C7")
    val companyColor: StateFlow<String> = _companyColor.asStateFlow()

    private val _companyLogoUrl = MutableStateFlow(sharedPrefs.getString("company_logo_url", "") ?: "")
    val companyLogoUrl: StateFlow<String> = _companyLogoUrl.asStateFlow()

    private val _companyLogoLocalPath = MutableStateFlow(sharedPrefs.getString("company_logo_local_path", "") ?: "")
    val companyLogoLocalPath: StateFlow<String> = _companyLogoLocalPath.asStateFlow()

    private val _companyBudgetTitle = MutableStateFlow(
        sharedPrefs.getString("company_budget_title", "")?.trim().orEmpty()
            .ifBlank { com.priorizedev.brizza.data.model.DEFAULT_ORCAMENTO_DOCUMENT_TITLE }
    )
    val companyBudgetTitle: StateFlow<String> = _companyBudgetTitle.asStateFlow()

    private val _isUploadingLogo = MutableStateFlow(false)
    val isUploadingLogo: StateFlow<Boolean> = _isUploadingLogo.asStateFlow()

    // Onboarding Primeiros Passos (exibido somente na primeira vez após criar conta)
    private val _showPrimeirosPassosModal = MutableStateFlow(false)
    val showPrimeirosPassosModal: StateFlow<Boolean> = _showPrimeirosPassosModal.asStateFlow()

    private val _pendingOpenAddCliente = MutableStateFlow(false)
    val pendingOpenAddCliente: StateFlow<Boolean> = _pendingOpenAddCliente.asStateFlow()

    fun triggerPrimeirosPassosModal() {
        _showPrimeirosPassosModal.value = true
    }

    fun dismissPrimeirosPassosModal() {
        _showPrimeirosPassosModal.value = false
        val emailKey = _userEmail.value.ifBlank { "default" }
        sharedPrefs.edit()
            .putBoolean("has_seen_primeiros_passos_$emailKey", true)
            .apply()
    }

    fun requestOpenAddCliente() {
        _pendingOpenAddCliente.value = true
    }

    fun consumePendingOpenAddCliente() {
        _pendingOpenAddCliente.value = false
    }

    private val _isTableView = MutableStateFlow(sharedPrefs.getBoolean("is_table_view_os", false))
    val isTableView: StateFlow<Boolean> = _isTableView.asStateFlow()

    fun setTableView(isTable: Boolean) {
        _isTableView.value = isTable
        sharedPrefs.edit().putBoolean("is_table_view_os", isTable).apply()
    }

    fun updateCompanySettings(
        name: String,
        cnpj: String,
        phone: String,
        email: String,
        slogan: String = _companySlogan.value,
        corPadrao: String = _companyColor.value,
        cidade: String = _companyCidade.value,
        uf: String = _companyUf.value,
        tituloOrcamento: String = _companyBudgetTitle.value
    ) {
        val normalizedTitle = tituloOrcamento.trim()
            .ifBlank { com.priorizedev.brizza.data.model.DEFAULT_ORCAMENTO_DOCUMENT_TITLE }
        _companyName.value = name
        _companyCnpj.value = cnpj
        _companyPhone.value = phone
        _companyEmail.value = email
        _companySlogan.value = slogan
        _companyColor.value = corPadrao
        _companyCidade.value = cidade
        _companyUf.value = uf
        _companyBudgetTitle.value = normalizedTitle

        sharedPrefs.edit()
            .putString("company_name", name)
            .putString("company_cnpj", cnpj)
            .putString("company_phone", phone)
            .putString("company_email", email)
            .putString("company_slogan", slogan)
            .putString("company_color", corPadrao)
            .putString("company_cidade", cidade)
            .putString("company_uf", uf)
            .putString("company_budget_title", normalizedTitle)
            .apply()

        // Sincronizar na nuvem (Supabase tabela 'empresas') apenas se for conta de TÉCNICO
        if (!_userAccountType.value.equals("CLIENTE", ignoreCase = true) && _userEmail.value.isNotBlank()) {
            viewModelScope.launch {
                try {
                    val emp = com.priorizedev.brizza.data.model.Empresa(
                        id = _userEmail.value,
                        nome = name,
                        cnpj = cnpj,
                        telefone = phone,
                        email = email,
                        slogan = slogan,
                        cidade = cidade,
                        uf = uf,
                        usuarioEmail = _userEmail.value,
                        corPadrao = corPadrao,
                        logoUrl = _companyLogoUrl.value,
                        tituloOrcamento = normalizedTitle
                    )
                    com.priorizedev.brizza.data.api.SupabaseSyncClient.syncEmpresa(emp)
                } catch (e: Exception) {
                    android.util.Log.e("ClimaGestViewModel", "Erro ao sincronizar empresa no Supabase", e)
                    reportarErroAutomatico(
                        categoria = "Sincronização",
                        titulo = "Erro ao sincronizar dados da empresa",
                        descricao = e.localizedMessage ?: e.message ?: "Falha de comunicação com Supabase"
                    )
                }
            }
        }
    }

    fun updateCompanyBudgetTitle(title: String) {
        val normalized = title.trim()
            .ifBlank { com.priorizedev.brizza.data.model.DEFAULT_ORCAMENTO_DOCUMENT_TITLE }
        _companyBudgetTitle.value = normalized
        sharedPrefs.edit()
            .putString("company_budget_title", normalized)
            .apply()

        if (!_userAccountType.value.equals("CLIENTE", ignoreCase = true) && _userEmail.value.isNotBlank()) {
            viewModelScope.launch {
                try {
                    val emp = com.priorizedev.brizza.data.model.Empresa(
                        id = _userEmail.value,
                        nome = _companyName.value,
                        cnpj = _companyCnpj.value,
                        telefone = _companyPhone.value,
                        email = _companyEmail.value,
                        slogan = _companySlogan.value,
                        cidade = _companyCidade.value,
                        uf = _companyUf.value,
                        usuarioEmail = _userEmail.value,
                        corPadrao = _companyColor.value,
                        logoUrl = _companyLogoUrl.value,
                        tituloOrcamento = normalized
                    )
                    com.priorizedev.brizza.data.api.SupabaseSyncClient.syncEmpresa(emp)
                } catch (e: Exception) {
                    android.util.Log.e("ClimaGestViewModel", "Erro ao sincronizar título do orçamento no Supabase", e)
                }
            }
        }
    }

    private fun getCompanyLogoCacheFile(email: String = _userEmail.value): java.io.File {
        val safeKey = email.trim()
            .lowercase(java.util.Locale.ROOT)
            .replace(Regex("[^a-z0-9]"), "_")
            .ifBlank { "default" }
        val dir = java.io.File(context.filesDir, "company_logos")
        if (!dir.exists()) dir.mkdirs()
        return java.io.File(dir, "logo_$safeKey.png")
    }

    private suspend fun cacheRemoteCompanyLogoIfNeeded(remoteLogoUrl: String) {
        val cleanRemote = remoteLogoUrl.trim()
        if (cleanRemote.isBlank()) {
            _companyLogoUrl.value = ""
            _companyLogoLocalPath.value = ""
            sharedPrefs.edit()
                .remove("company_logo_url")
                .remove("company_logo_local_path")
                .apply()
            return
        }
        val prevUrl = _companyLogoUrl.value
        _companyLogoUrl.value = cleanRemote
        sharedPrefs.edit().putString("company_logo_url", cleanRemote).apply()

        val destFile = getCompanyLogoCacheFile()
        if (prevUrl != cleanRemote || !destFile.exists() || destFile.length() == 0L) {
            val ok = com.priorizedev.brizza.data.api.SupabaseSyncClient.downloadCompanyLogoToLocalFile(cleanRemote, destFile)
            if (ok && destFile.exists()) {
                _companyLogoLocalPath.value = destFile.absolutePath
                sharedPrefs.edit().putString("company_logo_local_path", destFile.absolutePath).apply()
            }
        } else {
            if (_companyLogoLocalPath.value != destFile.absolutePath) {
                _companyLogoLocalPath.value = destFile.absolutePath
                sharedPrefs.edit().putString("company_logo_local_path", destFile.absolutePath).apply()
            }
        }
    }

    fun salvarLogoEmpresa(
        editedBitmap: android.graphics.Bitmap,
        onResult: (Boolean, String) -> Unit
    ) {
        if (_isUploadingLogo.value) return
        _isUploadingLogo.value = true
        viewModelScope.launch {
            try {
                val email = _userEmail.value.ifBlank { _companyEmail.value }
                val destFile = getCompanyLogoCacheFile(email)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    java.io.FileOutputStream(destFile).use { out ->
                        editedBitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                    }
                }
                val localPath = destFile.absolutePath
                _companyLogoLocalPath.value = localPath
                sharedPrefs.edit()
                    .putString("company_logo_local_path", localPath)
                    .putBoolean("pending_company_logo_upload", true)
                    .apply()

                if (_userAccountType.value.equals("CLIENTE", ignoreCase = true) || _userEmail.value.isBlank()) {
                    _isUploadingLogo.value = false
                    onResult(true, "Logo salva localmente!")
                    return@launch
                }

                val uploadedUrl = com.priorizedev.brizza.data.api.SupabaseSyncClient.uploadCompanyLogo(
                    bitmap = editedBitmap,
                    userName = _userName.value.ifBlank { _companyName.value },
                    userId = _userId.value,
                    userEmail = _userEmail.value
                )

                if (!uploadedUrl.isNullOrBlank()) {
                    _companyLogoUrl.value = uploadedUrl
                    sharedPrefs.edit()
                        .putString("company_logo_url", uploadedUrl)
                        .putBoolean("pending_company_logo_upload", false)
                        .apply()

                    val emp = com.priorizedev.brizza.data.model.Empresa(
                        id = _userEmail.value,
                        nome = _companyName.value,
                        cnpj = _companyCnpj.value,
                        telefone = _companyPhone.value,
                        email = _companyEmail.value,
                        slogan = _companySlogan.value,
                        cidade = _companyCidade.value,
                        uf = _companyUf.value,
                        usuarioEmail = _userEmail.value,
                        corPadrao = _companyColor.value,
                        logoUrl = uploadedUrl,
                        tituloOrcamento = _companyBudgetTitle.value
                    )
                    val synced = com.priorizedev.brizza.data.api.SupabaseSyncClient.syncEmpresa(emp)
                    registrarLogAcao("Logo da empresa atualizada", "Bucket logos • Sync tabela empresas: $synced")
                    _isUploadingLogo.value = false
                    onResult(true, if (synced) "Logo salva e sincronizada na nuvem!" else "Logo salva no armazenamento, aguardando sincronização da empresa.")
                } else {
                    _isUploadingLogo.value = false
                    onResult(false, "Logo salva localmente. Conecte-se à internet para enviar ao servidor.")
                }
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Erro ao salvar logo da empresa: ${e.message}", e)
                _isUploadingLogo.value = false
                onResult(false, "Erro ao processar logo: ${e.localizedMessage ?: "falha inesperada"}")
            }
        }
    }

    fun removerLogoEmpresa(onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val prevUrl = _companyLogoUrl.value
            val prevLocal = _companyLogoLocalPath.value
            _companyLogoUrl.value = ""
            _companyLogoLocalPath.value = ""
            sharedPrefs.edit()
                .remove("company_logo_url")
                .remove("company_logo_local_path")
                .putBoolean("pending_company_logo_upload", false)
                .apply()

            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    if (prevLocal.isNotBlank()) {
                        java.io.File(prevLocal).delete()
                    }
                    getCompanyLogoCacheFile().delete()
                } catch (_: Exception) {}
            }

            if (!_userAccountType.value.equals("CLIENTE", ignoreCase = true) && _userEmail.value.isNotBlank()) {
                try {
                    if (prevUrl.isNotBlank()) {
                        com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteCompanyLogoFromStorage(
                            logoUrl = prevUrl,
                            userName = _userName.value.ifBlank { _companyName.value },
                            userId = _userId.value,
                            userEmail = _userEmail.value
                        )
                    }
                    val emp = com.priorizedev.brizza.data.model.Empresa(
                        id = _userEmail.value,
                        nome = _companyName.value,
                        cnpj = _companyCnpj.value,
                        telefone = _companyPhone.value,
                        email = _companyEmail.value,
                        slogan = _companySlogan.value,
                        cidade = _companyCidade.value,
                        uf = _companyUf.value,
                        usuarioEmail = _userEmail.value,
                        corPadrao = _companyColor.value,
                        logoUrl = "",
                        tituloOrcamento = _companyBudgetTitle.value
                    )
                    com.priorizedev.brizza.data.api.SupabaseSyncClient.syncEmpresa(emp)
                    registrarLogAcao("Logo da empresa removida", "Logo excluída da empresa")
                    onResult(true, "Logo removida com sucesso!")
                } catch (e: Exception) {
                    onResult(false, "Logo removida localmente, erro ao atualizar nuvem.")
                }
            } else {
                onResult(true, "Logo removida com sucesso!")
            }
        }
    }

    fun registrarAcesso() {
        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", java.util.Locale.getDefault())
        val currentAccessStr = sdf.format(java.util.Date())
        _ultimoAcesso.value = currentAccessStr
        sharedPrefs.edit().putString("last_access_time", currentAccessStr).apply()
        
        // Se estiver logado, atualiza o campo 'ultimoAcesso' no banco local e remoto
        val email = _userEmail.value
        if (email.isNotBlank()) {
            viewModelScope.launch {
                try {
                    val user = repository.getUsuarioByEmail(email)
                    if (user != null) {
                        val updatedUser = user.copy(ultimoAcesso = currentAccessStr)
                        repository.insertUsuario(updatedUser)
                    }
                    com.priorizedev.brizza.data.api.SupabaseSyncClient.updateUsuarioUltimoAcesso(email, currentAccessStr)
                } catch (e: Exception) {
                    android.util.Log.e("ClimaGestViewModel", "Erro ao registrar acesso no banco de dados", e)
                }
            }
        }
    }

    init {
        _userActionLogs.value = loadPersistedActionLogs()
        registrarLogAcao("Sessão iniciada", "App aberto (v${BuildConfig.VERSION_NAME})")

        // Carrega configurações de planos do Supabase
        carregarConfigPlano()

        // Carrega e atualiza o histórico do último acesso ao app (mesmo sem estar logado)
        val lastAccess = sharedPrefs.getString("last_access_time", null)
        _ultimoAcesso.value = lastAccess

        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", java.util.Locale.getDefault())
        val currentAccessStr = sdf.format(java.util.Date())
        sharedPrefs.edit().putString("last_access_time", currentAccessStr).apply()

        // Inicializa logs de atualização buscando do Supabase (com fallback local) e envia eventual crash pendente da sessão anterior
        viewModelScope.launch {
            val remoteLogs = try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.fetchAndSyncLogsVersao(repository.database)
            } catch (_: Exception) {
                emptyList()
            }
            if (remoteLogs.isEmpty()) {
                seedDefaultLogsIfNeeded()
            }
            val pendingCrashRaw = sharedPrefs.getString("pending_auto_crash_json", null)
            if (!pendingCrashRaw.isNullOrBlank()) {
                sharedPrefs.edit().remove("pending_auto_crash_json").apply()
                try {
                    val obj = org.json.JSONObject(pendingCrashRaw)
                    reportarErroAutomatico(
                        categoria = obj.optString("categoria", "Crash do Aplicativo"),
                        titulo = obj.optString("titulo", "Erro fatal no aplicativo"),
                        descricao = obj.optString("descricao", pendingCrashRaw)
                    )
                } catch (_: Exception) {}
            }
        }

        // 1. Restaura a preferência de tema salva (Claro, Escuro ou Sistema)
        _themeState.value = loadSavedThemeMode()

        com.priorizedev.brizza.data.api.SupabaseSyncClient.onAuthSessionRequired = {
            viewModelScope.launch {
                if (_isLoggedIn.value) {
                    handleMissingOrExpiredJwtSession(_userEmail.value)
                }
            }
        }

        // 2. Verifica se é a primeira abertura após instalação/atualização (via diretório sem backup automático)
        val firstOpenMarker = java.io.File(context.noBackupFilesDir, "brizza_first_open_v1_15.marker")
        val isFirstLaunchAfterInstall = !firstOpenMarker.exists()
        if (isFirstLaunchAfterInstall) {
            try {
                firstOpenMarker.createNewFile()
            } catch (_: Exception) {}
            sharedPrefs.edit()
                .remove("logged_in_email")
                .remove("pending_reset_email")
                .remove("last_access_time")
                .commit()
            _isLoggedIn.value = false
            viewModelScope.launch {
                try {
                    repository.deleteAllUsuarios()
                } catch (_: Exception) {}
            }
        } else {
            // Login automático somente se já abriu o app antes e o usuário manteve sessão ativa (não saiu)
            val savedEmail = sharedPrefs.getString("logged_in_email", null)
            if (!savedEmail.isNullOrBlank()) {
                viewModelScope.launch {
                    try {
                        val user = repository.getUsuarioByEmail(savedEmail)
                        if (user != null) {
                            val jwtStatus = com.priorizedev.brizza.data.api.SupabaseSyncClient.checkUserJwtSession()
                            if (jwtStatus == com.priorizedev.brizza.data.api.SupabaseSyncClient.JwtSessionStatus.MISSING_OR_REVOKED) {
                                handleMissingOrExpiredJwtSession(savedEmail)
                                return@launch
                            }

                            updateUserSessionState(user)
                            _isLoggedIn.value = true
                            
                            // Restaura a preferência de tema (respeitando "Sistema" se selecionado)
                            val savedThemeMode = sharedPrefs.getString("theme_mode", null)
                            val resolvedTheme: Boolean? = when (savedThemeMode) {
                                "light" -> false
                                "dark" -> true
                                "system" -> null
                                else -> user.isDarkMode
                            }
                            _themeState.value = resolvedTheme
                            
                            // Salva ultimo_acesso localmente e só envia ao Supabase se houver sessão JWT válida
                            val updatedUser = user.copy(ultimoAcesso = currentAccessStr)
                            repository.insertUsuario(updatedUser)
                            if (jwtStatus == com.priorizedev.brizza.data.api.SupabaseSyncClient.JwtSessionStatus.VALID) {
                                com.priorizedev.brizza.data.api.SupabaseSyncClient.updateUsuarioUltimoAcesso(user.email, currentAccessStr)
                                triggerAutoSync()
                                verificarAssinaturaStripe()
                            }
                        } else {
                            sharedPrefs.edit().remove("logged_in_email").commit()
                            _isLoggedIn.value = false
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("ClimaGestViewModel", "Erro ao recuperar sessão persistente", e)
                    }
                }
            }
        }

        // Run a periodic sync every 30 minutes if logged in to keep everything auto synchronized
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(1800000)
                if (_isLoggedIn.value) {
                    try {
                        syncDeletedRecordsToSupabase()
                        val deletedRaw = getDeletedIdsFromPrefs()
                        val deletedIdsSet = deletedRaw.map { it.substringAfter(":") }.toSet()
                        com.priorizedev.brizza.data.api.SupabaseSyncClient.syncAllData(
                            database = repository.database,
                            loggedInEmail = _userEmail.value,
                            isClientAccount = _userAccountType.value.equals("CLIENTE", ignoreCase = true)
                        )
                        com.priorizedev.brizza.data.api.SupabaseSyncClient.downloadAllData(repository.database, _userEmail.value, deletedIdsSet)
                        
                        // Reload user state post daily/periodic sync and verify Stripe
                        if (!stripeCheckMutex.isLocked) {
                            val user = repository.getUsuarioByEmail(_userEmail.value)
                            if (user != null) {
                                updateUserSessionState(user)
                            }
                        }
                        verificarAssinaturaStripe()
                    } catch (e: Exception) {
                        android.util.Log.e("ClimaGestViewModel", "AutoSync background failed: ${e.message}")
                    }
                }
            }
        }
    }

    private fun updateUserSessionState(user: com.priorizedev.brizza.data.model.Usuario) {
        _userName.value = user.nome
        _userEmail.value = user.email
        _userId.value = user.usuarioId
        _dataRegistro.value = user.dataRegistro
        _userSignature.value = user.assinaturaDigital ?: ""

        val savedAccountTypeForEmail = sharedPrefs.getString("user_account_type_${user.email}", null)
        val resolvedAccountType = when {
            user.tipoConta.equals("CLIENTE", ignoreCase = true) -> "CLIENTE"
            savedAccountTypeForEmail.equals("CLIENTE", ignoreCase = true) -> "CLIENTE"
            else -> "TECNICO"
        }
        _userAccountType.value = resolvedAccountType
        sharedPrefs.edit()
            .putString("user_account_type", resolvedAccountType)
            .putString("user_account_type_${user.email}", resolvedAccountType)
            .apply()
        
        _customerId.value = user.customerId?.takeIf { it.isNotBlank() }
        _stripeSubscriptionId.value = user.stripeSubscriptionId?.takeIf { it.isNotBlank() }
        val rawBilling = user.faturamentoData?.takeIf { it.isNotBlank() }
        if (rawBilling != null) {
            _faturamentoData.value = rawBilling
        } else if (!user.premiumAtivo) {
            _faturamentoData.value = null
        }
        _cartaoFinal.value = user.cartaoFinal?.takeIf { it.isNotBlank() }
        _cartaoBandeira.value = user.cartaoBandeira?.takeIf { it.isNotBlank() }
        _metodoPagamento.value = user.metodoPagamento?.takeIf { it.isNotBlank() }

        val isManual = user.isManualPremium()
        val isPremium = isManual || user.premiumAtivo
        val everPremium = user.jaFoiPremium || isPremium
        _premiumAtivo.value = isPremium
        _jaFoiPremium.value = everPremium
        if (_historicoAssinaturas.value.isEmpty() && user.email.isNotBlank()) {
            _historicoAssinaturas.value = loadCachedHistoricoAssinaturas(user.email)
        }
        
        val manual = user.planoManual.lowercase(java.util.Locale.getDefault()).trim()
        _userPlan.value = when {
            manual == "teste_premium" -> "TESTE_PREMIUM"
            manual == "premium_manual" || manual == "premium" -> "PREMIUM_MANUAL"
            manual.isNotBlank() && manual != "free" && manual != "gratis" && manual != "nenhum" -> user.planoManual.uppercase()
            user.planoAtivo.equals("ANUAL", ignoreCase = true) -> "ANUAL"
            isPremium -> if (user.planoAtivo.isNotBlank() && !user.planoAtivo.equals("FREE", true)) user.planoAtivo else "PREMIUM"
            else -> "FREE"
        }

        // Carrega estado da renovação automática da assinatura
        _renovacaoAtiva.value = if (isPremium) {
            if (isManual && user.stripeSubscriptionId.isNullOrBlank()) {
                true // Plano liberado diretamente no Supabase permanece sempre ativo
            } else {
                sharedPrefs.getBoolean("renovacao_ativa_${user.email}", true)
            }
        } else {
            false
        }
    }

    private fun generateRandomId(length: Int = 15): String {
        val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        return (1..length).map { chars.random() }.joinToString("")
    }

    fun triggerAutoSync() {
        viewModelScope.launch {
            if (_isLoggedIn.value && _userEmail.value.isNotBlank()) {
                if (!isNetworkAvailable()) {
                    _syncState.value = "Offline"
                    return@launch
                }
                val email = _userEmail.value
                try {
                    _syncState.value = "Sincronizando..."
                    
                    // 0. Atualiza o perfil do usuário diretamente do Supabase antes de qualquer sync offline (se não houver check Stripe em andamento)
                    if (!stripeCheckMutex.isLocked) {
                        try {
                            val remoteUser = com.priorizedev.brizza.data.api.SupabaseSyncClient.fetchUsuarioByEmail(email)
                            if (remoteUser != null && !stripeCheckMutex.isLocked) {
                                val localUser = repository.getUsuarioByEmail(email)
                                val baseMerged = remoteUser.toUsuario(localUser)
                                val activeTheme = _themeState.value
                                val mergedUser = if (activeTheme != null) {
                                    baseMerged.copy(isDarkMode = activeTheme)
                                } else {
                                    baseMerged
                                }
                                repository.insertUsuario(mergedUser)
                                updateUserSessionState(mergedUser)
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("ClimaGestViewModel", "Erro ao carregar perfil remoto no autoSync: ${e.message}")
                        }
                    }

                    syncDeletedRecordsToSupabase()
                    val deletedRaw = getDeletedIdsFromPrefs()
                    val deletedIdsSet = deletedRaw.map { it.substringAfter(":") }.toSet()
                    
                    // 1. Send local offline changes first
                    val syncRes = com.priorizedev.brizza.data.api.SupabaseSyncClient.syncAllData(
                        database = repository.database,
                        loggedInEmail = _userEmail.value,
                        isClientAccount = _userAccountType.value.equals("CLIENTE", ignoreCase = true)
                    )
                    // 2. Fetch latest online data from Supabase if local sync succeeded (sem sobrescrever status do Stripe)
                    val isClientAccount = _userAccountType.value.equals("CLIENTE", ignoreCase = true)
                    if (syncRes is com.priorizedev.brizza.data.api.SyncResult.Success) {
                        if (!isClientAccount) {
                            com.priorizedev.brizza.data.api.SupabaseSyncClient.downloadAllData(
                                database = repository.database,
                                email = email,
                                deletedIds = deletedIdsSet,
                                includeUserProfile = false
                            )
                        }
                    }
                    
                    // Reload user state post auto sync to update plano_manual / premium (somente se Stripe check nao estiver em andamento)
                    if (!stripeCheckMutex.isLocked) {
                        val user = repository.getUsuarioByEmail(email)
                        if (user != null) {
                            updateUserSessionState(user)
                        }
                    }

                    if (isClientAccount) {
                        ensureClientAccountDataSynced(email, _userName.value)
                        val allLocal = repository.allClientes.first()
                        val activeClient = allLocal.firstOrNull { 
                            it.acessoAtivo && it.emailAcesso.equals(email, ignoreCase = true) 
                        }
                        if (activeClient != null) {
                            com.priorizedev.brizza.data.api.SupabaseSyncClient.downloadClientDataByClienteId(
                                repository.database,
                                activeClient.id,
                                activeClient.usuarioEmail
                            )
                        }
                    }

                    // Carregar dados, cor padrão e logo da empresa salvos no Supabase (apenas para conta de TÉCNICO)
                    if (!isClientAccount && email.isNotBlank()) {
                        try {
                            // Se houver logo pendente salva offline, tenta enviar agora
                            if (sharedPrefs.getBoolean("pending_company_logo_upload", false)) {
                                val localLogoPath = sharedPrefs.getString("company_logo_local_path", "").orEmpty()
                                val localFile = if (localLogoPath.isNotBlank()) java.io.File(localLogoPath) else null
                                val bmp = if (localFile != null && localFile.exists()) {
                                    android.graphics.BitmapFactory.decodeFile(localFile.absolutePath)
                                } else null
                                if (bmp != null) {
                                    val upUrl = com.priorizedev.brizza.data.api.SupabaseSyncClient.uploadCompanyLogo(
                                        bitmap = bmp,
                                        userName = _userName.value.ifBlank { _companyName.value },
                                        userId = _userId.value,
                                        userEmail = email
                                    )
                                    if (!upUrl.isNullOrBlank()) {
                                        _companyLogoUrl.value = upUrl
                                        sharedPrefs.edit()
                                            .putString("company_logo_url", upUrl)
                                            .putBoolean("pending_company_logo_upload", false)
                                            .apply()
                                        com.priorizedev.brizza.data.api.SupabaseSyncClient.syncEmpresa(
                                            com.priorizedev.brizza.data.model.Empresa(
                                                id = email,
                                                nome = _companyName.value,
                                                cnpj = _companyCnpj.value,
                                                telefone = _companyPhone.value,
                                                email = _companyEmail.value,
                                                slogan = _companySlogan.value,
                                                cidade = _companyCidade.value,
                                                uf = _companyUf.value,
                                                usuarioEmail = email,
                                                corPadrao = _companyColor.value,
                                                logoUrl = upUrl,
                                                tituloOrcamento = _companyBudgetTitle.value
                                            )
                                        )
                                    }
                                    bmp.recycle()
                                }
                            }

                            val remoteEmpresa = com.priorizedev.brizza.data.api.SupabaseSyncClient.fetchEmpresa(email)
                            if (remoteEmpresa != null) {
                                _companyName.value = remoteEmpresa.nome.ifBlank { "Ar Control Climatização" }
                                _companyCnpj.value = remoteEmpresa.cnpj
                                _companyPhone.value = remoteEmpresa.telefone
                                _companyEmail.value = remoteEmpresa.email.ifBlank { email }
                                _companySlogan.value = remoteEmpresa.slogan
                                _companyCidade.value = remoteEmpresa.cidade
                                _companyUf.value = remoteEmpresa.uf
                                if (remoteEmpresa.corPadrao.isNotBlank()) _companyColor.value = remoteEmpresa.corPadrao
                                val resolvedBudgetTitle = remoteEmpresa.tituloOrcamento.trim()
                                    .ifBlank { com.priorizedev.brizza.data.model.DEFAULT_ORCAMENTO_DOCUMENT_TITLE }
                                _companyBudgetTitle.value = resolvedBudgetTitle

                                sharedPrefs.edit()
                                    .putString("company_name", _companyName.value)
                                    .putString("company_cnpj", _companyCnpj.value)
                                    .putString("company_phone", _companyPhone.value)
                                    .putString("company_email", _companyEmail.value)
                                    .putString("company_slogan", _companySlogan.value)
                                    .putString("company_cidade", _companyCidade.value)
                                    .putString("company_uf", _companyUf.value)
                                    .putString("company_color", _companyColor.value)
                                    .putString("company_budget_title", resolvedBudgetTitle)
                                    .apply()

                                if (remoteEmpresa.logoUrl.isNotBlank()) {
                                    cacheRemoteCompanyLogoIfNeeded(remoteEmpresa.logoUrl)
                                } else if (!sharedPrefs.getBoolean("pending_company_logo_upload", false)) {
                                    cacheRemoteCompanyLogoIfNeeded("")
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("ClimaGestViewModel", "Erro ao carregar empresa remota: ${e.message}")
                        }
                    }

                    // 3. Seed default brands if they are empty
                    seedDefaultBrandsIfNeeded(email)
                    seedDefaultLogsIfNeeded()
                    // 4. Se chegou na data de faturamento, verifica imediatamente no Stripe se houve compensação para criar a nova linha no Supabase
                    if (!isClientAccount && _premiumAtivo.value && hasBillingDateArrived(_faturamentoData.value) && !stripeCheckMutex.isLocked) {
                        verificarAssinaturaStripe()
                    }
                    if (syncRes is com.priorizedev.brizza.data.api.SyncResult.Error) {
                        val isOfflineError = !isNetworkAvailable() ||
                            syncRes.message.contains("Unable to resolve host", ignoreCase = true) ||
                            syncRes.message.contains("No address associated with hostname", ignoreCase = true)
                        if (isOfflineError) {
                            _syncState.value = "Offline"
                        } else {
                            _syncState.value = "Erro"
                            _lastSyncError.value = syncRes.message
                            registrarLogAcao("Erro na sincronização automática", syncRes.message, isErro = true)
                        }
                    } else {
                        _syncState.value = "Sincronizado"
                    }

                    // Garante envio de relatórios de erro pendentes (inclusive automáticos salvos offline)
                    try {
                        val pendingRelatorios = repository.allRelatoriosErros.first()
                        pendingRelatorios.forEach { rel ->
                            com.priorizedev.brizza.data.api.SupabaseSyncClient.syncRelatorioErro(rel)
                        }
                    } catch (_: Exception) {}
                } catch (e: Exception) {
                    val errText = e.message ?: "Falha de rede"
                    val isOfflineException = e is java.net.UnknownHostException ||
                        !isNetworkAvailable() ||
                        errText.contains("Unable to resolve host", ignoreCase = true)
                    if (isOfflineException) {
                        _syncState.value = "Offline"
                    } else {
                        _syncState.value = "Erro"
                        _lastSyncError.value = errText
                        registrarLogAcao("Exceção na sincronização automática", errText, isErro = true)
                    }
                    android.util.Log.e("ClimaGestViewModel", "triggerAutoSync failed: ${e.message}")
                }
            }
        }
    }

    private suspend fun seedDefaultBrandsIfNeeded(email: String) {
        try {
            val existing = repository.allMarcasEquipamentosRaw.first()
            if (existing.isEmpty()) {
                val defaultBrandsList = listOf(
                    "Agratto", "Carrier", "Comfee", "Consul", "Daikin", 
                    "Elgin", "Electrolux", "Fujitsu", "Gree", "Hisense", 
                    "Hitachi", "Komeco", "Midea", "Philco", 
                    "Samsung", "Springer", "TCL", "York"
                )
                val entities = defaultBrandsList.map { brandName ->
                    com.priorizedev.brizza.data.model.MarcaEquipamento(
                        nome = brandName,
                        usuarioEmail = ""
                    )
                }
                repository.insertMarcasEquipamentos(entities)
                // Upload newly seeded brands
                try {
                    com.priorizedev.brizza.data.api.SupabaseSyncClient.syncAllData(
                        database = repository.database,
                        loggedInEmail = _userEmail.value,
                        isClientAccount = _userAccountType.value.equals("CLIENTE", ignoreCase = true)
                    )
                } catch (ex: Exception) {
                    android.util.Log.e("ClimaGestViewModel", "Error uploading seeded brands: ${ex.message}")
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("ClimaGestViewModel", "Error in seedDefaultBrandsIfNeeded: ${e.message}")
        }
    }

    private suspend fun seedDefaultLogsIfNeeded() {
        try {
            val existing = repository.allLogsVersao.first()
            if (existing.isEmpty()) {
                val defaults = listOf(
                    com.priorizedev.brizza.data.model.LogVersao(
                        id = 2,
                        versao = "v2.5.0-pro",
                        data = "07/06/2026",
                        alteracoes = "- Cadastro de Equipamentos: Menu de marcas aprimorado com design moderno e inclusão de botão 'Cadastrar Nova Marca' diretamente no formulário.\n" +
                                "- Modos de Visualização: Telas de seleção de ambiente, capacidade térmica e tipos de aparelhos redesenhadas com componentes modernos do Material Design 3.\n" +
                                "- Ordens de Serviço: Visual de submenus suspensos aprimorado e modernizado para simplificar seleção de clientes, técnicos e máquinas correspondentes.\n" +
                                "- PMOC: Painel 'Gerenciar Programa' amplamente reformulado, exibindo status mais elegante e controle otimizado das notificações.\n" +
                                "- Assinaturas: Badge moderno exibindo status do plano ativo estruturado profissionalmente com cores de fácil escaneabilidade.\n" +
                                "- Logs Técnicos: Central centralizada com histórico detalhado das melhorias e novidades implementadas no sistema."
                    ),
                    com.priorizedev.brizza.data.model.LogVersao(
                        id = 1,
                        versao = "v2.4.1-pro",
                        data = "29/05/2026",
                        alteracoes = "- Mecanismo de sincronização offline-first aprimorado com relatórios de status em tempo real.\n" +
                                "- Integração robusta com faturamento inteligente via Stripe Checkout.\n" +
                                "- Correções de usabilidade, otimização de imagens de ordens técnicas e melhoria de carregamento offline."
                    )
                )
                repository.insertLogsVersao(defaults)
            }
        } catch (e: Exception) {
            android.util.Log.e("ClimaGestViewModel", "Error in seedDefaultLogsIfNeeded: ${e.message}")
        }
    }

    fun refreshLogsVersao() {
        viewModelScope.launch {
            val remoteLogs = try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.fetchAndSyncLogsVersao(repository.database)
            } catch (_: Exception) {
                emptyList()
            }
            if (remoteLogs.isEmpty()) {
                seedDefaultLogsIfNeeded()
            }
        }
    }

    fun loginUser(emailInput: String, passwordInput: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                // 1. Authenticate with Supabase Auth online
                val authRes = com.priorizedev.brizza.data.api.SupabaseSyncClient.signInAuth(emailInput, passwordInput)
                var user: com.priorizedev.brizza.data.model.Usuario? = null

                when (authRes) {
                    is com.priorizedev.brizza.data.api.AuthResult.Success -> {
                        // Online auth succeeded! Busca perfil no Supabase para obter o status atualizado (plano_manual, premium, etc.)
                        val localUser = repository.getUsuarioByEmail(emailInput)
                        val fetchedSupabaseUser = com.priorizedev.brizza.data.api.SupabaseSyncClient.fetchUsuarioByEmail(emailInput)
                        if (fetchedSupabaseUser != null) {
                            val mergedUser = fetchedSupabaseUser.toUsuario(localUser)
                            repository.insertUsuario(mergedUser)
                            user = mergedUser
                        } else if (localUser != null) {
                            user = localUser
                        } else {
                            // AUTORECUPERAÇÃO: Caso autenticado com sucesso mas sem perfil nas tabelas, cria um perfil básico autogerado
                            val defaultName = emailInput.substringBefore("@").replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.getDefault()) else it.toString() }
                            val generatedId = generateRandomId(15)
                            val df = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                            val currentDate = df.format(java.util.Date())
                            
                            val recoveredUser = com.priorizedev.brizza.data.model.Usuario(
                                email = emailInput,
                                nome = defaultName,
                                usuarioId = generatedId,
                                premiumAtivo = false,
                                planoAtivo = "FREE",
                                isDarkMode = _themeState.value ?: false,
                                dataRegistro = currentDate
                            )
                            repository.insertUsuario(recoveredUser)
                            com.priorizedev.brizza.data.api.SupabaseSyncClient.syncUsuario(recoveredUser)
                            user = recoveredUser
                        }
                    }
                    is com.priorizedev.brizza.data.api.AuthResult.NotConfigured -> {
                        // Não configurada - tentar login offline
                        user = repository.getUsuarioByEmail(emailInput)
                        if (user == null) {
                            onResult(false, "As credenciais do Supabase não foram configuradas. Por favor, adicione SUPABASE_URL e SUPABASE_ANON_KEY no painel de Secrets do AI Studio.")
                            return@launch
                        }
                    }
                    is com.priorizedev.brizza.data.api.AuthResult.NetworkError -> {
                        // Rede indisponível - tentar login offline
                        user = repository.getUsuarioByEmail(emailInput)
                        if (user == null) {
                            onResult(false, "Erro de rede e usuário não encontrado localmente. Verifique sua conexão com a internet ou as credenciais.")
                            return@launch
                        }
                    }
                    is com.priorizedev.brizza.data.api.AuthResult.Error -> {
                        onResult(false, authRes.message)
                        return@launch
                    }
                }

                if (user == null) {
                    onResult(false, "Usuário autenticado, mas registro de perfil não encontrado.")
                } else {
                    // Verifica também se existe cliente remoto vinculado ao e-mail caso o tipo_conta não estivesse salvo ainda
                    var resolvedUser = user
                    if (!resolvedUser.tipoConta.equals("CLIENTE", ignoreCase = true)) {
                        val savedType = sharedPrefs.getString("user_account_type_${resolvedUser.email}", null)
                        if (savedType.equals("CLIENTE", ignoreCase = true)) {
                            resolvedUser = resolvedUser.copy(tipoConta = "CLIENTE")
                            repository.insertUsuario(resolvedUser)
                        }
                    }

                    updateUserSessionState(resolvedUser)
                    
                    // Salva e atualiza preferências no dispositivo local
                    val resolvedTheme: Boolean? = when (sharedPrefs.getString("theme_mode", null)) {
                        "light" -> false
                        "dark" -> true
                        "system" -> null
                        else -> resolvedUser.isDarkMode
                    }
                    _themeState.value = resolvedTheme
                    sharedPrefs.edit()
                        .putString("logged_in_email", resolvedUser.email)
                        .putBoolean("is_dark_theme", resolvedUser.isDarkMode)
                        .apply()
                        
                    if (resolvedUser.tipoConta.equals("CLIENTE", ignoreCase = true)) {
                        ensureClientAccountDataSynced(resolvedUser.email, resolvedUser.nome)
                    }

                    _reloginNoticeMessage.value = null
                    _prefillLoginEmail.value = ""
                    _isLoggedIn.value = true
                    
                    // Trigger autoSync and Stripe subscription verification in background
                    triggerAutoSync()
                    verificarAssinaturaStripe()
                    
                    onResult(true, "Bem-vindo de volta, ${resolvedUser.nome}!")
                }
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Erro ao fazer login", e)
                reportarErroAutomatico(
                    categoria = "Autenticação",
                    titulo = "Erro ao fazer login",
                    descricao = e.localizedMessage ?: e.message ?: "Falha inesperada no login"
                )
                onResult(false, "Erro ao acessar banco de dados: ${e.localizedMessage}")
            }
        }
    }

    fun recuperarSenha(emailInput: String, onResult: (Boolean, String) -> Unit) {
        if (emailInput.isBlank() || !emailInput.contains("@")) {
            onResult(false, "Por favor, informe um endereço de e-mail válido.")
            return
        }
        val cleanEmail = emailInput.trim()
        _resetPasswordEmail.value = cleanEmail
        sharedPrefs.edit().putString("pending_reset_email", cleanEmail).apply()
        viewModelScope.launch {
            try {
                val res = com.priorizedev.brizza.data.api.SupabaseSyncClient.recoverPasswordAuth(emailInput.trim())
                when (res) {
                    is com.priorizedev.brizza.data.api.AuthResult.Success -> {
                        onResult(true, "E-mail de recuperação enviado! Verifique sua caixa de entrada e spam.")
                    }
                    is com.priorizedev.brizza.data.api.AuthResult.Error -> {
                        onResult(false, res.message)
                    }
                    is com.priorizedev.brizza.data.api.AuthResult.NetworkError -> {
                        onResult(false, "Erro de conexão. Verifique sua internet.")
                    }
                    is com.priorizedev.brizza.data.api.AuthResult.NotConfigured -> {
                        onResult(false, "Servidor Supabase não configurado.")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Erro na recuperação de senha", e)
                reportarErroAutomatico(
                    categoria = "Autenticação",
                    titulo = "Erro na recuperação de senha",
                    descricao = e.localizedMessage ?: e.message ?: "Falha inesperada na recuperação"
                )
                onResult(false, "Erro ao processar solicitação: ${e.localizedMessage}")
            }
        }
    }

    fun redefinirSenhaComToken(token: String, novaSenha: String, onResult: (Boolean, String) -> Unit) {
        if (novaSenha.length < 6) {
            onResult(false, "A nova senha deve ter no mínimo 6 caracteres.")
            return
        }
        val cleanToken = token.trim()
        if (cleanToken.isBlank() || cleanToken == "RECOVERY_ACTIVE" || cleanToken == "MANUAL") {
            onResult(false, "Token de recuperação ausente. Por favor, abra o e-mail recebido e toque no botão 'Redefinir minha senha' para validar seu acesso com segurança.")
            return
        }

        viewModelScope.launch {
            try {
                var effectiveToken = cleanToken
                if (effectiveToken.startsWith("http", ignoreCase = true) && effectiveToken.contains("verify")) {
                    val exchanged = com.priorizedev.brizza.data.api.SupabaseSyncClient.exchangeVerifyUrl(effectiveToken)
                    if (!exchanged.isNullOrBlank()) {
                        effectiveToken = exchanged
                    } else {
                        val extracted = Regex("(?:access_token|token_hash|token|code)=([^&#]+)").find(effectiveToken)?.groupValues?.get(1)
                        if (!extracted.isNullOrBlank()) {
                            effectiveToken = extracted
                        }
                    }
                }

                val isJwt = effectiveToken.length > 50 && effectiveToken.contains(".")
                val isLongHash = effectiveToken.length >= 20 && !effectiveToken.contains(".") && !effectiveToken.contains("@")
                val email = _resetPasswordEmail.value?.ifBlank { null }
                    ?: sharedPrefs.getString("pending_reset_email", null).orEmpty()

                val res = when {
                    isJwt -> {
                        com.priorizedev.brizza.data.api.SupabaseSyncClient.updateUserPassword(effectiveToken, novaSenha)
                    }
                    isLongHash -> {
                        com.priorizedev.brizza.data.api.SupabaseSyncClient.verifyOtpAndResetPassword(email, effectiveToken, novaSenha)
                    }
                    effectiveToken.isNotBlank() && email.isNotBlank() -> {
                        com.priorizedev.brizza.data.api.SupabaseSyncClient.verifyOtpAndResetPassword(email, effectiveToken, novaSenha)
                    }
                    else -> {
                        com.priorizedev.brizza.data.api.SupabaseSyncClient.updateUserPassword(effectiveToken, novaSenha)
                    }
                }

                when (res) {
                    is com.priorizedev.brizza.data.api.AuthResult.Success -> {
                        clearResetPasswordToken()
                        onResult(true, "Sua senha foi atualizada com segurança. Entre com sua nova senha para continuar.")
                    }
                    is com.priorizedev.brizza.data.api.AuthResult.Error -> {
                        onResult(false, res.message)
                    }
                    is com.priorizedev.brizza.data.api.AuthResult.NetworkError -> {
                        onResult(false, "Erro de conexão. Verifique sua internet.")
                    }
                    is com.priorizedev.brizza.data.api.AuthResult.NotConfigured -> {
                        onResult(false, "Servidor não configurado.")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Erro ao redefinir senha com token", e)
                reportarErroAutomatico(
                    categoria = "Autenticação",
                    titulo = "Erro ao redefinir senha",
                    descricao = e.localizedMessage ?: e.message ?: "Falha ao atualizar senha"
                )
                onResult(false, "Erro ao atualizar senha: ${e.localizedMessage}")
            }
        }
    }

    fun redefinirSenhaComCodigo(email: String, codigoOuToken: String, novaSenha: String, onResult: (Boolean, String) -> Unit) {
        if (email.isBlank() || !email.contains("@")) {
            onResult(false, "Por favor, informe seu e-mail cadastrado.")
            return
        }
        if (codigoOuToken.isBlank()) {
            onResult(false, "Por favor, informe o código de verificação recebido.")
            return
        }
        if (novaSenha.length < 6) {
            onResult(false, "A nova senha deve ter no mínimo 6 caracteres.")
            return
        }
        viewModelScope.launch {
            try {
                val cleanInput = codigoOuToken.trim()
                val tokenFromLink = if (cleanInput.contains("access_token=")) {
                    Regex("[?&#]access_token=([^&#]+)").find(cleanInput)?.groupValues?.get(1) ?: cleanInput
                } else cleanInput

                val res = if (tokenFromLink.length > 50) {
                    com.priorizedev.brizza.data.api.SupabaseSyncClient.updateUserPassword(tokenFromLink, novaSenha)
                } else {
                    com.priorizedev.brizza.data.api.SupabaseSyncClient.verifyOtpAndResetPassword(email.trim(), tokenFromLink, novaSenha)
                }
                when (res) {
                    is com.priorizedev.brizza.data.api.AuthResult.Success -> {
                        clearResetPasswordToken()
                        onResult(true, "Senha atualizada com sucesso! Você já pode fazer login.")
                    }
                    is com.priorizedev.brizza.data.api.AuthResult.Error -> {
                        onResult(false, res.message)
                    }
                    is com.priorizedev.brizza.data.api.AuthResult.NetworkError -> {
                        onResult(false, "Erro de conexão. Verifique sua internet.")
                    }
                    is com.priorizedev.brizza.data.api.AuthResult.NotConfigured -> {
                        onResult(false, "Servidor não configurado.")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Erro ao redefinir senha com codigo", e)
                onResult(false, "Erro ao atualizar senha: ${e.localizedMessage}")
            }
        }
    }

    private suspend fun ensureClientAccountDataSynced(
        emailInput: String,
        nomeInput: String = ""
    ) {
        try {
            val cleanEmail = emailInput.trim()
            if (cleanEmail.isBlank()) return

            // 1. Sempre tenta buscar registro atualizado de Cliente no Supabase
            val remoteCliente = com.priorizedev.brizza.data.api.SupabaseSyncClient.fetchClienteByEmail(cleanEmail)
            if (remoteCliente != null) {
                // Remove qualquer dummy temporário criado anteriormente no Room com id diferente
                try {
                    val allLocal = repository.allClientes.first()
                    allLocal.filter { 
                        it.usuarioEmail.equals(cleanEmail, ignoreCase = true) && it.id != remoteCliente.id 
                    }.forEach { dummy ->
                        repository.deleteCliente(dummy)
                    }
                } catch (e: Exception) {
                    android.util.Log.w("ClimaGestViewModel", "Aviso ao limpar dummies locais: ${e.message}")
                }

                val syncedCliente = remoteCliente.copy(
                    emailAcesso = remoteCliente.emailAcesso.ifBlank { cleanEmail }
                )
                repository.insertCliente(syncedCliente)

                if (syncedCliente.acessoAtivo) {
                    // Baixa todos os ambientes, equipamentos, ordens de serviço, etc. vinculados ao clienteId
                    com.priorizedev.brizza.data.api.SupabaseSyncClient.downloadClientDataByClienteId(
                        repository.database,
                        syncedCliente.id,
                        syncedCliente.usuarioEmail
                    )

                    // Se temos o e-mail do técnico, também baixar dados da empresa prestadora
                    if (syncedCliente.usuarioEmail.isNotBlank()) {
                        try {
                            val remoteEmpresa = com.priorizedev.brizza.data.api.SupabaseSyncClient.fetchEmpresa(syncedCliente.usuarioEmail)
                            if (remoteEmpresa != null) {
                                _companyName.value = remoteEmpresa.nome.ifBlank { "Ar Control Climatização" }
                                _companyCnpj.value = remoteEmpresa.cnpj
                                _companyPhone.value = remoteEmpresa.telefone
                                _companyEmail.value = remoteEmpresa.email
                                _companySlogan.value = remoteEmpresa.slogan
                                _companyCidade.value = remoteEmpresa.cidade
                                _companyUf.value = remoteEmpresa.uf
                                if (remoteEmpresa.corPadrao.isNotBlank()) _companyColor.value = remoteEmpresa.corPadrao
                                sharedPrefs.edit()
                                    .putString("company_name", _companyName.value)
                                    .putString("company_cnpj", _companyCnpj.value)
                                    .putString("company_phone", _companyPhone.value)
                                    .putString("company_email", _companyEmail.value)
                                    .putString("company_slogan", _companySlogan.value)
                                    .putString("company_cidade", _companyCidade.value)
                                    .putString("company_uf", _companyUf.value)
                                    .putString("company_color", _companyColor.value)
                                    .apply()
                                if (remoteEmpresa.logoUrl.isNotBlank()) {
                                    cacheRemoteCompanyLogoIfNeeded(remoteEmpresa.logoUrl)
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("ClimaGestViewModel", "Erro ao carregar empresa vinculada ao cliente: ${e.message}")
                        }
                    }
                }
                return
            }

            // 2. Verifica se já existe localmente
            val allLocal = repository.allClientes.first()
            val localMatch = allLocal.firstOrNull {
                it.emailAcesso.equals(cleanEmail, ignoreCase = true)
            }
            if (localMatch != null) {
                if (localMatch.acessoAtivo) {
                    com.priorizedev.brizza.data.api.SupabaseSyncClient.downloadClientDataByClienteId(
                        repository.database,
                        localMatch.id,
                        localMatch.usuarioEmail
                    )
                }
                return
            }

            // 3. Caso ainda não exista registro de Cliente, cria o perfil de Cliente para o portal com acessoAtivo = false
            val resolvedName = nomeInput.trim().ifBlank {
                cleanEmail.substringBefore("@").replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(java.util.Locale.getDefault()) else it.toString()
                }
            }
            val novoCliente = Cliente(
                id = generateRandomId(15),
                nome = resolvedName,
                nomeCompleto = resolvedName,
                documento = "",
                telefone = "",
                email = cleanEmail,
                emailAcesso = cleanEmail,
                acessoAtivo = false,
                endereco = "",
                tipoPessoa = "Física",
                usuarioEmail = cleanEmail
            )
            repository.insertCliente(novoCliente)
        } catch (e: Exception) {
            android.util.Log.e("ClimaGestViewModel", "Erro em ensureClientAccountDataSynced: ${e.message}", e)
        }
    }

    fun registerUser(
        nomeInput: String,
        emailInput: String,
        passwordInput: String,
        tipoConta: String = "TECNICO",
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val normalizedTipo = if (tipoConta.equals("CLIENTE", ignoreCase = true)) "CLIENTE" else "TECNICO"
                val existing = repository.getUsuarioByEmail(emailInput)

                if (existing != null) {
                    onResult(false, "Este e-mail já está cadastrado.")
                } else {
                    // Cadastra diretamente no Supabase Auth (evita consulta anon na tabela usuarios protegida por RLS)
                    val signUpRes = com.priorizedev.brizza.data.api.SupabaseSyncClient.signUpAuth(emailInput, passwordInput)
                    
                    when (signUpRes) {
                        is com.priorizedev.brizza.data.api.AuthResult.Success -> {
                            val generatedId = generateRandomId(15)
                            val df = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                            val currentDate = df.format(java.util.Date())

                            val newUser = com.priorizedev.brizza.data.model.Usuario(
                                email = emailInput,
                                nome = nomeInput,
                                usuarioId = generatedId,
                                premiumAtivo = false,
                                planoAtivo = "FREE",
                                isDarkMode = _themeState.value ?: false,
                                dataRegistro = currentDate,
                                tipoConta = normalizedTipo
                            )
                            // Salva localmente primeiro
                            repository.insertUsuario(newUser)
                            
                            // Cria imediatamente a linha do perfil de usuário na tabela 'usuarios' do Supabase de forma direta
                            com.priorizedev.brizza.data.api.SupabaseSyncClient.syncUsuario(newUser)

                            if (normalizedTipo == "CLIENTE") {
                                ensureClientAccountDataSynced(emailInput, nomeInput)
                            } else if (normalizedTipo == "TECNICO") {
                                // Cria uma linha na tabela 'empresas' SOMENTE quando o usuário cria a conta como TÉCNICO
                                val defaultEmpName = "Ar Control Climatização"
                                val defaultColor = "#0284C7"
                                _companyName.value = defaultEmpName
                                _companyCnpj.value = ""
                                _companyPhone.value = ""
                                _companyEmail.value = emailInput
                                _companySlogan.value = ""
                                _companyCidade.value = ""
                                _companyUf.value = ""
                                _companyColor.value = defaultColor
                                _companyBudgetTitle.value = com.priorizedev.brizza.data.model.DEFAULT_ORCAMENTO_DOCUMENT_TITLE
                                sharedPrefs.edit()
                                    .putString("company_name", defaultEmpName)
                                    .putString("company_cnpj", "")
                                    .putString("company_phone", "")
                                    .putString("company_email", emailInput)
                                    .putString("company_slogan", "")
                                    .putString("company_cidade", "")
                                    .putString("company_uf", "")
                                    .putString("company_color", defaultColor)
                                    .putString("company_budget_title", com.priorizedev.brizza.data.model.DEFAULT_ORCAMENTO_DOCUMENT_TITLE)
                                    .apply()

                                try {
                                    val emp = com.priorizedev.brizza.data.model.Empresa(
                                        id = emailInput,
                                        nome = defaultEmpName,
                                        cnpj = "",
                                        telefone = "",
                                        email = emailInput,
                                        slogan = "",
                                        cidade = "",
                                        uf = "",
                                        usuarioEmail = emailInput,
                                        corPadrao = defaultColor,
                                        tituloOrcamento = com.priorizedev.brizza.data.model.DEFAULT_ORCAMENTO_DOCUMENT_TITLE
                                    )
                                    com.priorizedev.brizza.data.api.SupabaseSyncClient.syncEmpresa(emp)
                                } catch (e: Exception) {
                                    android.util.Log.e("ClimaGestViewModel", "Erro ao criar empresa inicial no cadastro de técnico: ${e.message}")
                                }
                            }

                            updateUserSessionState(newUser)
                            
                            // Salva preferências para mantê-lo logado automaticamente e marca onboarding inicial
                            sharedPrefs.edit()
                                .putString("logged_in_email", emailInput)
                                .putString("user_account_type", normalizedTipo)
                                .putString("user_account_type_$emailInput", normalizedTipo)
                                .putBoolean("is_dark_theme", _themeState.value ?: false)
                                .putBoolean("has_seen_primeiros_passos_$emailInput", false)
                                .apply()
                                
                            _isLoggedIn.value = true
                            if (normalizedTipo == "TECNICO") {
                                _showPrimeirosPassosModal.value = true
                            }
                            
                            // Sincroniza em segundo plano os outros dados
                            viewModelScope.launch {
                                try {
                                    com.priorizedev.brizza.data.api.SupabaseSyncClient.syncAllData(
                                        database = repository.database,
                                        loggedInEmail = _userEmail.value,
                                        isClientAccount = _userAccountType.value.equals("CLIENTE", ignoreCase = true)
                                    )
                                } catch (syncEx: Exception) {
                                    android.util.Log.e("ClimaGestViewModel", "Erro ao sincronizar pós-cadastro: ${syncEx.message}", syncEx)
                                }
                            }
                            
                            onResult(true, "Conta criada com sucesso!")
                        }
                        is com.priorizedev.brizza.data.api.AuthResult.NetworkError, is com.priorizedev.brizza.data.api.AuthResult.NotConfigured -> {
                            val generatedId = generateRandomId(15)
                            val df = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                            val currentDate = df.format(java.util.Date())

                            val newUser = com.priorizedev.brizza.data.model.Usuario(
                                email = emailInput,
                                nome = nomeInput,
                                usuarioId = generatedId,
                                premiumAtivo = false,
                                planoAtivo = "FREE",
                                isDarkMode = _themeState.value ?: false,
                                dataRegistro = currentDate,
                                tipoConta = normalizedTipo
                            )
                            // Salva localmente
                            repository.insertUsuario(newUser)

                            if (normalizedTipo == "CLIENTE") {
                                ensureClientAccountDataSynced(emailInput, nomeInput)
                            } else if (normalizedTipo == "TECNICO") {
                                val defaultEmpName = "Ar Control Climatização"
                                val defaultColor = "#0284C7"
                                _companyName.value = defaultEmpName
                                _companyCnpj.value = ""
                                _companyPhone.value = ""
                                _companyEmail.value = emailInput
                                _companySlogan.value = ""
                                _companyCidade.value = ""
                                _companyUf.value = ""
                                _companyColor.value = defaultColor
                                sharedPrefs.edit()
                                    .putString("company_name", defaultEmpName)
                                    .putString("company_cnpj", "")
                                    .putString("company_phone", "")
                                    .putString("company_email", emailInput)
                                    .putString("company_slogan", "")
                                    .putString("company_cidade", "")
                                    .putString("company_uf", "")
                                    .putString("company_color", defaultColor)
                                    .apply()
                            }

                            updateUserSessionState(newUser)
                            
                            sharedPrefs.edit()
                                .putString("logged_in_email", emailInput)
                                .putString("user_account_type", normalizedTipo)
                                .putString("user_account_type_$emailInput", normalizedTipo)
                                .putBoolean("is_dark_theme", _themeState.value ?: false)
                                .putBoolean("has_seen_primeiros_passos_$emailInput", false)
                                .apply()
                                
                            _isLoggedIn.value = true
                            if (normalizedTipo == "TECNICO") {
                                _showPrimeirosPassosModal.value = true
                            }

                            val msg = if (signUpRes is com.priorizedev.brizza.data.api.AuthResult.NetworkError) {
                                "Cadastro realizado localmente (Sem conexão à Internet). Os dados serão sincronizados futuramente!"
                            } else {
                                "Cadastro realizado localmente com sucesso! (Supabase não configurado)."
                            }
                            onResult(true, msg)
                        }
                        is com.priorizedev.brizza.data.api.AuthResult.Error -> {
                            val friendlyError = if (
                                signUpRes.message.contains("already registered", ignoreCase = true) ||
                                signUpRes.message.contains("already exists", ignoreCase = true)
                            ) {
                                "Este e-mail já está cadastrado. Faça login ou recupere sua senha."
                            } else {
                                signUpRes.message
                            }
                            onResult(false, friendlyError)
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Erro ao cadastrar usuário", e)
                reportarErroAutomatico(
                    categoria = "Autenticação",
                    titulo = "Erro ao cadastrar usuário",
                    descricao = e.localizedMessage ?: e.message ?: "Falha no cadastro"
                )
                onResult(false, "Erro ao cadastrar: ${e.localizedMessage ?: "falha no banco de dados"}")
            }
        }
    }

    fun logout() {
        val currentEmail = _userEmail.value
        com.priorizedev.brizza.data.api.SupabaseSyncClient.clearAuthSession()
        // Apaga todos os dados de login e sessão do SharedPreferences de forma síncrona
        val editor = sharedPrefs.edit()
            .remove("logged_in_email")
            .remove("user_account_type")
            .remove("pending_reset_email")
            .remove("last_access_time")
            .remove("theme_mode")
            .remove("is_dark_theme")
            .remove("company_name")
            .remove("company_cnpj")
            .remove("company_phone")
            .remove("company_email")
            .remove("company_slogan")
            .remove("company_cidade")
            .remove("company_uf")
            .remove("company_color")
            .remove("company_logo_url")
            .remove("company_logo_local_path")
            .remove("pending_company_logo_upload")
        if (currentEmail.isNotBlank()) {
            editor.remove("renovacao_ativa_$currentEmail")
        }
        editor.commit()

        // Apaga os registros locais de login de usuário no banco de dados
        viewModelScope.launch {
            try {
                repository.deleteAllUsuarios()
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Erro ao apagar dados locais de login", e)
            }
        }

        _isLoggedIn.value = false
        _showPrimeirosPassosModal.value = false
        _pendingOpenAddCliente.value = false
        _userAccountType.value = "TECNICO"
        _userName.value = ""
        _userEmail.value = ""
        _dataRegistro.value = ""
        _ultimoAcesso.value = null
        _userSignature.value = ""
        _premiumAtivo.value = false
        _jaFoiPremium.value = false
        _historicoAssinaturas.value = emptyList()
        _isLoadingHistoricoAssinaturas.value = false
        _userPlan.value = "FREE"
        _customerId.value = null
        _stripeSubscriptionId.value = null
        _faturamentoData.value = null
        _cartaoFinal.value = null
        _cartaoBandeira.value = null
        _metodoPagamento.value = null
        _renovacaoAtiva.value = false
        _resetPasswordToken.value = null
        _resetPasswordEmail.value = null
        _themeState.value = null
        _companyName.value = "Ar Control Climatização"
        _companyCnpj.value = ""
        _companyPhone.value = ""
        _companyEmail.value = ""
        _companySlogan.value = ""
        _companyCidade.value = ""
        _companyUf.value = ""
        _companyColor.value = "#0284C7"
        _companyLogoUrl.value = ""
        _companyLogoLocalPath.value = ""
        _companyBudgetTitle.value = com.priorizedev.brizza.data.model.DEFAULT_ORCAMENTO_DOCUMENT_TITLE
    }

    fun syncWithSupabase(onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            _syncState.value = "Sincronizando"
            val email = _userEmail.value
            syncDeletedRecordsToSupabase()
            val deletedRaw = getDeletedIdsFromPrefs()
            val deletedIdsSet = deletedRaw.map { it.substringAfter(":") }.toSet()
            
            // 1. Upload local data to Supabase
            val resUpload = com.priorizedev.brizza.data.api.SupabaseSyncClient.syncAllData(
                database = repository.database,
                loggedInEmail = _userEmail.value,
                isClientAccount = _userAccountType.value.equals("CLIENTE", ignoreCase = true)
            )
            
            if (resUpload is com.priorizedev.brizza.data.api.SyncResult.Success) {
                if (email.isNotBlank()) {
                    if (userAccountType.value.equals("CLIENTE", ignoreCase = true)) {
                        ensureClientAccountDataSynced(email)
                    }
                    val resDownload = com.priorizedev.brizza.data.api.SupabaseSyncClient.downloadAllData(repository.database, email, deletedIdsSet)
                    if (resDownload is com.priorizedev.brizza.data.api.SyncResult.Success) {
                        if (userAccountType.value.equals("CLIENTE", ignoreCase = true)) {
                            ensureClientAccountDataSynced(email)
                        }
                        // Seed default brands if they are empty
                        seedDefaultBrandsIfNeeded(email)
                        seedDefaultLogsIfNeeded()
                        _syncState.value = "Sucesso"
                        _lastSyncError.value = null
                        registrarLogAcao("Sincronização manual", "Sincronização bidirecional concluída com sucesso")
                        onResult(true, "Sincronização bidirecional concluída com sucesso!")
                    } else if (resDownload is com.priorizedev.brizza.data.api.SyncResult.Error) {
                        _syncState.value = "Erro"
                        val errText = "Envio concluído, mas download falhou: ${resDownload.message}"
                        _lastSyncError.value = errText
                        registrarLogAcao("Erro no download (Supabase)", resDownload.message, isErro = true)
                        onResult(false, errText)
                    } else {
                        _syncState.value = "Sucesso"
                        _lastSyncError.value = null
                        registrarLogAcao("Sincronização manual", "Envio concluído com sucesso")
                        onResult(true, "Envio concluído com sucesso!")
                    }
                } else {
                    _syncState.value = "Sucesso"
                    _lastSyncError.value = null
                    registrarLogAcao("Sincronização manual", "Sincronização concluída")
                    onResult(true, "Sincronização realizada com sucesso!")
                }
            } else if (resUpload is com.priorizedev.brizza.data.api.SyncResult.NotConfigured) {
                _syncState.value = "Não Configurado"
                val errText = "Supabase não está configurado. Ajuste os dados!"
                _lastSyncError.value = errText
                registrarLogAcao("Sincronização não configurada", errText, isErro = true)
                onResult(false, errText)
            } else if (resUpload is com.priorizedev.brizza.data.api.SyncResult.Error) {
                _syncState.value = "Erro"
                _lastSyncError.value = resUpload.message
                registrarLogAcao("Erro ao sincronizar com Supabase", resUpload.message, isErro = true)
                onResult(false, resUpload.message)
            }
        }
    }

    fun syncClientData(
        clienteId: String,
        tecnicoEmail: String = "",
        clientEmailAcesso: String = "",
        onFinished: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            try {
                if (clienteId.isNotBlank()) {
                    com.priorizedev.brizza.data.api.SupabaseSyncClient.downloadClientDataByClienteId(
                        repository.database,
                        clienteId,
                        tecnicoEmail
                    )
                }
                if (clientEmailAcesso.isNotBlank()) {
                    val remoteClient = com.priorizedev.brizza.data.api.SupabaseSyncClient.fetchClienteByEmail(clientEmailAcesso)
                    if (remoteClient != null) {
                        repository.insertCliente(remoteClient)
                        if (remoteClient.acessoAtivo) {
                            if (remoteClient.id != clienteId) {
                                com.priorizedev.brizza.data.api.SupabaseSyncClient.downloadClientDataByClienteId(
                                    repository.database,
                                    remoteClient.id,
                                    remoteClient.usuarioEmail
                                )
                            }
                        } else {
                            repository.database.appDao().deleteEquipamentosByCliente(remoteClient.id)
                            repository.database.appDao().deleteOrdensServicoByCliente(remoteClient.id)
                            repository.database.appDao().deleteAmbientesByCliente(remoteClient.id)
                            repository.database.appDao().deletePmocReportsByCliente(remoteClient.id)
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Erro ao sincronizar dados do cliente: ${e.message}")
                reportarErroAutomatico(
                    categoria = "Sincronização",
                    titulo = "Erro ao sincronizar dados do cliente",
                    descricao = e.localizedMessage ?: e.message ?: "Falha de download dos dados do cliente"
                )
            } finally {
                onFinished?.invoke()
            }
        }
    }

    fun updateProfile(
        name: String,
        email: String,
        signatureBase64: String? = null,
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        _userName.value = name
        _userEmail.value = email
        if (!signatureBase64.isNullOrBlank()) {
            _userSignature.value = signatureBase64
        }
        viewModelScope.launch {
            try {
                val currentEmail = email.ifBlank { _userEmail.value }
                val existing = if (currentEmail.isNotBlank()) repository.getUsuarioByEmail(currentEmail) else null
                val updated = if (existing != null) {
                    existing.copy(
                        nome = name,
                        email = email,
                        assinaturaDigital = signatureBase64 ?: existing.assinaturaDigital
                    )
                } else {
                    val df = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                    com.priorizedev.brizza.data.model.Usuario(
                        email = email,
                        nome = name,
                        usuarioId = generateRandomId(15),
                        dataRegistro = df.format(java.util.Date()),
                        assinaturaDigital = signatureBase64
                    )
                }
                repository.insertUsuario(updated)
                updateUserSessionState(updated)

                val synced = com.priorizedev.brizza.data.api.SupabaseSyncClient.syncUsuario(updated)
                if (synced) {
                    onResult?.invoke(true, "Perfil e assinatura salvos e sincronizados com Supabase!")
                } else {
                    onResult?.invoke(true, "Perfil e assinatura salvos localmente!")
                }
            } catch (e: Exception) {
                onResult?.invoke(false, "Erro ao salvar perfil: ${e.message}")
            }
        }
    }

    // Clientes list
    val clientesState: StateFlow<List<Cliente>> = combine(repository.allClientes, _userEmail, _userAccountType) { list, email, accountType ->
        if (accountType.equals("CLIENTE", ignoreCase = true)) {
            list.filter {
                it.usuarioEmail.equals(email, ignoreCase = true) ||
                it.emailAcesso.equals(email, ignoreCase = true) ||
                it.usuarioEmail.isBlank()
            }.distinctBy { it.id }
        } else {
            list.filter { it.usuarioEmail.equals(email, ignoreCase = true) || it.usuarioEmail.isBlank() }
                .distinctBy { it.id }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Equipamentos list
    val equipamentosState: StateFlow<List<Equipamento>> = combine(repository.allEquipamentos, _userEmail, _userAccountType) { list, email, accountType ->
        if (accountType.equals("CLIENTE", ignoreCase = true)) list else list.filter { it.usuarioEmail == email || it.usuarioEmail.isBlank() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Ambientes list
    val ambientesState: StateFlow<List<Ambiente>> = combine(repository.allAmbientes, _userEmail, _userAccountType) { list, email, accountType ->
        if (accountType.equals("CLIENTE", ignoreCase = true)) list else list.filter { it.usuarioEmail == email || it.usuarioEmail.isBlank() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Tecnicos list
    val tecnicosState: StateFlow<List<Tecnico>> = combine(repository.allTecnicos, _userEmail, _userAccountType) { list, email, accountType ->
        if (accountType.equals("CLIENTE", ignoreCase = true)) list else list.filter { it.usuarioEmail == email || it.usuarioEmail.isBlank() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Ordens de Serviço list
    val ordensServicoState: StateFlow<List<OrdemServico>> = combine(repository.allOrdensServico, _userEmail, _userAccountType) { list, email, accountType ->
        if (accountType.equals("CLIENTE", ignoreCase = true)) list else list.filter { it.usuarioEmail == email || it.usuarioEmail.isBlank() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // PMOC Reports list
    val pmocReportsState: StateFlow<List<PmocReport>> = combine(repository.allPmocReports, _userEmail, _userAccountType) { list, email, accountType ->
        if (accountType.equals("CLIENTE", ignoreCase = true)) list else list.filter { it.usuarioEmail == email || it.usuarioEmail.isBlank() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Peças list
    val pecasState: StateFlow<List<com.priorizedev.brizza.data.model.Peca>> = combine(repository.allPecas, _userEmail) { list, email ->
        list.filter { it.usuarioEmail == email || it.usuarioEmail.isBlank() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Programas Preventivos list
    val programasPreventivosState: StateFlow<List<com.priorizedev.brizza.data.model.ProgramaPreventivo>> = combine(repository.allProgramasPreventivos, _userEmail, _userAccountType) { list, email, accountType ->
        if (accountType.equals("CLIENTE", ignoreCase = true)) list else list.filter { it.usuarioEmail == email || it.usuarioEmail.isBlank() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Marcas de Equipamentos list
    val marcasEquipamentosState: StateFlow<List<com.priorizedev.brizza.data.model.MarcaEquipamento>> = combine(repository.allMarcasEquipamentosRaw, _userEmail) { list, email ->
        list.filter { it.usuarioEmail == email || it.usuarioEmail.isNullOrBlank() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Logs de Versão list
    val logsVersaoState: StateFlow<List<com.priorizedev.brizza.data.model.LogVersao>> = repository.allLogsVersao.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Laudos list
    val laudosState: StateFlow<List<Laudo>> = combine(repository.allLaudos, _userEmail) { list, email ->
        list.filter { it.usuarioEmail == email || it.usuarioEmail.isBlank() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Serviços Realizados list
    val servicosRealizadosState: StateFlow<List<ServicoRealizado>> = combine(repository.allServicosRealizados, _userEmail) { list, email ->
        list.filter { it.usuarioEmail.equals(email, ignoreCase = true) || it.usuarioEmail.isBlank() }
            .distinctBy { it.id }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Orçamentos list
    val orcamentosState: StateFlow<List<Orcamento>> = combine(repository.allOrcamentos, _userEmail, _userAccountType) { list, email, accountType ->
        if (accountType.equals("CLIENTE", ignoreCase = true)) list else list.filter { it.usuarioEmail == email || it.usuarioEmail.isBlank() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Dias Bloqueados list
    val diasBloqueadosState: StateFlow<List<com.priorizedev.brizza.data.model.DiaBloqueado>> = combine(repository.allDiasBloqueados, _userEmail) { list, email ->
        if (email.isBlank()) list else list.filter { it.usuarioEmail.isBlank() || it.usuarioEmail.equals(email, ignoreCase = true) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Chamados de Clientes (Solicitações) list
    val chamadosClientesState: StateFlow<List<com.priorizedev.brizza.data.model.ChamadoCliente>> = combine(repository.allChamadosClientes, _userEmail, _userAccountType) { list, email, accountType ->
        if (accountType.equals("CLIENTE", ignoreCase = true)) list
        else if (email.isBlank()) list
        else list.filter { it.usuarioEmail.isBlank() || it.usuarioEmail.equals(email, ignoreCase = true) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Relatórios de Erros (Suporte & Diagnóstico) list
    val relatoriosErrosState: StateFlow<List<RelatorioErro>> = repository.allRelatoriosErros.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _limitationMessage = MutableStateFlow<String?>(null)
    val limitationMessage: StateFlow<String?> = _limitationMessage.asStateFlow()

    fun clearLimitationMessage() {
        _limitationMessage.value = null
    }

    fun triggerLimitation(message: String) {
        _limitationMessage.value = message
        registrarLogAcao("Limite do plano FREE atingido", message, isErro = true)
    }

    fun togglePremiumMock() {
        viewModelScope.launch {
            val email = _userEmail.value
            if (email.isNotBlank()) {
                val user = repository.getUsuarioByEmail(email)
                if (user != null) {
                    val nextPremium = !user.premiumAtivo
                    val updatedUser = user.copy(
                        premiumAtivo = nextPremium,
                        planoAtivo = if (nextPremium) "PREMIUM" else "FREE",
                        jaFoiPremium = user.jaFoiPremium || nextPremium
                    )
                    repository.insertUsuario(updatedUser)
                    updateUserSessionState(updatedUser)
                    com.priorizedev.brizza.data.api.SupabaseSyncClient.syncUsuario(updatedUser)
                    triggerAutoSync()
                }
            }
        }
    }

    private val _stripeChecking = MutableStateFlow(false)
    val stripeChecking: StateFlow<Boolean> = _stripeChecking.asStateFlow()

    private val _lastStripeError = MutableStateFlow<String?>(null)
    val lastStripeError: StateFlow<String?> = _lastStripeError.asStateFlow()

    private val stripeCheckMutex = kotlinx.coroutines.sync.Mutex()

    fun verificarAssinaturaStripe(onResult: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            if (onResult == null) {
                if (!stripeCheckMutex.tryLock()) return@launch
            } else {
                stripeCheckMutex.lock()
            }
            try {
                val email = _userEmail.value
                if (email.isBlank() || !_isLoggedIn.value) {
                    onResult?.invoke("Usuário não está devidamente autenticado.")
                    return@launch
                }

                if (!isNetworkAvailable()) {
                    val offlineUser = repository.getUsuarioByEmail(email)
                    if (offlineUser != null && offlineUser.isManualPremium()) {
                        _premiumAtivo.value = true
                    }
                    _stripeChecking.value = false
                    onResult?.invoke("Sem conexão com a internet para verificar assinatura.")
                    return@launch
                }

                // 1. Busca perfil atualizado no Supabase para obter dados mais recentes (customer_id, stripe_subscription_id, plano_manual)
                val localUser = repository.getUsuarioByEmail(email)
                var latestCustomerId = _customerId.value?.takeIf { it.isNotBlank() } ?: localUser?.customerId
                var latestSubscriptionId = _stripeSubscriptionId.value?.takeIf { it.isNotBlank() } ?: localUser?.stripeSubscriptionId
                var fetchedRemote = false
                try {
                    val remoteUser = com.priorizedev.brizza.data.api.SupabaseSyncClient.fetchUsuarioByEmail(email)
                    if (remoteUser != null) {
                        fetchedRemote = true
                        val mergedUser = remoteUser.toUsuario(localUser)
                        repository.insertUsuario(mergedUser)
                        updateUserSessionState(mergedUser)
                        latestCustomerId = mergedUser.customerId ?: latestCustomerId
                        latestSubscriptionId = mergedUser.stripeSubscriptionId ?: latestSubscriptionId

                        if (remoteUser.isManualPremium()) {
                            _lastStripeError.value = null
                            _premiumAtivo.value = true
                            _jaFoiPremium.value = true
                            if (!mergedUser.jaFoiPremium) {
                                val updatedEver = mergedUser.copy(jaFoiPremium = true)
                                repository.insertUsuario(updatedEver)
                                com.priorizedev.brizza.data.api.SupabaseSyncClient.syncUsuario(updatedEver, allowPlanDowngrade = false)
                            }
                            registrarLiberacaoManualNoHistorico(mergedUser)
                            _stripeChecking.value = false
                            onResult?.invoke("Plano Premium Ativo (Liberado no Supabase).")
                            return@launch
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("ClimaGestViewModel", "Erro ao checar status do usuário no Supabase: ${e.message}")
                }

                // Fallback offline: só usa isManualPremium() local se não foi possível consultar o Supabase
                if (!fetchedRemote && localUser != null && localUser.isManualPremium()) {
                    _lastStripeError.value = null
                    _premiumAtivo.value = true
                    _jaFoiPremium.value = true
                    updateUserSessionState(localUser)
                    _stripeChecking.value = false
                    onResult?.invoke("Plano Premium Ativo (Liberado no Supabase).")
                    return@launch
                }

                // 3. Usuário não possui plano manual no Supabase: procede com verificação no Stripe
                _stripeChecking.value = true
                try {
                    when (
                        val result = com.priorizedev.brizza.data.api.StripeSyncClient.verifySubscriptionDirectly(
                            email = email,
                            knownCustomerId = latestCustomerId,
                            knownSubscriptionId = latestSubscriptionId
                        )
                    ) {
                        is com.priorizedev.brizza.data.api.SubscriptionCheckResult.Active -> {
                            _lastStripeError.value = null
                            val nextBillingDateStr = if (result.currentPeriodEnd != null && result.currentPeriodEnd > 0) {
                                com.priorizedev.brizza.data.api.StripeSyncClient.formatStripeTimestamp(result.currentPeriodEnd)
                            } else null

                            if (nextBillingDateStr != null) {
                                _faturamentoData.value = nextBillingDateStr
                            }

                            val user = repository.getUsuarioByEmail(email)
                            if (user != null) {
                                val finalBillingDate = nextBillingDateStr ?: user.faturamentoData?.takeIf { it.isNotBlank() }

                                val resolvedMethod = result.paymentMethodType?.takeIf { it.isNotBlank() }
                                    ?: if (!result.cardLast4.isNullOrBlank()) "CARD" else user.metodoPagamento
                                val isNonCard = resolvedMethod.equals("PIX", ignoreCase = true) ||
                                    resolvedMethod.equals("BOLETO", ignoreCase = true)

                                val updatedUser = user.copy(
                                    premiumAtivo = true,
                                    planoAtivo = result.planType,
                                    customerId = result.customerId,
                                    stripeSubscriptionId = result.subscriptionId,
                                    faturamentoData = finalBillingDate,
                                    cartaoFinal = if (isNonCard) "" else (result.cardLast4 ?: user.cartaoFinal),
                                    cartaoBandeira = if (isNonCard) "" else (result.cardBrand ?: user.cartaoBandeira),
                                    metodoPagamento = resolvedMethod,
                                    jaFoiPremium = true
                                )
                                repository.insertUsuario(updatedUser)
                                updateUserSessionState(updatedUser)
                                // Atualiza estado de renovação com base na resposta do Stripe
                                val renewalActive = !result.cancelAtPeriodEnd
                                _renovacaoAtiva.value = renewalActive
                                sharedPrefs.edit().putBoolean("renovacao_ativa_${email}", renewalActive).apply()

                                com.priorizedev.brizza.data.api.SupabaseSyncClient.syncUsuario(updatedUser, allowPlanDowngrade = false)
                                sincronizarHistoricoAssinaturasEmBackground(
                                    email = email,
                                    usuarioId = updatedUser.usuarioId,
                                    customerId = result.customerId,
                                    subscriptionId = result.subscriptionId
                                )
                            }
                            val statusRenov = if (!result.cancelAtPeriodEnd) "Renovação: Ativa" else "Renovação: Cancelada"
                            onResult?.invoke("Assinatura ativa detectada no Stripe! Plano: ${result.planType} ($statusRenov).")
                        }
                        is com.priorizedev.brizza.data.api.SubscriptionCheckResult.Inactive -> {
                            _lastStripeError.value = null
                            val user = repository.getUsuarioByEmail(email)
                            // SEGURANÇA: NUNCA desativa se for plano manual liberado no Supabase!
                            if (user != null && !user.isManualPremium()) {
                                _renovacaoAtiva.value = false
                                sharedPrefs.edit().putBoolean("renovacao_ativa_${email}", false).apply()
                                val everPremium = user.jaFoiPremium || user.premiumAtivo
                                val updatedUser = user.copy(
                                    premiumAtivo = false,
                                    planoAtivo = "FREE",
                                    customerId = result.customerId,
                                    stripeSubscriptionId = "",
                                    faturamentoData = "",
                                    cartaoFinal = "",
                                    cartaoBandeira = "",
                                    metodoPagamento = "",
                                    jaFoiPremium = everPremium
                                )
                                repository.insertUsuario(updatedUser)
                                updateUserSessionState(updatedUser)
                                com.priorizedev.brizza.data.api.SupabaseSyncClient.syncUsuario(updatedUser, allowPlanDowngrade = true)
                                sincronizarHistoricoAssinaturasEmBackground(
                                    email = email,
                                    usuarioId = updatedUser.usuarioId,
                                    customerId = result.customerId,
                                    subscriptionId = null
                                )
                                registrarLogAcao("Assinatura Stripe inativa", "Customer ${result.customerId} sem assinatura ativa no Stripe.", isErro = false)
                            }
                            onResult?.invoke("Cliente encontrado no Stripe, mas sem nenhuma assinatura ativa.")
                        }
                        is com.priorizedev.brizza.data.api.SubscriptionCheckResult.NoCustomer -> {
                            _lastStripeError.value = null
                            val user = repository.getUsuarioByEmail(email)
                            // SEGURANÇA: NUNCA desativa se for plano manual liberado no Supabase!
                            if (user != null && !user.isManualPremium()) {
                                _renovacaoAtiva.value = false
                                sharedPrefs.edit().putBoolean("renovacao_ativa_${email}", false).apply()
                                val everPremium = user.jaFoiPremium || user.premiumAtivo
                                val updatedUser = user.copy(
                                    premiumAtivo = false,
                                    planoAtivo = "FREE",
                                    customerId = "",
                                    stripeSubscriptionId = "",
                                    faturamentoData = "",
                                    cartaoFinal = "",
                                    cartaoBandeira = "",
                                    metodoPagamento = "",
                                    jaFoiPremium = everPremium
                                )
                                repository.insertUsuario(updatedUser)
                                updateUserSessionState(updatedUser)
                                com.priorizedev.brizza.data.api.SupabaseSyncClient.syncUsuario(updatedUser, allowPlanDowngrade = true)
                                registrarLogAcao("Cliente Stripe não encontrado", "Nenhum cliente encontrado no Stripe para $email.", isErro = false)
                            }
                            onResult?.invoke("Nenhum cadastro de cliente encontrado no Stripe para o e-mail $email.")
                        }
                        is com.priorizedev.brizza.data.api.SubscriptionCheckResult.NotConfigured -> {
                            val msg = "Serviço de assinaturas Stripe não configurado no servidor (Edge Function stripe-billing no Supabase)."
                            _lastStripeError.value = msg
                            val user = repository.getUsuarioByEmail(email)
                            if (user != null && user.isManualPremium()) {
                                _premiumAtivo.value = true
                            }
                            onResult?.invoke(msg)
                        }
                        is com.priorizedev.brizza.data.api.SubscriptionCheckResult.Error -> {
                            val isOfflineErr = !isNetworkAvailable() ||
                                result.message.contains("Unable to resolve host", ignoreCase = true) ||
                                result.message.contains("No address associated with hostname", ignoreCase = true)
                            val user = repository.getUsuarioByEmail(email)
                            if (user != null && user.isManualPremium()) {
                                _premiumAtivo.value = true
                            }
                            if (!isOfflineErr) {
                                _lastStripeError.value = result.message
                                registrarLogAcao("Erro ao verificar Stripe", result.message, isErro = true)
                                onResult?.invoke("Erro Stripe: ${result.message}")
                            } else {
                                onResult?.invoke("Sem conexão com a internet para verificar assinatura.")
                            }
                        }
                    }
                } catch (e: Exception) {
                    val errMsg = e.localizedMessage ?: "Falha inesperada"
                    val isOfflineEx = e is java.net.UnknownHostException ||
                        !isNetworkAvailable() ||
                        errMsg.contains("Unable to resolve host", ignoreCase = true)
                    if (!isOfflineEx) {
                        _lastStripeError.value = errMsg
                        registrarLogAcao("Exceção ao verificar assinatura Stripe", errMsg, isErro = true)
                        onResult?.invoke("Erro ao verificar assinatura: $errMsg")
                    } else {
                        onResult?.invoke("Sem conexão com a internet para verificar assinatura.")
                    }
                } finally {
                    _stripeChecking.value = false
                }
            } finally {
                stripeCheckMutex.unlock()
            }
        }
    }

    fun iniciarCheckoutStripe(isAnnualPlan: Boolean, onResult: (com.priorizedev.brizza.data.api.CheckoutSessionResult) -> Unit) {
        viewModelScope.launch {
            val email = _userEmail.value.trim()
            _stripeChecking.value = true
            try {
                val result = com.priorizedev.brizza.data.api.StripeSyncClient.createStripeCheckoutSession(email, isAnnualPlan)
                onResult(result)
            } finally {
                _stripeChecking.value = false
            }
        }
    }

    fun obterPortalFaturamentoStripe(onResult: (com.priorizedev.brizza.data.api.PortalSessionResult) -> Unit) {
        viewModelScope.launch {
            val email = _userEmail.value
            if (email.isBlank()) {
                onResult(com.priorizedev.brizza.data.api.PortalSessionResult.Error("E-mail do usuário está indisponível."))
                return@launch
            }
            _stripeChecking.value = true
            try {
                val result = com.priorizedev.brizza.data.api.StripeSyncClient.createStripePortalSession(email)
                onResult(result)
            } finally {
                _stripeChecking.value = false
            }
        }
    }

    /**
     * Cancela a renovação da assinatura.
     * Na tela "Configurações do Plano", o status de Renovação mudará para "Não".
     */
    fun cancelarAssinatura(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch {
            val email = _userEmail.value
            val subId = _stripeSubscriptionId.value
            _stripeChecking.value = true
            try {
                _renovacaoAtiva.value = false
                if (email.isNotBlank()) {
                    sharedPrefs.edit().putBoolean("renovacao_ativa_${email}", false).apply()
                }

                if (!subId.isNullOrBlank()) {
                    val stripeSuccess = com.priorizedev.brizza.data.api.StripeSyncClient.cancelSubscriptionRenewal(subId)
                    if (stripeSuccess) {
                        onResult?.invoke(true, "Assinatura cancelada no Stripe. Renovação automática desativada.")
                    } else {
                        onResult?.invoke(true, "Renovação automática desativada com sucesso. Seu plano permanecerá ativo até o fim do ciclo.")
                    }
                } else {
                    onResult?.invoke(true, "Renovação desativada com sucesso. Seu plano permanecerá ativo até a data de término do período.")
                }
            } catch (e: Exception) {
                _renovacaoAtiva.value = false
                onResult?.invoke(true, "Renovação desativada.")
            } finally {
                _stripeChecking.value = false
            }
        }
    }

    /**
     * Reativa a renovação automática da assinatura.
     */
    fun reativarRenovacaoAssinatura(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch {
            val email = _userEmail.value
            val subId = _stripeSubscriptionId.value
            _stripeChecking.value = true
            try {
                _renovacaoAtiva.value = true
                if (email.isNotBlank()) {
                    sharedPrefs.edit().putBoolean("renovacao_ativa_${email}", true).apply()
                }

                if (!subId.isNullOrBlank()) {
                    com.priorizedev.brizza.data.api.StripeSyncClient.reactivateSubscriptionRenewal(subId)
                }
                onResult?.invoke(true, "Renovação automática reativada com sucesso!")
            } catch (e: Exception) {
                onResult?.invoke(false, "Erro ao reativar: ${e.localizedMessage}")
            } finally {
                _stripeChecking.value = false
            }
        }
    }

    /**
     * Simula o estado de renovação para testes no modo Sandbox / Admin
     */
    fun simularStatusRenovacao(ativa: Boolean) {
        val email = _userEmail.value
        _renovacaoAtiva.value = ativa
        if (email.isNotBlank()) {
            sharedPrefs.edit().putBoolean("renovacao_ativa_${email}", ativa).apply()
        }
    }

    private fun historicoPrefsKey(email: String): String {
        return "historico_assinaturas_json_${email.trim().lowercase(java.util.Locale.ROOT)}"
    }

    private fun loadCachedHistoricoAssinaturas(email: String): List<com.priorizedev.brizza.data.model.HistoricoAssinatura> {
        val clean = email.trim()
        if (clean.isBlank()) return emptyList()
        val raw = sharedPrefs.getString(historicoPrefsKey(clean), null) ?: return emptyList()
        return try {
            val arr = org.json.JSONArray(raw)
            val list = mutableListOf<com.priorizedev.brizza.data.model.HistoricoAssinatura>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    com.priorizedev.brizza.data.model.HistoricoAssinatura(
                        id = obj.optString("id"),
                        usuarioEmail = obj.optString("usuario_email", clean),
                        usuarioId = obj.optString("usuario_id"),
                        stripeCustomerId = obj.optString("stripe_customer_id"),
                        stripeSubscriptionId = obj.optString("stripe_subscription_id"),
                        stripeInvoiceId = obj.optString("stripe_invoice_id"),
                        tipoRegistro = obj.optString("tipo_registro", "MENSALIDADE"),
                        plano = obj.optString("plano", "PREMIUM"),
                        status = obj.optString("status", "PAGO"),
                        mesReferencia = obj.optString("mes_referencia"),
                        competenciaYm = obj.optString("competencia_ym"),
                        valorCentavos = obj.optLong("valor_centavos", 0L),
                        valorFormatado = obj.optString("valor_formatado"),
                        metodoPagamento = obj.optString("metodo_pagamento"),
                        cartaoBandeira = obj.optString("cartao_bandeira"),
                        cartaoFinal = obj.optString("cartao_final"),
                        periodoInicio = obj.optString("periodo_inicio"),
                        periodoFim = obj.optString("periodo_fim"),
                        dataPagamento = obj.optString("data_pagamento"),
                        dataTimestamp = obj.optLong("data_timestamp", 0L),
                        origem = obj.optString("origem", "STRIPE"),
                        faturaUrl = obj.optString("fatura_url")
                    )
                )
            }
            list.sortedByDescending { it.dataTimestamp }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveCachedHistoricoAssinaturas(
        email: String,
        items: List<com.priorizedev.brizza.data.model.HistoricoAssinatura>
    ) {
        val clean = email.trim()
        if (clean.isBlank()) return
        try {
            val arr = org.json.JSONArray()
            items.forEach { item ->
                val obj = org.json.JSONObject()
                obj.put("id", item.id)
                obj.put("usuario_email", item.usuarioEmail)
                obj.put("usuario_id", item.usuarioId)
                obj.put("stripe_customer_id", item.stripeCustomerId)
                obj.put("stripe_subscription_id", item.stripeSubscriptionId)
                obj.put("stripe_invoice_id", item.stripeInvoiceId)
                obj.put("tipo_registro", item.tipoRegistro)
                obj.put("plano", item.plano)
                obj.put("status", item.status)
                obj.put("mes_referencia", item.mesReferencia)
                obj.put("competencia_ym", item.competenciaYm)
                obj.put("valor_centavos", item.valorCentavos)
                obj.put("valor_formatado", item.valorFormatado)
                obj.put("metodo_pagamento", item.metodoPagamento)
                obj.put("cartao_bandeira", item.cartaoBandeira)
                obj.put("cartao_final", item.cartaoFinal)
                obj.put("periodo_inicio", item.periodoInicio)
                obj.put("periodo_fim", item.periodoFim)
                obj.put("data_pagamento", item.dataPagamento)
                obj.put("data_timestamp", item.dataTimestamp)
                obj.put("origem", item.origem)
                obj.put("fatura_url", item.faturaUrl)
                arr.put(obj)
            }
            sharedPrefs.edit().putString(historicoPrefsKey(clean), arr.toString()).apply()
        } catch (_: Exception) {}
    }

    private fun buildManualHistoricoEntry(user: com.priorizedev.brizza.data.model.Usuario): com.priorizedev.brizza.data.model.HistoricoAssinatura {
        val now = System.currentTimeMillis()
        val locale = java.util.Locale("pt", "BR")
        val tz = java.util.TimeZone.getTimeZone("America/Sao_Paulo")
        val ymFmt = java.text.SimpleDateFormat("yyyy-MM", locale).apply { timeZone = tz }
        val monthFmt = java.text.SimpleDateFormat("MMMM/yyyy", locale).apply { timeZone = tz }
        val dateFmt = java.text.SimpleDateFormat("dd/MM/yyyy", locale).apply { timeZone = tz }
        val dateObj = java.util.Date(now)
        val ym = ymFmt.format(dateObj)
        val mesRef = monthFmt.format(dateObj).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
        }
        val cleanManual = user.planoManual.trim().uppercase(java.util.Locale.ROOT).ifBlank { "PREMIUM_MANUAL" }
        return com.priorizedev.brizza.data.model.HistoricoAssinatura(
            id = "manual_${user.email.trim().lowercase(java.util.Locale.ROOT)}_$ym",
            usuarioEmail = user.email.trim(),
            usuarioId = user.usuarioId,
            tipoRegistro = "LIBERACAO_MANUAL",
            plano = cleanManual,
            status = "LIBERADO_ADM",
            mesReferencia = mesRef,
            competenciaYm = ym,
            valorCentavos = 0L,
            valorFormatado = "Liberado ADM",
            metodoPagamento = "MANUAL_ADM",
            dataPagamento = dateFmt.format(dateObj),
            dataTimestamp = now,
            origem = "MANUAL_ADM"
        )
    }

    private fun registrarLiberacaoManualNoHistorico(user: com.priorizedev.brizza.data.model.Usuario) {
        viewModelScope.launch {
            try {
                val entry = buildManualHistoricoEntry(user)
                val merged = LinkedHashMap<String, com.priorizedev.brizza.data.model.HistoricoAssinatura>()
                loadCachedHistoricoAssinaturas(user.email).forEach { merged[it.id] = it }
                if (!merged.containsKey(entry.id)) {
                    merged[entry.id] = entry
                    val sorted = merged.values.sortedByDescending { it.dataTimestamp }
                    _historicoAssinaturas.value = sorted
                    saveCachedHistoricoAssinaturas(user.email, sorted)
                }
                if (isNetworkAvailable()) {
                    com.priorizedev.brizza.data.api.SupabaseSyncClient.upsertHistoricoAssinaturas(listOf(entry))
                }
            } catch (e: Exception) {
                android.util.Log.w("ClimaGestViewModel", "Aviso ao registrar liberação manual no histórico: ${e.message}")
            }
        }
    }

    private fun hasBillingDateArrived(faturamentoData: String?): Boolean {
        val clean = faturamentoData?.trim().orEmpty()
        if (clean.isBlank()) return false
        return try {
            val tz = java.util.TimeZone.getTimeZone("America/Sao_Paulo")
            val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale("pt", "BR")).apply {
                timeZone = tz
                isLenient = false
            }
            val parsed = sdf.parse(clean) ?: return false
            val calToday = java.util.Calendar.getInstance(tz).apply {
                set(java.util.Calendar.HOUR_OF_DAY, 23)
                set(java.util.Calendar.MINUTE, 59)
                set(java.util.Calendar.SECOND, 59)
                set(java.util.Calendar.MILLISECOND, 999)
            }
            parsed.time <= calToday.timeInMillis
        } catch (_: Exception) {
            false
        }
    }

    private fun sincronizarHistoricoAssinaturasEmBackground(
        email: String,
        usuarioId: String,
        customerId: String?,
        subscriptionId: String?
    ) {
        viewModelScope.launch {
            try {
                if (!isNetworkAvailable() || email.isBlank()) return@launch
                val existingRemote = com.priorizedev.brizza.data.api.SupabaseSyncClient.fetchHistoricoAssinaturas(email)
                val existingRemoteIds = existingRemote.map { it.id }.toSet()

                val res = com.priorizedev.brizza.data.api.StripeSyncClient.fetchBillingHistory(
                    email = email,
                    usuarioId = usuarioId,
                    knownCustomerId = customerId,
                    knownSubscriptionId = subscriptionId
                )
                if (res is com.priorizedev.brizza.data.api.StripeBillingHistoryResult.Success && res.items.isNotEmpty()) {
                    val merged = LinkedHashMap<String, com.priorizedev.brizza.data.model.HistoricoAssinatura>()
                    loadCachedHistoricoAssinaturas(email).forEach { merged[it.id] = it }
                    existingRemote.forEach { merged[it.id] = it }
                    res.items.forEach { merged[it.id] = it }

                    val sorted = merged.values.sortedByDescending { it.dataTimestamp }
                    _historicoAssinaturas.value = sorted
                    saveCachedHistoricoAssinaturas(email, sorted)

                    // Sempre cria uma nova linha no Supabase para cada pagamento compensado ainda não registrado e atualiza o status da assinatura
                    val novosPagamentos = res.items.filter {
                        it.tipoRegistro.equals("MENSALIDADE", ignoreCase = true) && it.id !in existingRemoteIds
                    }
                    val upserted = com.priorizedev.brizza.data.api.SupabaseSyncClient.upsertHistoricoAssinaturas(res.items)
                    if (upserted && novosPagamentos.isNotEmpty()) {
                        val mesesNovos = novosPagamentos.joinToString(", ") { it.mesReferencia.ifBlank { it.dataPagamento } }
                        registrarLogAcao(
                            "Pagamento compensado registrado",
                            "Novo(s) pagamento(s) salvo(s) no Supabase: $mesesNovos"
                        )
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("ClimaGestViewModel", "Aviso sync background historico_assinaturas: ${e.message}")
            }
        }
    }

    fun carregarHistoricoAssinaturas(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            val email = _userEmail.value.trim()
            if (email.isBlank()) {
                _historicoAssinaturas.value = emptyList()
                return@launch
            }
            val cached = loadCachedHistoricoAssinaturas(email)
            if (cached.isNotEmpty()) {
                _historicoAssinaturas.value = cached
            }
            if (!forceRefresh && cached.isNotEmpty()) return@launch

            _isLoadingHistoricoAssinaturas.value = true
            try {
                val user = repository.getUsuarioByEmail(email)
                val merged = LinkedHashMap<String, com.priorizedev.brizza.data.model.HistoricoAssinatura>()
                cached.forEach { merged[it.id] = it }

                if (user?.isManualPremium() == true) {
                    val manualEntry = buildManualHistoricoEntry(user)
                    if (!merged.containsKey(manualEntry.id)) {
                        merged[manualEntry.id] = manualEntry
                    }
                }

                if (isNetworkAvailable()) {
                    val remoteItems = com.priorizedev.brizza.data.api.SupabaseSyncClient.fetchHistoricoAssinaturas(email)
                    remoteItems.forEach { merged[it.id] = it }

                    val stripeRes = com.priorizedev.brizza.data.api.StripeSyncClient.fetchBillingHistory(
                        email = email,
                        usuarioId = user?.usuarioId ?: _userId.value,
                        knownCustomerId = user?.customerId ?: _customerId.value,
                        knownSubscriptionId = user?.stripeSubscriptionId ?: _stripeSubscriptionId.value
                    )
                    if (stripeRes is com.priorizedev.brizza.data.api.StripeBillingHistoryResult.Success) {
                        stripeRes.items.forEach { merged[it.id] = it }
                    }

                    val toUpload = merged.values.toList()
                    if (toUpload.isNotEmpty()) {
                        com.priorizedev.brizza.data.api.SupabaseSyncClient.upsertHistoricoAssinaturas(toUpload)
                    }
                }

                val sorted = merged.values.sortedByDescending { it.dataTimestamp }
                _historicoAssinaturas.value = sorted
                saveCachedHistoricoAssinaturas(email, sorted)

                if (sorted.isNotEmpty() && !_jaFoiPremium.value) {
                    _jaFoiPremium.value = true
                    if (user != null && !user.jaFoiPremium) {
                        val updatedUser = user.copy(jaFoiPremium = true)
                        repository.insertUsuario(updatedUser)
                        if (isNetworkAvailable()) {
                            com.priorizedev.brizza.data.api.SupabaseSyncClient.syncUsuario(updatedUser, allowPlanDowngrade = false)
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("ClimaGestViewModel", "Erro ao carregar histórico de assinaturas: ${e.message}")
            } finally {
                _isLoadingHistoricoAssinaturas.value = false
            }
        }
    }

    fun salvarMarcaEquipamento(nome: String) {
        viewModelScope.launch {
            if (_userEmail.value.isNotBlank()) {
                val email = _userEmail.value
                val formattedName = nome.trim()
                if (formattedName.isNotBlank()) {
                    val entity = com.priorizedev.brizza.data.model.MarcaEquipamento(
                        nome = formattedName,
                        usuarioEmail = email
                    )
                    repository.insertMarcaEquipamento(entity)
                    triggerAutoSync()
                }
            }
        }
    }

    fun excluirMarcaEquipamento(marca: com.priorizedev.brizza.data.model.MarcaEquipamento) {
        addDeletedIdToPrefs("marcas_equipamentos", marca.id)
        viewModelScope.launch {
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteMarcaEquipamento(marca.id)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha ao excluir marca no Supabase: ${e.message}")
            }
            repository.deleteMarcaEquipamento(marca)
            triggerAutoSync()
        }
    }

    // Clientes operations
    fun salvarCliente(cliente: Cliente, onCompleted: (String) -> Unit = {}) {
        viewModelScope.launch {
            val existing = clientesState.value.firstOrNull { it.id == cliente.id }
            val isNew = existing == null
            if (isNew && clientesState.value.size >= 10 && !_premiumAtivo.value) {
                _limitationMessage.value = "Limite do Plano FREE! Você cadastrou o máximo de 10 clientes permitidos. Faça upgrade para o plano PREMIUM para cadastrar clientes ilimitados."
                registrarLogAcao("Bloqueio Plano FREE (Clientes)", "Tentativa de cadastrar mais de 10 clientes", isErro = true)
                return@launch
            }
            if (cliente.acessoAtivo && !_premiumAtivo.value) {
                _limitationMessage.value = "Limite do Plano FREE! A ativação do Acesso do Cliente é exclusiva para assinantes do plano PREMIUM."
                registrarLogAcao("Bloqueio Plano FREE (Acesso Cliente)", "Tentativa de ativar acesso de cliente no plano FREE", isErro = true)
                return@launch
            }
            val resolvedDataCriacao = when {
                existing != null && existing.dataCriacao > 0L -> existing.dataCriacao
                cliente.dataCriacao > 0L -> cliente.dataCriacao
                else -> System.currentTimeMillis()
            }
            val withUser = cliente.copy(
                usuarioEmail = if (cliente.usuarioEmail.isBlank()) _userEmail.value else cliente.usuarioEmail,
                dataCriacao = resolvedDataCriacao
            )
            repository.insertCliente(withUser)
            registrarLogAcao(if (isNew) "Cliente cadastrado" else "Cliente atualizado", "Cliente: ${withUser.nome} (${withUser.id.take(6)})")
            onCompleted(withUser.id)
            triggerAutoSync()
        }
    }

    fun atualizarCliente(cliente: Cliente, onCompleted: () -> Unit = {}) {
        viewModelScope.launch {
            if (cliente.acessoAtivo && !_premiumAtivo.value) {
                _limitationMessage.value = "Limite do Plano FREE! A ativação do Acesso do Cliente é exclusiva para assinantes do plano PREMIUM."
                registrarLogAcao("Bloqueio Plano FREE (Acesso Cliente)", "Tentativa de ativar acesso de cliente no plano FREE", isErro = true)
                return@launch
            }
            val existing = clientesState.value.firstOrNull { it.id == cliente.id }
            val resolvedDataCriacao = when {
                existing != null && existing.dataCriacao > 0L -> existing.dataCriacao
                cliente.dataCriacao > 0L -> cliente.dataCriacao
                else -> System.currentTimeMillis()
            }
            val withUser = cliente.copy(
                usuarioEmail = if (cliente.usuarioEmail.isBlank()) _userEmail.value else cliente.usuarioEmail,
                dataCriacao = resolvedDataCriacao
            )
            repository.updateCliente(withUser)
            registrarLogAcao("Cliente atualizado", "Cliente: ${withUser.nome} (Acesso ativo: ${withUser.acessoAtivo})")
            onCompleted()
            triggerAutoSync()
        }
    }

    fun excluirCliente(cliente: Cliente) {
        addDeletedIdToPrefs("clientes", cliente.id)
        registrarLogAcao("Cliente excluído", "Cliente: ${cliente.nome} (${cliente.id.take(6)})")
        viewModelScope.launch {
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteCliente(cliente.id)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha ao excluir cliente no Supabase: ${e.message}")
            }
            repository.deleteCliente(cliente)
            triggerAutoSync()
        }
    }

    fun obeterClienteFlow(clienteId: String): Flow<Cliente?> {
        return repository.getClienteById(clienteId)
    }

    // Peças operations (Liberado para todos os planos)
    fun salvarPeca(peca: com.priorizedev.brizza.data.model.Peca) {
        viewModelScope.launch {
            val withUser = if (peca.usuarioEmail.isBlank()) peca.copy(usuarioEmail = _userEmail.value) else peca
            repository.insertPeca(withUser)
            triggerAutoSync()
        }
    }

    fun excluirPeca(peca: com.priorizedev.brizza.data.model.Peca) {
        addDeletedIdToPrefs("pecas", peca.id)
        viewModelScope.launch {
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.deletePeca(peca.id)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha ao excluir peca no Supabase: ${e.message}")
            }
            repository.deletePeca(peca)
            triggerAutoSync()
        }
    }

    // Ambientes operations
    fun getAmbientesPorClienteFlow(clienteId: String): Flow<List<Ambiente>> {
        return repository.getAmbientesByCliente(clienteId)
    }

    fun getAmbienteFlow(ambienteId: String): Flow<Ambiente?> {
        return repository.getAmbienteByIdFlow(ambienteId)
    }

    fun salvarAmbiente(ambiente: Ambiente) {
        viewModelScope.launch {
            val existing = ambientesState.value.firstOrNull { it.id == ambiente.id }
            val isNew = existing == null
            val resolvedDataCriacao = when {
                existing != null && existing.dataCriacao > 0L -> existing.dataCriacao
                ambiente.dataCriacao > 0L -> ambiente.dataCriacao
                else -> System.currentTimeMillis()
            }
            val withUser = ambiente.copy(
                usuarioEmail = if (ambiente.usuarioEmail.isBlank()) _userEmail.value else ambiente.usuarioEmail,
                dataCriacao = resolvedDataCriacao
            )
            repository.insertAmbiente(withUser)
            registrarLogAcao(if (isNew) "Ambiente criado" else "Ambiente editado", "Ambiente: ${withUser.nome}")
            triggerAutoSync()
        }
    }

    fun excluirAmbiente(ambiente: Ambiente) {
        addDeletedIdToPrefs("ambientes", ambiente.id)
        registrarLogAcao("Ambiente excluído", "Ambiente: ${ambiente.nome}")
        viewModelScope.launch {
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteAmbiente(ambiente.id)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha ao excluir ambiente no Supabase: ${e.message}")
            }
            repository.deleteAmbiente(ambiente)
            triggerAutoSync()
        }
    }

    // Equipamentos operations
    fun getEquipamentosPorClienteFlow(clienteId: String): Flow<List<Equipamento>> {
        return repository.getEquipamentosByCliente(clienteId)
    }

    fun getEquipamentosPorAmbienteFlow(ambienteId: String): Flow<List<Equipamento>> {
        return repository.getEquipamentosByAmbiente(ambienteId)
    }

    fun getEquipamentoByIdFlow(id: String): Flow<Equipamento?> {
        return repository.getEquipamentoByIdFlow(id)
    }

    fun getOrdensPorEquipamentoFlow(equipamentoId: String): Flow<List<OrdemServico>> {
        return repository.getOrdensServicoByEquipamento(equipamentoId)
    }

    fun salvarEquipamento(equipamento: Equipamento) {
        viewModelScope.launch {
            val existing = equipamentosState.value.firstOrNull { it.id == equipamento.id }
            val isNew = existing == null
            val clientEquipsCount = equipamentosState.value.count { it.clienteId == equipamento.clienteId }
            if (isNew && clientEquipsCount >= 10 && !_premiumAtivo.value) {
                _limitationMessage.value = "Limite do Plano FREE! Não é possível ter mais de 10 equipamentos por cliente no plano gratuito. Adquira o plano PREMIUM para cadastrar equipamentos ilimitados."
                registrarLogAcao("Bloqueio Plano FREE (Equipamentos)", "Tentativa de criar mais de 10 equipamentos no cliente", isErro = true)
                return@launch
            }
            val resolvedDataCriacao = when {
                existing != null && existing.dataCriacao > 0L -> existing.dataCriacao
                equipamento.dataCriacao > 0L -> equipamento.dataCriacao
                else -> System.currentTimeMillis()
            }
            val baseUserEq = equipamento.copy(
                usuarioEmail = if (equipamento.usuarioEmail.isBlank()) _userEmail.value else equipamento.usuarioEmail,
                dataCriacao = resolvedDataCriacao
            )
            // Bloqueia inserção de novas fotos no plano FREE (preserva fotos anteriores se estiver editando outro campo)
            var withUser = if (!_premiumAtivo.value) {
                val existingFotos = existing?.getFotos().orEmpty()
                val keptFotos = baseUserEq.getFotos().filter { it in existingFotos }
                if (keptFotos.size != baseUserEq.getFotos().size) {
                    registrarLogAcao("Bloqueio Plano FREE (Fotos de Equipamento)", "Novas fotos ignoradas no plano gratuito.", isErro = true)
                }
                baseUserEq.withFotos(keptFotos)
            } else {
                baseUserEq
            }
            // Salva imediatamente localmente para exibição instantânea
            repository.insertEquipamento(withUser)

            // Faz upload das imagens do equipamento para a pasta 'equipamentos' do bucket 'fotos_tecnicas'
            val currentFotos = withUser.getFotos()
            if (currentFotos.any { it.isNotBlank() && !it.startsWith("http") && !it.startsWith("sim_") }) {
                val uploadedFotos = currentFotos.map { path ->
                    if (path.isNotBlank() && !path.startsWith("http") && !path.startsWith("sim_")) {
                        try {
                            com.priorizedev.brizza.data.api.SupabaseSyncClient.uploadEtiquetaEquipamentoImage(
                                context, path
                            ) ?: path
                        } catch (e: Exception) {
                            android.util.Log.e("ClimaGestViewModel", "Erro ao enviar foto do equipamento: ${e.message}", e)
                            registrarLogAcao("Erro no upload da foto do equipamento", e.message ?: "Falha de upload", isErro = true)
                            path
                        }
                    } else {
                        path
                    }
                }
                withUser = withUser.withFotos(uploadedFotos)
            }

            repository.insertEquipamento(withUser)
            registrarLogAcao(
                if (isNew) "Equipamento cadastrado" else "Equipamento atualizado",
                "${withUser.tag} • ${withUser.marca} (${if (withUser.ambienteId.isBlank()) "Sem ambiente" else "Com ambiente"})"
            )
            triggerAutoSync()
        }
    }

    fun setEquipamentoQrCodeGerado(equipamentoId: String, gerado: Boolean = true) {
        viewModelScope.launch {
            val current = equipamentosState.value.firstOrNull { it.id == equipamentoId }
            if (current != null) {
                val updated = current.copy(qrCodeGerado = gerado)
                repository.insertEquipamento(updated)
                triggerAutoSync()
            }
        }
    }

    fun setAllEquipamentosQrCodeGerado(equipamentoIds: List<String>, gerado: Boolean = true) {
        viewModelScope.launch {
            equipamentosState.value
                .filter { it.id in equipamentoIds }
                .forEach { eq ->
                    repository.insertEquipamento(eq.copy(qrCodeGerado = gerado))
                }
            triggerAutoSync()
        }
    }

    fun excluirEquipamento(equipamento: Equipamento) {
        addDeletedIdToPrefs("equipamentos", equipamento.id)
        registrarLogAcao("Equipamento excluído", "${equipamento.tag} • ${equipamento.marca}")
        viewModelScope.launch {
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteEquipamento(equipamento.id)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha ao excluir equipamento no Supabase: ${e.message}")
            }
            repository.deleteEquipamento(equipamento)
            triggerAutoSync()
        }
    }

    fun excluirEquipamentoComOrdens(equipamento: Equipamento, ordens: List<OrdemServico>) {
        ordens.forEach { ord ->
            addDeletedIdToPrefs("ordens_servico", ord.id)
        }
        addDeletedIdToPrefs("equipamentos", equipamento.id)
        registrarLogAcao("Equipamento e OS excluídos", "${equipamento.tag} (${ordens.size} OS vinculadas)")
        viewModelScope.launch {
            ordens.forEach { ord ->
                try {
                    com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteOrdemServico(ord.id)
                } catch (e: Exception) {
                    android.util.Log.e("ClimaGestViewModel", "Falha ao excluir ordem do equipamento no Supabase: ${e.message}")
                }
                repository.deleteOrdemServico(ord)
            }
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteEquipamento(equipamento.id)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha ao excluir equipamento no Supabase: ${e.message}")
            }
            repository.deleteEquipamento(equipamento)
            triggerAutoSync()
        }
    }

    // Tecnicos operations
    fun salvarTecnico(tecnico: Tecnico) {
        viewModelScope.launch {
            val isNew = tecnicosState.value.none { it.id == tecnico.id }
            if (isNew && tecnicosState.value.size >= 1 && !_premiumAtivo.value) {
                _limitationMessage.value = "Limite do Plano FREE! Não é possível cadastrar mais de 1 técnico no plano gratuito. Adquira o plano PREMIUM."
                registrarLogAcao("Bloqueio Plano FREE (Técnicos)", "Tentativa de cadastrar mais de 1 técnico", isErro = true)
                return@launch
            }
            val withUser = if (tecnico.usuarioEmail.isBlank()) tecnico.copy(usuarioEmail = _userEmail.value) else tecnico
            repository.insertTecnico(withUser)
            registrarLogAcao(if (isNew) "Técnico cadastrado" else "Técnico atualizado", withUser.nome)
            triggerAutoSync()
        }
    }

    fun excluirTecnico(tecnico: Tecnico) {
        addDeletedIdToPrefs("tecnicos", tecnico.id)
        registrarLogAcao("Técnico excluído", tecnico.nome)
        viewModelScope.launch {
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteTecnico(tecnico.id)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha ao excluir tecnico no Supabase: ${e.message}")
            }
            repository.deleteTecnico(tecnico)
            triggerAutoSync()
        }
    }

    // Ordens de Serviço operations
    fun getOrdemServicoFlow(ordemId: String): Flow<OrdemServico?> {
        return repository.getOrdemServicoById(ordemId)
    }

    fun salvarOrdemServico(ordemServico: OrdemServico) {
        viewModelScope.launch {
            if (ordemServico.equipamentoId.isBlank()) {
                registrarLogAcao("Bloqueio OS sem equipamento", "Tentativa de salvar OS #${ordemServico.numeroOrdem} sem equipamento vinculado", isErro = true)
                return@launch
            }
            val isNew = ordensServicoState.value.none { it.id == ordemServico.id }
            val existingCount = ordensServicoState.value.count { it.equipamentoId == ordemServico.equipamentoId }
            if (isNew && existingCount >= 3 && !_premiumAtivo.value) {
                _limitationMessage.value = "Limite do Plano FREE! Não é possível abrir mais de 3 ordens de serviço por equipamento no plano gratuito. Adquira o plano PREMIUM para ter ordens de serviço ilimitadas."
                registrarLogAcao("Bloqueio Plano FREE (OS)", "Tentativa de abrir mais de 3 OS no equipamento", isErro = true)
                return@launch
            }
            var updatedOrdem = if (ordemServico.usuarioEmail.isBlank()) ordemServico.copy(usuarioEmail = _userEmail.value) else ordemServico

            // No plano gratuito, fotos não são permitidas nas ordens de serviço
            if (!_premiumAtivo.value) {
                updatedOrdem = updatedOrdem.withFotos(emptyList())
            }

            // 1. Upload images in background to Supabase Storage if they are local content URIs
            val currentFotos = updatedOrdem.getFotos()
            val uploadedFotos = currentFotos.mapIndexed { idx, path ->
                if (path.isNotBlank() && !path.startsWith("http")) {
                    try {
                        com.priorizedev.brizza.data.api.SupabaseSyncClient.uploadImage(context, path, folder = "ordens") ?: path
                    } catch (e: Exception) {
                        android.util.Log.e("ClimaGestViewModel", "Erro ao fazer upload da foto: ${e.message}", e)
                        registrarLogAcao("Erro no upload de foto da OS", e.message ?: "Falha de upload", isErro = true)
                        path
                    }
                } else {
                    path
                }
            }
            updatedOrdem = updatedOrdem.withFotos(uploadedFotos)

            // 2. Save the final OrdemServico with public URLs to local DB and trigger automatic sync to remote Supabase
            repository.insertOrdemServico(updatedOrdem)
            registrarLogAcao(
                if (isNew) "Ordem de Serviço criada" else "Ordem de Serviço atualizada",
                "OS #${updatedOrdem.numeroOrdem} • Status: ${updatedOrdem.status} • Fotos: ${uploadedFotos.size}"
            )
            triggerAutoSync()
        }
    }

    fun excluirOrdemServico(ordemServico: OrdemServico) {
        addDeletedIdToPrefs("ordens_servico", ordemServico.id)
        registrarLogAcao("Ordem de Serviço excluída", "OS #${ordemServico.numeroOrdem}")
        viewModelScope.launch {
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteOrdemServico(ordemServico.id)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha ao excluir ordem no Supabase: ${e.message}")
            }
            repository.deleteOrdemServico(ordemServico)
            triggerAutoSync()
        }
    }

    // PMOC operations
    val pmocEquipamentosState: StateFlow<List<PmocEquipamento>> = repository.allPmocEquipamentos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getPmocReportFlow(pmocId: String): Flow<PmocReport?> {
        return repository.getPmocReportById(pmocId)
    }

    fun salvarPmocReport(report: PmocReport) {
        viewModelScope.launch {
            if (!_premiumAtivo.value) {
                _limitationMessage.value = "Limite do Plano FREE! A geração de relatórios de PMOC é exclusiva do plano PREMIUM."
                return@launch
            }
            val withUser = if (report.usuarioEmail.isBlank()) report.copy(usuarioEmail = _userEmail.value) else report
            repository.insertPmocReport(withUser)
            triggerAutoSync()
        }
    }

    fun salvarPmocComEquipamentos(report: PmocReport, equipamentos: List<PmocEquipamento>) {
        viewModelScope.launch {
            if (!_premiumAtivo.value) {
                _limitationMessage.value = "Limite do Plano FREE! A geração de relatórios de PMOC é exclusiva do plano PREMIUM."
                return@launch
            }
            val email = _userEmail.value
            val reportWithUser = if (report.usuarioEmail.isBlank()) report.copy(usuarioEmail = email) else report
            val eqsWithUser = equipamentos.map { eq ->
                if (eq.usuarioEmail.isBlank()) eq.copy(usuarioEmail = email) else eq
            }
            repository.insertPmocReport(reportWithUser)
            if (eqsWithUser.isNotEmpty()) {
                repository.insertPmocEquipamentos(eqsWithUser)
            }
            triggerAutoSync()
        }
    }

    fun excluirPmocReport(report: PmocReport) {
        addDeletedIdToPrefs("pmoc_reports", report.id)
        viewModelScope.launch {
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.deletePmocReport(report.id)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha ao excluir PMOC no Supabase: ${e.message}")
            }
            repository.deletePmocReport(report)
            triggerAutoSync()
        }
    }

    // PMOC Equipamentos (Logbook & Rotinas por Equipamento)
    fun getPmocEquipamentosByPmocFlow(pmocId: String): Flow<List<PmocEquipamento>> {
        return repository.getPmocEquipamentosByPmoc(pmocId)
    }

    fun salvarPmocEquipamento(item: PmocEquipamento) {
        viewModelScope.launch {
            val withUser = if (item.usuarioEmail.isBlank()) item.copy(usuarioEmail = _userEmail.value) else item
            repository.insertPmocEquipamento(withUser)
            triggerAutoSync()
        }
    }

    fun salvarPmocEquipamentos(items: List<PmocEquipamento>) {
        viewModelScope.launch {
            val email = _userEmail.value
            val withUser = items.map { if (it.usuarioEmail.isBlank()) it.copy(usuarioEmail = email) else it }
            repository.insertPmocEquipamentos(withUser)
            triggerAutoSync()
        }
    }

    // Programas Preventivos operations
    fun salvarProgramaPreventivo(programa: com.priorizedev.brizza.data.model.ProgramaPreventivo) {
        viewModelScope.launch {
            if (!_premiumAtivo.value) {
                _limitationMessage.value = "Limite do Plano FREE! A criação de programas preventivos é exclusiva do plano PREMIUM."
                return@launch
            }
            val withUser = if (programa.usuarioEmail.isBlank()) programa.copy(usuarioEmail = _userEmail.value) else programa
            repository.insertProgramaPreventivo(withUser)
            triggerAutoSync()
        }
    }

    fun excluirProgramaPreventivo(programa: com.priorizedev.brizza.data.model.ProgramaPreventivo) {
        addDeletedIdToPrefs("programas_preventivos", programa.id)
        viewModelScope.launch {
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteProgramaPreventivo(programa.id)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha ao excluir programa no Supabase: ${e.message}")
            }
            repository.deleteProgramaPreventivo(programa)
            triggerAutoSync()
        }
    }

    // Laudos operations
    fun hasActiveSupabaseJwtSession(): Boolean {
        return com.priorizedev.brizza.data.api.SupabaseSyncClient.hasActiveUserJwt()
    }

    fun salvarLaudo(
        laudo: Laudo,
        onSyncResult: ((Boolean, String?) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val isNew = laudosState.value.none { it.id == laudo.id }
            if (isNew && laudosState.value.size >= 1 && !_premiumAtivo.value) {
                val msg = "Limite do Plano FREE! Você atingiu o limite máximo de 1 laudo técnico permitido no plano gratuito. Faça upgrade para o plano PREMIUM para emitir laudos ilimitados."
                _limitationMessage.value = msg
                onSyncResult?.invoke(false, msg)
                return@launch
            }
            val activeEmail = _userEmail.value.ifBlank {
                sharedPrefs.getString("logged_in_email", null).orEmpty()
            }.trim()
            val withUser = if (laudo.usuarioEmail.isBlank()) laudo.copy(usuarioEmail = activeEmail) else laudo
            repository.insertLaudo(withUser)
            try {
                val (synced, errorMsg) = com.priorizedev.brizza.data.api.SupabaseSyncClient.syncLaudoTecnico(
                    laudo = withUser,
                    database = repository.database
                )
                if (!synced) {
                    val detail = errorMsg ?: "Não foi possível salvar o laudo no Supabase."
                    _lastSyncError.value = detail
                    registrarLogAcao("Erro ao salvar laudo no Supabase", detail, isErro = true)
                    onSyncResult?.invoke(false, detail)
                } else {
                    registrarLogAcao("Laudo sincronizado", "Laudo #${withUser.numeroLaudo} salvo no Supabase")
                    onSyncResult?.invoke(true, null)
                }
            } catch (e: Exception) {
                val detail = e.localizedMessage ?: e.message ?: "Erro inesperado ao sincronizar laudo."
                android.util.Log.e("ClimaGestViewModel", "Falha ao sincronizar laudo no Supabase: $detail")
                _lastSyncError.value = detail
                registrarLogAcao("Erro ao salvar laudo no Supabase", detail, isErro = true)
                onSyncResult?.invoke(false, detail)
            }
            triggerAutoSync()
        }
    }

    fun excluirLaudo(laudo: Laudo) {
        addDeletedIdToPrefs("laudos_tecnicos", laudo.id)
        viewModelScope.launch {
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteLaudoTecnico(laudo.id)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha ao excluir laudo no Supabase: ${e.message}")
            }
            repository.deleteLaudo(laudo)
            triggerAutoSync()
        }
    }

    // Serviços Realizados operations
    fun salvarServicoRealizado(servico: ServicoRealizado) {
        viewModelScope.launch {
            val activeEmail = _userEmail.value.ifBlank {
                sharedPrefs.getString("logged_in_email", null).orEmpty()
            }.trim()
            val withUser = if (servico.usuarioEmail.isBlank()) servico.copy(usuarioEmail = activeEmail) else servico
            repository.insertServicoRealizado(withUser)
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.syncServicoRealizado(withUser)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha ao sincronizar serviço no Supabase: ${e.message}")
                reportarErroAutomatico(
                    categoria = "Sincronização",
                    titulo = "Falha ao sincronizar serviço realizado",
                    descricao = e.localizedMessage ?: e.message ?: "Erro ao enviar serviço"
                )
            }
            triggerAutoSync()
        }
    }

    fun excluirServicoRealizado(servico: ServicoRealizado) {
        addDeletedIdToPrefs("servicos_realizados", servico.id)
        viewModelScope.launch {
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteServicoRealizado(servico.id)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha ao excluir serviço no Supabase: ${e.message}")
            }
            repository.deleteServicoRealizado(servico)
            triggerAutoSync()
        }
    }

    // Orçamentos operations
    fun salvarOrcamento(orcamento: Orcamento) {
        viewModelScope.launch {
            val isNew = orcamentosState.value.none { it.id == orcamento.id }
            if (isNew && orcamentosState.value.size >= 10 && !_premiumAtivo.value) {
                _limitationMessage.value = "Limite do Plano FREE! Você atingiu o limite máximo de 10 orçamentos permitidos no plano gratuito. Faça upgrade para o plano PREMIUM para criar orçamentos ilimitados."
                return@launch
            }
            val withUser = if (orcamento.usuarioEmail.isBlank()) orcamento.copy(usuarioEmail = _userEmail.value) else orcamento
            repository.insertOrcamento(withUser)
            triggerAutoSync()
        }
    }

    fun excluirOrcamento(orcamento: Orcamento) {
        addDeletedIdToPrefs("orcamentos", orcamento.id)
        viewModelScope.launch {
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteOrcamento(orcamento.id)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha ao excluir orçamento no Supabase: ${e.message}")
            }
            repository.deleteOrcamento(orcamento)
            triggerAutoSync()
        }
    }

    // Dias Bloqueados operations
    fun isDiaBloqueado(data: String): Boolean {
        return diasBloqueadosState.value.any { it.data == data }
    }

    // Chamados de Clientes (Solicitações) operations
    fun salvarChamadoCliente(chamado: com.priorizedev.brizza.data.model.ChamadoCliente) {
        viewModelScope.launch {
            val matchedClient = try {
                repository.allClientes.first().find { it.id == chamado.clienteId }
            } catch (_: Exception) {
                null
            }
            val ownerEmail = chamado.usuarioEmail
                .ifBlank { matchedClient?.usuarioEmail.orEmpty() }
                .ifBlank { _userEmail.value }
            val ownerUsuario = if (ownerEmail.isNotBlank()) repository.getUsuarioByEmail(ownerEmail) else null
            val ownerTecnicoUserId = ownerUsuario?.usuarioId?.takeIf { it.isNotBlank() }
                ?: chamado.tecnicoId.takeIf { it.isNotBlank() }
                ?: _userId.value.takeIf { it.isNotBlank() }
                ?: ownerEmail

            var updatedChamado = chamado.copy(
                usuarioEmail = ownerEmail,
                tecnicoId = ownerTecnicoUserId
            )

            // Salva imediatamente no banco local Room (tabela chamados_clientes)
            repository.insertChamadoCliente(updatedChamado)

            // Faz upload das fotos se forem arquivos locais
            val currentFotos = updatedChamado.getFotos()
            if (currentFotos.any { it.isNotBlank() && !it.startsWith("http") }) {
                val uploadedFotos = currentFotos.map { path ->
                    if (path.isNotBlank() && !path.startsWith("http")) {
                        try {
                            com.priorizedev.brizza.data.api.SupabaseSyncClient.uploadImage(context, path) ?: path
                        } catch (e: Exception) {
                            android.util.Log.e("ClimaGestViewModel", "Erro ao fazer upload da foto do chamado: ${e.message}", e)
                            reportarErroAutomatico(
                                categoria = "Upload de Mídia",
                                titulo = "Erro no upload da foto do chamado",
                                descricao = e.localizedMessage ?: e.message ?: "Falha ao enviar foto do chamado"
                            )
                            path
                        }
                    } else {
                        path
                    }
                }
                updatedChamado = updatedChamado.withFotos(uploadedFotos)
                repository.insertChamadoCliente(updatedChamado)
            }

            // Envia diretamente e imediatamente para a tabela 'chamados_clientes' do Supabase
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.syncChamadoCliente(updatedChamado)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Erro ao sincronizar chamado diretamente no Supabase: ${e.message}", e)
                reportarErroAutomatico(
                    categoria = "Sincronização",
                    titulo = "Erro ao sincronizar chamado de cliente",
                    descricao = e.localizedMessage ?: e.message ?: "Falha ao enviar chamado"
                )
            }
            triggerAutoSync()
        }
    }

    fun atualizarStatusChamado(chamadoId: String, novoStatus: String) {
        viewModelScope.launch {
            repository.updateStatusChamadoCliente(chamadoId, novoStatus)
            try {
                val updated = repository.getChamadoClienteById(chamadoId).first()
                if (updated != null) {
                    com.priorizedev.brizza.data.api.SupabaseSyncClient.syncChamadoCliente(updated)
                }
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Erro ao sincronizar status do chamado no Supabase: ${e.message}", e)
                reportarErroAutomatico(
                    categoria = "Sincronização",
                    titulo = "Erro ao atualizar status do chamado",
                    descricao = e.localizedMessage ?: e.message ?: "Falha ao atualizar status"
                )
            }
            triggerAutoSync()
        }
    }

    fun excluirChamadoCliente(chamado: com.priorizedev.brizza.data.model.ChamadoCliente) {
        addDeletedIdToPrefs("chamados_clientes", chamado.id)
        viewModelScope.launch {
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteChamadoCliente(chamado.id)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha ao excluir chamado no Supabase: ${e.message}")
            }
            repository.deleteChamadoCliente(chamado)
            triggerAutoSync()
        }
    }

    fun bloquearDia(data: String, motivo: String = "Bloqueado", onResult: ((Boolean, String?) -> Unit)? = null) {
        viewModelScope.launch {
            val user = _userEmail.value.trim()
            val item = com.priorizedev.brizza.data.model.DiaBloqueado(
                data = data,
                usuarioEmail = user,
                motivo = motivo
            )
            repository.insertDiaBloqueado(item)
            val (success, errorMsg) = try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.insertDiaBloqueado(item)
            } catch (e: Exception) {
                Pair(false, e.localizedMessage)
            }
            triggerAutoSync()
            onResult?.invoke(success, errorMsg)
        }
    }

    fun desbloquearDia(data: String, onResult: ((Boolean, String?) -> Unit)? = null) {
        viewModelScope.launch {
            val user = _userEmail.value.trim()
            repository.deleteDiaBloqueadoByDate(data, user)
            val (success, errorMsg) = try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteDiaBloqueado(data, user)
            } catch (e: Exception) {
                Pair(false, e.localizedMessage)
            }
            triggerAutoSync()
            onResult?.invoke(success, errorMsg)
        }
    }

    /**
     * Gera dados de teste completos (Clientes, Ambientes, Equipamentos, Ordens)
     * e dispara a sincronização direta com o Supabase.
     */
    fun seedTestDataWithSync(onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val email = _userEmail.value.ifBlank { "teste@brizza.com" }
                val timestamp = System.currentTimeMillis()
                val clienteId = "CLI_TEST_${timestamp.toString().takeLast(6)}"
                val ambUtiId = "AMB_UTI_${timestamp.toString().takeLast(6)}"
                val ambRecId = "AMB_REC_${timestamp.toString().takeLast(6)}"
                val eqMideaId = "EQ_MID_${timestamp.toString().takeLast(6)}"
                val eqDaikinId = "EQ_DAI_${timestamp.toString().takeLast(6)}"
                val tecId = "TEC_${timestamp.toString().takeLast(6)}"
                val osId = "OS_${timestamp.toString().takeLast(6)}"

                // 1. Cliente
                val cliente = Cliente(
                    id = clienteId,
                    nome = "Hospital Central São Lucas",
                    documento = "12.345.678/0001-99",
                    telefone = "(11) 98765-4321",
                    email = "engenharia@saolucas.com.br",
                    endereco = "Av. Paulista, 1000 - Bela Vista",
                    tipoPessoa = "Jurídica",
                    usuarioEmail = email
                )
                repository.insertCliente(cliente)

                // 2. Ambientes
                val amb1 = Ambiente(
                    id = ambUtiId,
                    clienteId = clienteId,
                    nome = "UTI Cardiológica - Bloco B",
                    areaM2 = 45.0,
                    cargaTermicaBtu = 36000,
                    incidenciaSolar = "Média",
                    usuarioEmail = email
                )
                val amb2 = Ambiente(
                    id = ambRecId,
                    clienteId = clienteId,
                    nome = "Recepção Central",
                    areaM2 = 60.0,
                    cargaTermicaBtu = 48000,
                    incidenciaSolar = "Alta",
                    usuarioEmail = email
                )
                repository.insertAmbiente(amb1)
                repository.insertAmbiente(amb2)

                // 3. Equipamentos
                val eq1 = Equipamento(
                    id = eqMideaId,
                    clienteId = clienteId,
                    ambienteId = ambUtiId,
                    tag = "AC-UTI-01",
                    marca = "Midea",
                    modelo = "12000INVMD",
                    numeroSerie = "MID2026-${timestamp.toString().takeLast(4)}",
                    tipo = "Split Hi-Wall",
                    capacidadeBtu = 12000,
                    fluidoRefrigerante = "R-32",
                    tensao = "220",
                    sistema = "Inverter",
                    ciclo = "Frio",
                    status = "Operando",
                    usuarioEmail = email
                )
                val eq2 = Equipamento(
                    id = eqDaikinId,
                    clienteId = clienteId,
                    ambienteId = ambRecId,
                    tag = "AC-REC-01",
                    marca = "Daikin",
                    modelo = "FCQ18KVJU",
                    numeroSerie = "DAI2026-${timestamp.toString().takeLast(4)}",
                    tipo = "Cassete 4 Vias",
                    capacidadeBtu = 18000,
                    fluidoRefrigerante = "R-410A",
                    tensao = "220",
                    sistema = "Inverter",
                    ciclo = "Quente/Frio",
                    status = "Operando",
                    usuarioEmail = email
                )
                repository.insertEquipamento(eq1)
                repository.insertEquipamento(eq2)

                // 4. Técnico
                val tecnico = Tecnico(
                    id = tecId,
                    nome = "Carlos Eduardo",
                    nomeCompleto = "Carlos Eduardo Souza",
                    telefone = "(11) 98888-7777",
                    creaCft = "CFT-SP 123456",
                    usuarioEmail = email
                )
                repository.insertTecnico(tecnico)

                // 5. Ordem de Serviço Preventiva vinculada
                val os = OrdemServico(
                    id = osId,
                    numeroOrdem = "OS-${timestamp.toString().takeLast(4)}",
                    clienteId = clienteId,
                    tecnicoId = tecId,
                    equipamentoId = eqMideaId,
                    tipoServico = "Preventiva",
                    dataAgendada = "25/09/2026",
                    descricao = "Higienização química das serpentinas, medição de superaquecimento e checagem de dreno.",
                    status = "Aberta",
                    valorServico = 250.0,
                    usuarioEmail = email
                )
                repository.insertOrdemServico(os)

                // 6. Força sincronização direta com Supabase
                val syncResult = com.priorizedev.brizza.data.api.SupabaseSyncClient.syncAllData(
                    database = repository.database,
                    loggedInEmail = _userEmail.value,
                    isClientAccount = _userAccountType.value.equals("CLIENTE", ignoreCase = true)
                )
                when (syncResult) {
                    is com.priorizedev.brizza.data.api.SyncResult.Success -> {
                        onResult(true, "Dados de teste cadastrados e sincronizados com o Supabase com sucesso!")
                    }
                    is com.priorizedev.brizza.data.api.SyncResult.Error -> {
                        onResult(true, "Dados salvos no app localmente. Sincronização pendente: ${syncResult.message}")
                    }
                    is com.priorizedev.brizza.data.api.SyncResult.NotConfigured -> {
                        onResult(true, "Dados salvos no app localmente (Supabase não configurado neste ambiente).")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Erro ao semear dados de teste: ${e.message}", e)
                onResult(false, "Erro ao criar dados de teste: ${e.localizedMessage}")
            }
        }
    }

    // =========================================================================
    // REPORTES DE ERROS E DIAGNÓSTICO DE SUPORTE
    // =========================================================================
    private fun buildRelatorioErro(
        categoria: String,
        titulo: String,
        descricao: String,
        automatico: Boolean,
        overrideUltimoErroSync: String? = null
    ): RelatorioErro {
        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", java.util.Locale.getDefault())
        val agoraStr = sdf.format(java.util.Date())

        val clientesCount = clientesState.value.size
        val tecnicosCount = tecnicosState.value.size
        val equipamentosCount = equipamentosState.value.size
        val ambientesCount = ambientesState.value.size
        val ordensList = ordensServicoState.value
        val ordensCount = ordensList.size
        val abertas = ordensList.count { it.status.equals("Aberta", true) || it.status.equals("Aberto", true) }
        val pendentes = ordensList.count { it.status.equals("Pendente", true) || it.status.equals("Em Andamento", true) }
        val concluidas = ordensList.count { it.status.equals("Concluída", true) || it.status.equals("Concluído", true) || it.status.equals("Concluida", true) }
        val canceladas = ordensList.count { it.status.equals("Cancelada", true) || it.status.equals("Cancelado", true) }
        val resumoOrdensStr = "Abertas: $abertas | Pendentes: $pendentes | Concluídas: $concluidas | Canceladas: $canceladas"

        val pmocsCount = pmocReportsState.value.size
        val orcamentosCount = orcamentosState.value.size
        val chamadosCount = chamadosClientesState.value.size

        val deviceInfo = "${android.os.Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${android.os.Build.MODEL} • Android ${android.os.Build.VERSION.RELEASE} (SDK ${android.os.Build.VERSION.SDK_INT})"

        val logsJsonArray = org.json.JSONArray()
        _userActionLogs.value.take(MAX_ACTION_LOGS).forEach { log ->
            val obj = org.json.JSONObject()
            obj.put("timestamp", log.timestamp)
            obj.put("acao", log.acao)
            obj.put("detalhes", log.detalhes)
            obj.put("is_erro", log.isErro)
            logsJsonArray.put(obj)
        }

        val effectiveSyncErr = overrideUltimoErroSync?.takeIf { it.isNotBlank() }
            ?: _lastSyncError.value
            ?: if (automatico) descricao.trim() else "Nenhum erro de sincronização registrado"

        return RelatorioErro(
            id = "ERR-${com.priorizedev.brizza.data.model.generateRandomId()}",
            usuarioEmail = _userEmail.value.ifBlank { sharedPrefs.getString("logged_in_email", null).orEmpty().ifBlank { "nao_identificado" } },
            usuarioNome = _userName.value.ifBlank { _companyName.value },
            tipoConta = _userAccountType.value,
            planoAtivo = if (_premiumAtivo.value) "PREMIUM" else _userPlan.value,
            categoria = categoria.ifBlank { "Geral" },
            titulo = titulo.trim(),
            descricao = descricao.trim(),
            status = "ABERTO",
            versaoApp = BuildConfig.VERSION_NAME,
            dispositivo = deviceInfo,
            statusSincronizacao = _syncState.value,
            ultimoErroSync = effectiveSyncErr,
            totalClientes = clientesCount,
            totalTecnicos = tecnicosCount,
            totalEquipamentos = equipamentosCount,
            totalAmbientes = ambientesCount,
            totalOrdens = ordensCount,
            resumoOrdens = resumoOrdensStr,
            totalPmocs = pmocsCount,
            totalOrcamentos = orcamentosCount,
            totalChamados = chamadosCount,
            logsAcoes = logsJsonArray.toString(),
            dataFormatada = agoraStr,
            dataCriacao = System.currentTimeMillis(),
            automatico = automatico
        )
    }

    fun reportarErroAutomatico(
        categoria: String,
        titulo: String,
        descricao: String,
        erroSync: String? = null
    ) {
        val now = System.currentTimeMillis()
        val dedupKey = "${categoria.trim()}|${titulo.trim()}|${descricao.trim().take(120)}"
        val previousTime = recentAutoErrorTimes[dedupKey]
        if (previousTime != null && (now - previousTime) < 120_000L) {
            return
        }
        recentAutoErrorTimes[dedupKey] = now

        viewModelScope.launch {
            try {
                val relatorio = buildRelatorioErro(
                    categoria = categoria,
                    titulo = titulo,
                    descricao = descricao,
                    automatico = true,
                    overrideUltimoErroSync = erroSync
                )
                repository.insertRelatorioErro(relatorio)
                com.priorizedev.brizza.data.api.SupabaseSyncClient.syncRelatorioErro(relatorio)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Falha silenciosa ao enviar erro automático: ${e.message}")
            }
        }
    }

    fun enviarRelatorioErro(
        categoria: String,
        titulo: String,
        descricao: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                registrarLogAcao("Reporte de erro iniciado", "Categoria: $categoria • Título: $titulo")

                val relatorio = buildRelatorioErro(
                    categoria = categoria,
                    titulo = titulo,
                    descricao = descricao,
                    automatico = false
                )

                // 1. Salva imediatamente no banco local Room
                repository.insertRelatorioErro(relatorio)

                // 2. Envia diretamente para a tabela relatorios_erros no Supabase
                val (synced, errMsg) = com.priorizedev.brizza.data.api.SupabaseSyncClient.syncRelatorioErro(relatorio)
                if (synced) {
                    registrarLogAcao("Reporte de erro enviado", "Protocolo ${relatorio.id} sincronizado com Supabase")
                    onResult(true, relatorio.id)
                } else {
                    registrarLogAcao("Reporte salvo localmente", "Protocolo ${relatorio.id} pendente de nuvem: ${errMsg ?: ""}", isErro = true)
                    onResult(true, relatorio.id)
                }
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Erro ao enviar relatório de erro: ${e.message}", e)
                onResult(false, "Erro ao registrar relatório: ${e.localizedMessage}")
            }
        }
    }

    fun sincronizarRelatoriosErros(onFinished: (() -> Unit)? = null) {
        viewModelScope.launch {
            try {
                val localList = repository.allRelatoriosErros.first()
                localList.forEach { rel ->
                    com.priorizedev.brizza.data.api.SupabaseSyncClient.syncRelatorioErro(rel)
                }
                com.priorizedev.brizza.data.api.SupabaseSyncClient.fetchRelatoriosErros(repository.database)
            } catch (e: Exception) {
                android.util.Log.e("ClimaGestViewModel", "Erro ao sincronizar relatórios de erros: ${e.message}")
            } finally {
                onFinished?.invoke()
            }
        }
    }

    fun atualizarStatusRelatorioErro(relatorio: RelatorioErro, novoStatus: String) {
        viewModelScope.launch {
            val updated = relatorio.copy(status = novoStatus)
            repository.insertRelatorioErro(updated)
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.syncRelatorioErro(updated)
            } catch (_: Exception) {}
        }
    }

    fun excluirRelatorioErro(relatorio: RelatorioErro) {
        addDeletedIdToPrefs("relatorios_erros", relatorio.id)
        viewModelScope.launch {
            try {
                com.priorizedev.brizza.data.api.SupabaseSyncClient.deleteRelatorioErro(relatorio.id)
            } catch (_: Exception) {}
            repository.deleteRelatorioErro(relatorio)
        }
    }
}

class ClimaGestViewModelFactory(private val repository: AppRepository, private val context: android.content.Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ClimaGestViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ClimaGestViewModel(repository, context.applicationContext) as T
        }
        throw IllegalArgumentException("Classe ViewModel desconhecida")
    }
}
