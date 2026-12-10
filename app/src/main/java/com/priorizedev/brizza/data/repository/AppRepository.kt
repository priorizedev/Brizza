package com.priorizedev.brizza.data.repository

import com.priorizedev.brizza.data.db.AppDatabase
import com.priorizedev.brizza.data.db.AppDao
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.Tecnico
import com.priorizedev.brizza.data.model.OrdemServico
import com.priorizedev.brizza.data.model.PmocReport
import com.priorizedev.brizza.data.model.PmocEquipamento
import kotlinx.coroutines.flow.Flow

class AppRepository(val database: AppDatabase) {
    private val appDao: AppDao = database.appDao()

    // Clientes
    val allClientes: Flow<List<Cliente>> = appDao.getAllClientes()
    
    fun getClienteById(id: String): Flow<Cliente?> = appDao.getClienteById(id)
    
    suspend fun insertCliente(cliente: Cliente) = appDao.insertCliente(cliente)
    
    suspend fun updateCliente(cliente: Cliente) = appDao.updateCliente(cliente)
    
    suspend fun deleteCliente(cliente: Cliente) = appDao.deleteCliente(cliente)

    // Ambientes
    val allAmbientes: Flow<List<Ambiente>> = appDao.getAllAmbientes()
    
    fun getAmbientesByCliente(clienteId: String): Flow<List<Ambiente>> = appDao.getAmbientesByCliente(clienteId)
    
    suspend fun getAmbienteById(id: String) = appDao.getAmbienteById(id)

    fun getAmbienteByIdFlow(id: String): Flow<Ambiente?> = appDao.getAmbienteByIdFlow(id)
    
    suspend fun insertAmbiente(ambiente: Ambiente) = appDao.insertAmbiente(ambiente)
    
    suspend fun deleteAmbiente(ambiente: Ambiente) = appDao.deleteAmbiente(ambiente)

    // Equipamentos
    val allEquipamentos: Flow<List<Equipamento>> = appDao.getAllEquipamentos()
    
    fun getEquipamentosByCliente(clienteId: String): Flow<List<Equipamento>> = appDao.getEquipamentosByCliente(clienteId)
    
    fun getEquipamentosByAmbiente(ambienteId: String): Flow<List<Equipamento>> = appDao.getEquipamentosByAmbiente(ambienteId)
    
    suspend fun getEquipamentoById(id: String) = appDao.getEquipamentoById(id)
    
    fun getEquipamentoByIdFlow(id: String): Flow<Equipamento?> = appDao.getEquipamentoByIdFlow(id)
    
    suspend fun insertEquipamento(equipamento: Equipamento) = appDao.insertEquipamento(equipamento)
    
    suspend fun deleteEquipamento(equipamento: Equipamento) = appDao.deleteEquipamento(equipamento)

    // Tecnicos
    val allTecnicos: Flow<List<Tecnico>> = appDao.getAllTecnicos()
    
    suspend fun getTecnicoById(id: String) = appDao.getTecnicoById(id)
    
    suspend fun insertTecnico(tecnico: Tecnico) = appDao.insertTecnico(tecnico)
    
    suspend fun deleteTecnico(tecnico: Tecnico) = appDao.deleteTecnico(tecnico)

    // Ordens de Serviço
    val allOrdensServico: Flow<List<OrdemServico>> = appDao.getAllOrdensServico()
    
    fun getOrdensServicoByCliente(clienteId: String): Flow<List<OrdemServico>> = appDao.getOrdensServicoByCliente(clienteId)
    
    fun getOrdemServicoById(id: String): Flow<OrdemServico?> = appDao.getOrdemServicoById(id)
    
    fun getOrdensServicoByEquipamento(equipamentoId: String): Flow<List<OrdemServico>> = appDao.getOrdensServicoByEquipamento(equipamentoId)
    
    suspend fun insertOrdemServico(ordemServico: OrdemServico) = appDao.insertOrdemServico(ordemServico)
    
    suspend fun deleteOrdemServico(ordemServico: OrdemServico) = appDao.deleteOrdemServico(ordemServico)

    // PMOC Reports
    val allPmocReports: Flow<List<PmocReport>> = appDao.getAllPmocReports()
    
    fun getPmocReportsByCliente(clienteId: String): Flow<List<PmocReport>> = appDao.getPmocReportsByCliente(clienteId)
    
    fun getPmocReportById(id: String): Flow<PmocReport?> = appDao.getPmocReportById(id)
    
    suspend fun insertPmocReport(report: PmocReport) = appDao.insertPmocReport(report)
    
    suspend fun deletePmocReport(report: PmocReport) = appDao.deletePmocReport(report)

    // PMOC Equipamentos (Logbook & Rotinas por Equipamento)
    val allPmocEquipamentos: Flow<List<PmocEquipamento>> = appDao.getAllPmocEquipamentos()

    fun getPmocEquipamentosByPmoc(pmocId: String): Flow<List<PmocEquipamento>> = appDao.getPmocEquipamentosByPmoc(pmocId)

    suspend fun insertPmocEquipamento(item: PmocEquipamento) = appDao.insertPmocEquipamento(item)

    suspend fun insertPmocEquipamentos(items: List<PmocEquipamento>) = appDao.insertPmocEquipamentos(items)

    suspend fun deletePmocEquipamentosByPmoc(pmocId: String) = appDao.deletePmocEquipamentosByPmoc(pmocId)

    // Usuarios
    val allUsuarios: Flow<List<com.priorizedev.brizza.data.model.Usuario>> = appDao.getAllUsuarios()

    suspend fun getUsuarioByEmail(email: String): com.priorizedev.brizza.data.model.Usuario? = appDao.getUsuarioByEmail(email)
    
    suspend fun insertUsuario(usuario: com.priorizedev.brizza.data.model.Usuario) = appDao.insertUsuario(usuario)

    suspend fun deleteAllUsuarios() = appDao.deleteAllUsuarios()

    // Peças
    val allPecas: Flow<List<com.priorizedev.brizza.data.model.Peca>> = appDao.getAllPecas()

    suspend fun insertPeca(peca: com.priorizedev.brizza.data.model.Peca) = appDao.insertPeca(peca)

    suspend fun deletePeca(peca: com.priorizedev.brizza.data.model.Peca) = appDao.deletePeca(peca)

    // Programas Preventivos
    val allProgramasPreventivos: Flow<List<com.priorizedev.brizza.data.model.ProgramaPreventivo>> = appDao.getAllProgramasPreventivos()

    suspend fun insertProgramaPreventivo(programa: com.priorizedev.brizza.data.model.ProgramaPreventivo) = 
        appDao.insertProgramaPreventivo(programa)

    suspend fun deleteProgramaPreventivo(programa: com.priorizedev.brizza.data.model.ProgramaPreventivo) = 
        appDao.deleteProgramaPreventivo(programa)

    // Marcas de Equipamentos
    fun getAllMarcasEquipamentos(email: String): Flow<List<com.priorizedev.brizza.data.model.MarcaEquipamento>> = 
        appDao.getAllMarcasEquipamentos(email)

    suspend fun insertMarcaEquipamento(marca: com.priorizedev.brizza.data.model.MarcaEquipamento) = 
        appDao.insertMarcaEquipamento(marca)

    suspend fun insertMarcasEquipamentos(marcas: List<com.priorizedev.brizza.data.model.MarcaEquipamento>) = 
        appDao.insertMarcasEquipamentos(marcas)

    suspend fun deleteMarcaEquipamento(marca: com.priorizedev.brizza.data.model.MarcaEquipamento) = 
        appDao.deleteMarcaEquipamento(marca)

    val allMarcasEquipamentosRaw: Flow<List<com.priorizedev.brizza.data.model.MarcaEquipamento>> = 
        appDao.getAllMarcasEquipamentosRaw()

    // Logs de Versões
    val allLogsVersao: Flow<List<com.priorizedev.brizza.data.model.LogVersao>> = appDao.getAllLogsVersao()

    suspend fun insertLogsVersao(logs: List<com.priorizedev.brizza.data.model.LogVersao>) = 
        appDao.insertLogsVersao(logs)

    suspend fun insertLogVersao(log: com.priorizedev.brizza.data.model.LogVersao) = 
        appDao.insertLogVersao(log)

    // Laudos
    val allLaudos: Flow<List<com.priorizedev.brizza.data.model.Laudo>> = appDao.getAllLaudos()

    suspend fun insertLaudo(laudo: com.priorizedev.brizza.data.model.Laudo) = 
        appDao.insertLaudo(laudo)

    suspend fun deleteLaudo(laudo: com.priorizedev.brizza.data.model.Laudo) = 
        appDao.deleteLaudo(laudo)

    // Serviços Realizados
    val allServicosRealizados: Flow<List<com.priorizedev.brizza.data.model.ServicoRealizado>> = appDao.getAllServicosRealizados()

    suspend fun insertServicoRealizado(servico: com.priorizedev.brizza.data.model.ServicoRealizado) =
        appDao.insertServicoRealizado(servico)

    suspend fun deleteServicoRealizado(servico: com.priorizedev.brizza.data.model.ServicoRealizado) =
        appDao.deleteServicoRealizado(servico)

    // Orçamentos
    val allOrcamentos: Flow<List<com.priorizedev.brizza.data.model.Orcamento>> = appDao.getAllOrcamentos()

    suspend fun insertOrcamento(orcamento: com.priorizedev.brizza.data.model.Orcamento) =
        appDao.insertOrcamento(orcamento)

    suspend fun deleteOrcamento(orcamento: com.priorizedev.brizza.data.model.Orcamento) =
        appDao.deleteOrcamento(orcamento)

    // Dias Bloqueados
    val allDiasBloqueados: Flow<List<com.priorizedev.brizza.data.model.DiaBloqueado>> = appDao.getAllDiasBloqueados()

    suspend fun insertDiaBloqueado(dia: com.priorizedev.brizza.data.model.DiaBloqueado) =
        appDao.insertDiaBloqueado(dia)

    suspend fun deleteDiaBloqueado(dia: com.priorizedev.brizza.data.model.DiaBloqueado) =
        appDao.deleteDiaBloqueado(dia)

    suspend fun deleteDiaBloqueadoByDate(data: String, email: String) =
        appDao.deleteDiaBloqueadoByDate(data, email)

    // Chamados de Clientes (Solicitações)
    val allChamadosClientes: Flow<List<com.priorizedev.brizza.data.model.ChamadoCliente>> = appDao.getAllChamadosClientes()

    fun getChamadoClienteById(id: String): Flow<com.priorizedev.brizza.data.model.ChamadoCliente?> = 
        appDao.getChamadoClienteById(id)

    fun getChamadosByCliente(clienteId: String): Flow<List<com.priorizedev.brizza.data.model.ChamadoCliente>> = 
        appDao.getChamadosByCliente(clienteId)

    suspend fun insertChamadoCliente(chamado: com.priorizedev.brizza.data.model.ChamadoCliente) = 
        appDao.insertChamadoCliente(chamado)

    suspend fun updateChamadoCliente(chamado: com.priorizedev.brizza.data.model.ChamadoCliente) = 
        appDao.updateChamadoCliente(chamado)

    suspend fun updateStatusChamadoCliente(id: String, status: String) = 
        appDao.updateStatusChamadoCliente(id, status)

    suspend fun deleteChamadoCliente(chamado: com.priorizedev.brizza.data.model.ChamadoCliente) = 
        appDao.deleteChamadoCliente(chamado)

    // Relatórios de Erros (Suporte & Diagnóstico)
    val allRelatoriosErros: Flow<List<com.priorizedev.brizza.data.model.RelatorioErro>> = appDao.getAllRelatoriosErros()

    suspend fun insertRelatorioErro(relatorio: com.priorizedev.brizza.data.model.RelatorioErro) =
        appDao.insertRelatorioErro(relatorio)

    suspend fun insertRelatoriosErros(relatorios: List<com.priorizedev.brizza.data.model.RelatorioErro>) =
        appDao.insertRelatoriosErros(relatorios)

    suspend fun deleteRelatorioErro(relatorio: com.priorizedev.brizza.data.model.RelatorioErro) =
        appDao.deleteRelatorioErro(relatorio)

    suspend fun deleteRelatorioErroById(id: String) =
        appDao.deleteRelatorioErroById(id)
}
