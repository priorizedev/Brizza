package com.priorizedev.brizza

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.priorizedev.brizza.data.db.AppDatabase
import com.priorizedev.brizza.data.db.AppDao
import com.priorizedev.brizza.data.model.Cliente
import com.priorizedev.brizza.data.model.Ambiente
import com.priorizedev.brizza.data.model.Equipamento
import com.priorizedev.brizza.data.model.Tecnico
import com.priorizedev.brizza.data.model.OrdemServico
import com.priorizedev.brizza.util.AcLabelParser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CadastroFluxoCompletoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: AppDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.appDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun testCadastroClienteEAtualizacao() = runBlocking {
        val cliente = Cliente(
            id = "CLI_TEST_01",
            nome = "Supermercado Modelo",
            documento = "12.345.678/0001-99",
            telefone = "(11) 98765-4321",
            email = "contato@modelo.com.br",
            endereco = "Av. Brasil, 1500",
            tipoPessoa = "Jurídica",
            usuarioEmail = "test@brizza.com"
        )

        dao.insertCliente(cliente)

        val clientes = dao.getAllClientes().first()
        assertEquals(1, clientes.size)
        val salvo = clientes.first()
        assertEquals("Supermercado Modelo", salvo.nome)
        assertEquals("12.345.678/0001-99", salvo.documento)

        // Atualização
        val atualizado = salvo.copy(telefone = "(11) 99999-8888", favorito = true)
        dao.updateCliente(atualizado)

        val clienteAposUpdate = dao.getClienteById("CLI_TEST_01").first()
        assertNotNull(clienteAposUpdate)
        assertEquals("(11) 99999-8888", clienteAposUpdate?.telefone)
        assertTrue(clienteAposUpdate?.favorito == true)
    }

    @Test
    fun testCadastroHierarquiaCompletaClienteAmbienteEquipamento() = runBlocking {
        // 1. Cadastra Cliente
        val cliente = Cliente(
            id = "CLI_HOSPITAL_01",
            nome = "Hospital São Lucas",
            documento = "98.765.432/0001-10",
            telefone = "(21) 97777-6666",
            email = "engenharia@saolucas.com.br",
            endereco = "Rua das Clínicas, 200",
            tipoPessoa = "Jurídica",
            usuarioEmail = "test@brizza.com"
        )
        dao.insertCliente(cliente)

        // 2. Cadastra Ambientes
        val ambiente1 = Ambiente(
            id = "AMB_UTI_01",
            clienteId = "CLI_HOSPITAL_01",
            nome = "UTI Cardiológica",
            areaM2 = 45.0,
            cargaTermicaBtu = 36000,
            incidenciaSolar = "Média",
            usuarioEmail = "test@brizza.com"
        )
        val ambiente2 = Ambiente(
            id = "AMB_TRIAGEM_01",
            clienteId = "CLI_HOSPITAL_01",
            nome = "Sala de Triagem",
            areaM2 = 20.0,
            cargaTermicaBtu = 18000,
            incidenciaSolar = "Baixa",
            usuarioEmail = "test@brizza.com"
        )
        dao.insertAmbiente(ambiente1)
        dao.insertAmbiente(ambiente2)

        val ambientes = dao.getAmbientesByCliente("CLI_HOSPITAL_01").first()
        assertEquals(2, ambientes.size)

        // 3. Cadastra Equipamentos nos Ambientes
        val eq1 = Equipamento(
            id = "EQ_SPLIT_01",
            clienteId = "CLI_HOSPITAL_01",
            ambienteId = "AMB_UTI_01",
            tag = "AC-UTI-01",
            marca = "Midea",
            modelo = "12000INVMD",
            numeroSerie = "MID2026-9988",
            tipo = "Split",
            capacidadeBtu = 12000,
            fluidoRefrigerante = "R-32",
            tensao = "220",
            sistema = "Inverter",
            ciclo = "Frio",
            usuarioEmail = "test@brizza.com"
        )
        val eq2 = Equipamento(
            id = "EQ_CASSETE_02",
            clienteId = "CLI_HOSPITAL_01",
            ambienteId = "AMB_TRIAGEM_01",
            tag = "AC-TRIAGEM-01",
            marca = "Daikin",
            modelo = "FCQ18KVJU",
            numeroSerie = "DAI2026-1122",
            tipo = "Cassete",
            capacidadeBtu = 18000,
            fluidoRefrigerante = "R-410A",
            tensao = "220",
            sistema = "Inverter",
            ciclo = "Quente/Frio",
            usuarioEmail = "test@brizza.com"
        )
        dao.insertEquipamento(eq1)
        dao.insertEquipamento(eq2)

        val equipamentosCliente = dao.getEquipamentosByCliente("CLI_HOSPITAL_01").first()
        assertEquals(2, equipamentosCliente.size)

        val eqsAmbiente1 = dao.getEquipamentosByAmbiente("AMB_UTI_01").first()
        assertEquals(1, eqsAmbiente1.size)
        assertEquals("AC-UTI-01", eqsAmbiente1[0].tag)
        assertEquals("Midea", eqsAmbiente1[0].marca)

        // 4. Cadastra Técnico e Ordem de Serviço vinculada ao Equipamento
        val tecnico = Tecnico(
            id = "TEC_01",
            nome = "Carlos Eduardo",
            telefone = "(11) 98888-7777",
            creaCft = "CFT-SP 123456",
            usuarioEmail = "test@brizza.com"
        )
        dao.insertTecnico(tecnico)

        val os = OrdemServico(
            id = "OS_2026_001",
            numeroOrdem = "1001-1",
            clienteId = "CLI_HOSPITAL_01",
            tecnicoId = "TEC_01",
            equipamentoId = "EQ_SPLIT_01",
            tipoServico = "Preventiva",
            dataAgendada = "20/09/2026",
            descricao = "Higienização completa e verificação do fluido R-32",
            status = "Aberta",
            usuarioEmail = "test@brizza.com"
        )
        dao.insertOrdemServico(os)

        val osList = dao.getOrdensServicoByEquipamento("EQ_SPLIT_01").first()
        assertEquals(1, osList.size)
        assertEquals("Preventiva", osList[0].tipoServico)
        assertEquals("Carlos Eduardo", dao.getTecnicoById(osList[0].tecnicoId)?.nome)
    }

    @Test
    fun testParserEtiquetaAcLabelParserComDiferentesFormatos() {
        // Amostra Midea Inverter
        val textMidea = """
            AR CONDICIONADO SPLIT
            MODELO INTERIOR 12000INVMD
            CAPACIDADE DE REFRIGERAÇÃO 12000Btu/h
            ALIMENTAÇÃO 220-230V~ 60Hz
            REFRIGERANTE R32/0.45kg
            Midea Carrier
        """.trimIndent()

        val parsedMidea = AcLabelParser.parse(textMidea)
        assertEquals("MIDEA", parsedMidea.marca.uppercase())
        assertEquals("12000INVMD", parsedMidea.modelo)
        assertEquals("12000 BTU/h", parsedMidea.capacidadeBtu)
        assertEquals("R-32", parsedMidea.fluidoRefrigerante)
        assertEquals("220", parsedMidea.voltagem)

        // Amostra LG Dual Inverter
        val textLg = """
            LG DUAL INVERTER
            MODELO S4-Q09WA2AA
            CAPACIDADE 9000 BTU/h
            220V 60Hz
            GAS R-410A
        """.trimIndent()

        val parsedLg = AcLabelParser.parse(textLg)
        assertEquals("LG", parsedLg.marca)
        assertEquals("9000 BTU/h", parsedLg.capacidadeBtu)
        assertEquals("R-410A", parsedLg.fluidoRefrigerante)

        // Amostra Consul 18k
        val textConsul = """
            CONSUL AIR
            MODELO CBN18BBBNA
            18000 BTU/h
            GAS R22
            VOLTS 220V
        """.trimIndent()

        val parsedConsul = AcLabelParser.parse(textConsul)
        assertEquals("CONSUL", parsedConsul.marca)
        assertEquals("18000 BTU/h", parsedConsul.capacidadeBtu)
        assertEquals("R-22", parsedConsul.fluidoRefrigerante)
    }

    @Test
    fun testExclusaoCascataClienteRemoveAmbientesEEquipamentos() = runBlocking {
        val cliente = Cliente(
            id = "CLI_DEL_TEST",
            nome = "Cliente Para Teste Delete",
            documento = "111.222.333-44",
            telefone = "(11) 91111-2222",
            email = "del@teste.com",
            endereco = "Rua Teste, 10"
        )
        dao.insertCliente(cliente)

        val ambiente = Ambiente(
            id = "AMB_DEL_TEST",
            clienteId = "CLI_DEL_TEST",
            nome = "Sala Teste",
            areaM2 = 25.0,
            cargaTermicaBtu = 12000
        )
        dao.insertAmbiente(ambiente)

        val equip = Equipamento(
            id = "EQ_DEL_TEST",
            clienteId = "CLI_DEL_TEST",
            ambienteId = "AMB_DEL_TEST",
            tag = "AC-DEL",
            marca = "Consul",
            modelo = "C12",
            numeroSerie = "SN1234",
            tipo = "Split",
            capacidadeBtu = 12000,
            fluidoRefrigerante = "R-410A"
        )
        dao.insertEquipamento(equip)

        // Confirma existência
        assertEquals(1, dao.getAmbientesByCliente("CLI_DEL_TEST").first().size)
        assertEquals(1, dao.getEquipamentosByCliente("CLI_DEL_TEST").first().size)

        // Deleta o cliente
        dao.deleteCliente(cliente)

        // Verifica cascata Room (Foreign Key CASCADE)
        val ambientesAposDelete = dao.getAmbientesByCliente("CLI_DEL_TEST").first()
        assertEquals(0, ambientesAposDelete.size)

        val equipamentosAposDelete = dao.getEquipamentosByCliente("CLI_DEL_TEST").first()
        assertEquals(0, equipamentosAposDelete.size)
    }

    @Test
    fun testValidacaoMideaNaoCapturaCapacidadeOuEspecificacoesComoModelo() {
        // Caso específico reportado: etiqueta Midea com potência "1200W 220" e capacidade "12000BTU/H"
        // O modelo real é "12000INVMD"
        val textoEtiquetaMideaCritico = """
            MIDEA CARRIER DO BRASIL
            AR CONDICIONADO CONDENSADORA
            MODELO: 12000INVMD
            POTENCIA ELETRICA: 1200W 220V 60Hz
            CAPACIDADE: 12000 BTU/H
            GAS R-32
            SERIAL: 9876543210123
        """.trimIndent()

        val parsed = AcLabelParser.parse(textoEtiquetaMideaCritico)

        // Não deve ser 1200W ou 220 nem 12000BTU
        assertNotEquals("1200W", parsed.modelo)
        assertNotEquals("1200W 220", parsed.modelo)
        assertNotEquals("12000BTU/H", parsed.modelo)
        assertNotEquals("12000", parsed.modelo)
        assertEquals("12000INVMD", parsed.modelo)
        assertEquals("MIDEA", parsed.marca.uppercase())
        assertEquals("12000 BTU/h", parsed.capacidadeBtu)
        assertEquals("R-32", parsed.fluidoRefrigerante)
    }

    @Test
    fun testMultiplosEquipamentosEAmbientesPorCliente() = runBlocking {
        val cliente = Cliente(
            id = "CLI_MULTI_01",
            nome = "Hospital São Lucas",
            documento = "01.234.567/0001-89",
            telefone = "(51) 3333-4444",
            email = "manutencao@saolucas.com",
            endereco = "Av. Ipiranga, 6690",
            tipoPessoa = "Jurídica"
        )
        dao.insertCliente(cliente)

        // Cadastro de 3 ambientes
        val ambUti = Ambiente(id = "AMB_UTI", clienteId = cliente.id, nome = "UTI 1", areaM2 = 45.0, cargaTermicaBtu = 36000)
        val ambRecepcao = Ambiente(id = "AMB_REC", clienteId = cliente.id, nome = "Recepção", areaM2 = 60.0, cargaTermicaBtu = 48000)
        val ambTriagem = Ambiente(id = "AMB_TRI", clienteId = cliente.id, nome = "Triagem", areaM2 = 20.0, cargaTermicaBtu = 12000)
        dao.insertAmbiente(ambUti)
        dao.insertAmbiente(ambRecepcao)
        dao.insertAmbiente(ambTriagem)

        // Cadastro de equipamentos com validações em cada um
        val eq1 = Equipamento(
            id = "EQ_UTI_01",
            clienteId = cliente.id,
            ambienteId = ambUti.id,
            tag = "AC-UTI-01",
            marca = "Daikin",
            modelo = "FTXN35KV1",
            numeroSerie = "DAIK-98711",
            tipo = "Split",
            capacidadeBtu = 12000,
            fluidoRefrigerante = "R-32",
            status = "Ativo",
            tensao = "220",
            sistema = "Inverter"
        )
        val eq2 = Equipamento(
            id = "EQ_REC_01",
            clienteId = cliente.id,
            ambienteId = ambRecepcao.id,
            tag = "AC-REC-01",
            marca = "Midea",
            modelo = "12000INVMD",
            numeroSerie = "MID-55442",
            tipo = "Cassete",
            capacidadeBtu = 36000,
            fluidoRefrigerante = "R-410A",
            status = "Ativo",
            tensao = "220",
            sistema = "Inverter"
        )
        dao.insertEquipamento(eq1)
        dao.insertEquipamento(eq2)

        // Valida consultas
        val ambientesCarregados = dao.getAmbientesByCliente(cliente.id).first()
        assertEquals(3, ambientesCarregados.size)

        val equipamentosCarregados = dao.getEquipamentosByCliente(cliente.id).first()
        assertEquals(2, equipamentosCarregados.size)

        // Valida filtro de equipamentos por ambiente
        val equipamentosUti = dao.getEquipamentosByAmbiente(ambUti.id).first()
        assertEquals(1, equipamentosUti.size)
        assertEquals("AC-UTI-01", equipamentosUti[0].tag)
        assertEquals("Daikin", equipamentosUti[0].marca)

        // Atualização de equipamento (mudança de status para Em Manutenção com REPLACE)
        val eq1Atualizado = eq1.copy(status = "Em Manutenção", observacoes = "Substituição de filtro de ar")
        dao.insertEquipamento(eq1Atualizado)

        val eqConsultado = dao.getEquipamentoById("EQ_UTI_01")
        assertNotNull(eqConsultado)
        assertEquals("Em Manutenção", eqConsultado?.status)
        assertEquals("Substituição de filtro de ar", eqConsultado?.observacoes)
    }
}
