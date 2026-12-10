package com.priorizedev.brizza.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.Tecnico
import com.priorizedev.brizza.data.model.OrdemServico
import com.priorizedev.brizza.data.model.PmocReport
import com.priorizedev.brizza.data.model.PmocEquipamento
import com.priorizedev.brizza.data.model.Laudo
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // Clientes
    @Query("SELECT * FROM clientes ORDER BY favorito DESC, nome ASC")
    fun getAllClientes(): Flow<List<Cliente>>

    @Query("SELECT * FROM clientes WHERE id = :id")
    fun getClienteById(id: String): Flow<Cliente?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertClienteIgnore(cliente: Cliente): Long

    @Update
    suspend fun updateCliente(cliente: Cliente)

    @Transaction
    suspend fun insertCliente(cliente: Cliente) {
        val id = insertClienteIgnore(cliente)
        if (id == -1L) {
            updateCliente(cliente)
        }
    }

    @Query("SELECT id FROM clientes")
    suspend fun getAllClienteIds(): List<String>

    @Delete
    suspend fun deleteCliente(cliente: Cliente)

    // Ambientes
    @Query("SELECT * FROM ambientes")
    fun getAllAmbientes(): Flow<List<Ambiente>>

    @Query("SELECT * FROM ambientes WHERE clienteId = :clienteId ORDER BY nome ASC")
    fun getAmbientesByCliente(clienteId: String): Flow<List<Ambiente>>

    @Query("SELECT * FROM ambientes WHERE id = :id")
    suspend fun getAmbienteById(id: String): Ambiente?

    @Query("SELECT * FROM ambientes WHERE id = :id")
    fun getAmbienteByIdFlow(id: String): Flow<Ambiente?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAmbiente(ambiente: Ambiente)

    @Delete
    suspend fun deleteAmbiente(ambiente: Ambiente)

    @Query("DELETE FROM ambientes WHERE clienteId = :clienteId")
    suspend fun deleteAmbientesByCliente(clienteId: String)

    // Equipamentos
    @Query("SELECT * FROM equipamentos ORDER BY tag ASC")
    fun getAllEquipamentos(): Flow<List<Equipamento>>

    @Query("SELECT * FROM equipamentos WHERE clienteId = :clienteId ORDER BY tag ASC")
    fun getEquipamentosByCliente(clienteId: String): Flow<List<Equipamento>>

    @Query("SELECT * FROM equipamentos WHERE ambienteId = :ambienteId ORDER BY tag ASC")
    fun getEquipamentosByAmbiente(ambienteId: String): Flow<List<Equipamento>>

    @Query("SELECT * FROM equipamentos WHERE id = :id")
    suspend fun getEquipamentoById(id: String): Equipamento?

    @Query("SELECT * FROM equipamentos WHERE id = :id")
    fun getEquipamentoByIdFlow(id: String): Flow<Equipamento?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEquipamento(equipamento: Equipamento)

    @Delete
    suspend fun deleteEquipamento(equipamento: Equipamento)

    @Query("DELETE FROM equipamentos WHERE clienteId = :clienteId")
    suspend fun deleteEquipamentosByCliente(clienteId: String)

    // Tecnicos
    @Query("SELECT * FROM tecnicos ORDER BY nome ASC")
    fun getAllTecnicos(): Flow<List<Tecnico>>

    @Query("SELECT * FROM tecnicos WHERE id = :id")
    suspend fun getTecnicoById(id: String): Tecnico?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTecnico(tecnico: Tecnico)

    @Delete
    suspend fun deleteTecnico(tecnico: Tecnico)

    // Ordens de Serviço
    @Query("SELECT * FROM ordens_servico ORDER BY dataCriacao DESC")
    fun getAllOrdensServico(): Flow<List<OrdemServico>>

    @Query("SELECT * FROM ordens_servico WHERE clienteId = :clienteId ORDER BY dataCriacao DESC")
    fun getOrdensServicoByCliente(clienteId: String): Flow<List<OrdemServico>>

    @Query("SELECT * FROM ordens_servico WHERE id = :id")
    fun getOrdemServicoById(id: String): Flow<OrdemServico?>

    @Query("SELECT * FROM ordens_servico WHERE equipamentoId = :equipamentoId ORDER BY dataCriacao DESC")
    fun getOrdensServicoByEquipamento(equipamentoId: String): Flow<List<OrdemServico>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrdemServico(ordemServico: OrdemServico)

    @Delete
    suspend fun deleteOrdemServico(ordemServico: OrdemServico)

    @Query("DELETE FROM ordens_servico WHERE clienteId = :clienteId")
    suspend fun deleteOrdensServicoByCliente(clienteId: String)

    // PMOC Reports
    @Query("SELECT * FROM pmoc_reports ORDER BY dataGeracao DESC")
    fun getAllPmocReports(): Flow<List<PmocReport>>

    @Query("SELECT * FROM pmoc_reports WHERE clienteId = :clienteId ORDER BY dataGeracao DESC")
    fun getPmocReportsByCliente(clienteId: String): Flow<List<PmocReport>>

    @Query("SELECT * FROM pmoc_reports WHERE id = :id")
    fun getPmocReportById(id: String): Flow<PmocReport?>

    @Query("SELECT id FROM pmoc_reports")
    suspend fun getAllPmocReportIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPmocReportIgnore(report: PmocReport): Long

    @Update
    suspend fun updatePmocReport(report: PmocReport)

    @Transaction
    suspend fun insertPmocReport(report: PmocReport) {
        val id = insertPmocReportIgnore(report)
        if (id == -1L) {
            updatePmocReport(report)
        }
    }

    @Delete
    suspend fun deletePmocReport(report: PmocReport)

    @Query("DELETE FROM pmoc_reports WHERE clienteId = :clienteId")
    suspend fun deletePmocReportsByCliente(clienteId: String)

    // PMOC Equipamentos (1 linha por equipamento, contém rotinas + datas + logbook em JSON)
    @Query("SELECT * FROM pmoc_equipamentos ORDER BY equipamentoTag ASC, id ASC")
    fun getAllPmocEquipamentos(): Flow<List<PmocEquipamento>>

    @Query("SELECT * FROM pmoc_equipamentos WHERE pmocId = :pmocId ORDER BY equipamentoTag ASC, id ASC")
    fun getPmocEquipamentosByPmoc(pmocId: String): Flow<List<PmocEquipamento>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPmocEquipamento(item: PmocEquipamento)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPmocEquipamentos(items: List<PmocEquipamento>)

    @Query("DELETE FROM pmoc_equipamentos WHERE pmocId = :pmocId")
    suspend fun deletePmocEquipamentosByPmoc(pmocId: String)

    // Usuarios
    @Query("SELECT * FROM usuarios WHERE email = :email OR LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUsuarioByEmail(email: String): com.priorizedev.brizza.data.model.Usuario?

    @Query("SELECT * FROM usuarios")
    fun getAllUsuarios(): Flow<List<com.priorizedev.brizza.data.model.Usuario>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsuario(usuario: com.priorizedev.brizza.data.model.Usuario)

    @Query("DELETE FROM usuarios")
    suspend fun deleteAllUsuarios()

    // Peças
    @Query("SELECT * FROM pecas ORDER BY nome ASC")
    fun getAllPecas(): Flow<List<com.priorizedev.brizza.data.model.Peca>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeca(peca: com.priorizedev.brizza.data.model.Peca)

    @Delete
    suspend fun deletePeca(peca: com.priorizedev.brizza.data.model.Peca)

    // Programas Preventivos
    @Query("SELECT * FROM programas_preventivos")
    fun getAllProgramasPreventivos(): Flow<List<com.priorizedev.brizza.data.model.ProgramaPreventivo>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgramaPreventivo(programa: com.priorizedev.brizza.data.model.ProgramaPreventivo)

    @Delete
    suspend fun deleteProgramaPreventivo(programa: com.priorizedev.brizza.data.model.ProgramaPreventivo)

    // Marcas de Equipamentos
    @Query("SELECT * FROM marcas_equipamentos WHERE usuarioEmail = :email OR usuarioEmail = '' OR usuarioEmail IS NULL ORDER BY nome ASC")
    fun getAllMarcasEquipamentos(email: String): Flow<List<com.priorizedev.brizza.data.model.MarcaEquipamento>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarcaEquipamento(marca: com.priorizedev.brizza.data.model.MarcaEquipamento)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarcasEquipamentos(marcas: List<com.priorizedev.brizza.data.model.MarcaEquipamento>)

    @Delete
    suspend fun deleteMarcaEquipamento(marca: com.priorizedev.brizza.data.model.MarcaEquipamento)

    @Query("SELECT * FROM marcas_equipamentos")
    fun getAllMarcasEquipamentosRaw(): Flow<List<com.priorizedev.brizza.data.model.MarcaEquipamento>>

    // Log de Versões
    @Query("SELECT * FROM log_versao ORDER BY id DESC")
    fun getAllLogsVersao(): Flow<List<com.priorizedev.brizza.data.model.LogVersao>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogVersao(log: com.priorizedev.brizza.data.model.LogVersao)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogsVersao(logs: List<com.priorizedev.brizza.data.model.LogVersao>)

    @Query("DELETE FROM log_versao")
    suspend fun deleteAllLogsVersao()

    @Transaction
    suspend fun replaceAllLogsVersao(logs: List<com.priorizedev.brizza.data.model.LogVersao>) {
        deleteAllLogsVersao()
        insertLogsVersao(logs)
    }

    // Laudos
    @Query("SELECT * FROM laudos ORDER BY dataCriacao DESC")
    fun getAllLaudos(): Flow<List<com.priorizedev.brizza.data.model.Laudo>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLaudo(laudo: com.priorizedev.brizza.data.model.Laudo)

    @Delete
    suspend fun deleteLaudo(laudo: com.priorizedev.brizza.data.model.Laudo)

    // Serviços Realizados
    @Query("SELECT * FROM servicos_realizados ORDER BY descricao ASC")
    fun getAllServicosRealizados(): Flow<List<com.priorizedev.brizza.data.model.ServicoRealizado>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServicoRealizado(servico: com.priorizedev.brizza.data.model.ServicoRealizado)

    @Delete
    suspend fun deleteServicoRealizado(servico: com.priorizedev.brizza.data.model.ServicoRealizado)

    // Orçamentos
    @Query("SELECT * FROM orcamentos ORDER BY dataCriacao DESC")
    fun getAllOrcamentos(): Flow<List<com.priorizedev.brizza.data.model.Orcamento>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrcamento(orcamento: com.priorizedev.brizza.data.model.Orcamento)

    @Delete
    suspend fun deleteOrcamento(orcamento: com.priorizedev.brizza.data.model.Orcamento)

    // Dias Bloqueados
    @Query("SELECT * FROM dias_bloqueados")
    fun getAllDiasBloqueados(): Flow<List<com.priorizedev.brizza.data.model.DiaBloqueado>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDiaBloqueado(dia: com.priorizedev.brizza.data.model.DiaBloqueado)

    @Delete
    suspend fun deleteDiaBloqueado(dia: com.priorizedev.brizza.data.model.DiaBloqueado)

    @Query("DELETE FROM dias_bloqueados WHERE data = :data AND (usuarioEmail = :email OR usuarioEmail = '' OR :email = '')")
    suspend fun deleteDiaBloqueadoByDate(data: String, email: String)

    // Chamados de Clientes (Solicitações)
    @Query("SELECT * FROM chamados_clientes ORDER BY dataCriacao DESC")
    fun getAllChamadosClientes(): Flow<List<com.priorizedev.brizza.data.model.ChamadoCliente>>

    @Query("SELECT * FROM chamados_clientes WHERE id = :id")
    fun getChamadoClienteById(id: String): Flow<com.priorizedev.brizza.data.model.ChamadoCliente?>

    @Query("SELECT * FROM chamados_clientes WHERE clienteId = :clienteId ORDER BY dataCriacao DESC")
    fun getChamadosByCliente(clienteId: String): Flow<List<com.priorizedev.brizza.data.model.ChamadoCliente>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChamadoCliente(chamado: com.priorizedev.brizza.data.model.ChamadoCliente)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChamadosClientes(chamados: List<com.priorizedev.brizza.data.model.ChamadoCliente>)

    @Update
    suspend fun updateChamadoCliente(chamado: com.priorizedev.brizza.data.model.ChamadoCliente)

    @Delete
    suspend fun deleteChamadoCliente(chamado: com.priorizedev.brizza.data.model.ChamadoCliente)

    @Query("UPDATE chamados_clientes SET status = :status WHERE id = :id")
    suspend fun updateStatusChamadoCliente(id: String, status: String)

    // Relatórios de Erros (Suporte & Diagnóstico)
    @Query("SELECT * FROM relatorios_erros ORDER BY dataCriacao DESC")
    fun getAllRelatoriosErros(): Flow<List<com.priorizedev.brizza.data.model.RelatorioErro>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelatorioErro(relatorio: com.priorizedev.brizza.data.model.RelatorioErro)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelatoriosErros(relatorios: List<com.priorizedev.brizza.data.model.RelatorioErro>)

    @Delete
    suspend fun deleteRelatorioErro(relatorio: com.priorizedev.brizza.data.model.RelatorioErro)

    @Query("DELETE FROM relatorios_erros WHERE id = :id")
    suspend fun deleteRelatorioErroById(id: String)
}

@Database(
    entities = [
        Cliente::class,
        Ambiente::class,
        Equipamento::class,
        Tecnico::class,
        OrdemServico::class,
        PmocReport::class,
        PmocEquipamento::class,
        com.priorizedev.brizza.data.model.Usuario::class,
        com.priorizedev.brizza.data.model.Peca::class,
        com.priorizedev.brizza.data.model.ProgramaPreventivo::class,
        com.priorizedev.brizza.data.model.MarcaEquipamento::class,
        com.priorizedev.brizza.data.model.LogVersao::class,
        com.priorizedev.brizza.data.model.Laudo::class,
        com.priorizedev.brizza.data.model.ServicoRealizado::class,
        com.priorizedev.brizza.data.model.Orcamento::class,
        com.priorizedev.brizza.data.model.DiaBloqueado::class,
        com.priorizedev.brizza.data.model.ChamadoCliente::class,
        com.priorizedev.brizza.data.model.RelatorioErro::class
    ],
    version = 56,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao
}
