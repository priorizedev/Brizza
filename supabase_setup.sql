-- =====================================================================
-- SCRIPT SQL COMPLETO PARA CONFIGURAÇÃO DO SUPABASE (AR-CONTROL PRO)
-- =====================================================================
-- Este script realiza o DROP de todas as tabelas caso já existam (na ordem correta)
-- e recria as tabelas estruturadas conforme os modelos de dados da aplicação.
-- Todas as relações de usuário_email foram desacopladas fisicamente para evitar o erro 23503,
-- garantindo a robustez de sincronização offline-first assíncrona.
-- Todas as colunas possuem NOT NULL e valores default para evitar crashes de parse Non-Null (null pointer) no app.

-- 1. DROP DAS TABELAS EXISTENTES (Evita conflitos de chaves)
DROP TABLE IF EXISTS pmoc_logbook_entries CASCADE;
DROP TABLE IF EXISTS pmoc_equipamentos CASCADE;
DROP TABLE IF EXISTS pmoc_reports CASCADE;
DROP TABLE IF EXISTS ordens_servico CASCADE;
DROP TABLE IF EXISTS programas_preventivos CASCADE;
DROP TABLE IF EXISTS equipamentos CASCADE;
DROP TABLE IF EXISTS ambientes CASCADE;
DROP TABLE IF EXISTS tecnicos CASCADE;
DROP TABLE IF EXISTS clientes CASCADE;
DROP TABLE IF EXISTS usuarios CASCADE;
DROP TABLE IF EXISTS pecas CASCADE;
DROP TABLE IF EXISTS marcas_equipamentos CASCADE;
DROP TABLE IF EXISTS orcamentos CASCADE;

-- 2. CRIAÇÃO DAS TABELAS

-- Tabela de Usuários
CREATE TABLE usuarios (
    email VARCHAR(255) PRIMARY KEY,
    nome VARCHAR(255) NOT NULL,
    usuario_id VARCHAR(100) NOT NULL,
    premium_ativo BOOLEAN DEFAULT FALSE NOT NULL,
    plano_ativo VARCHAR(50) DEFAULT 'FREE' NOT NULL,
    is_dark_mode BOOLEAN DEFAULT FALSE NOT NULL,
    data_registro VARCHAR(100) NOT NULL,
    ultimo_acesso VARCHAR(100),
    plano_manual VARCHAR(50) DEFAULT '',
    customer_id VARCHAR(255),
    stripe_subscription_id VARCHAR(255),
    faturamento_data VARCHAR(100),
    cartao_final VARCHAR(10),
    cartao_bandeira VARCHAR(50),
    assinatura_digital TEXT,
    tipo_conta VARCHAR(50) DEFAULT 'TECNICO' NOT NULL
);

-- Tabela de Clientes
CREATE TABLE clientes (
    id VARCHAR(100) PRIMARY KEY,
    nome VARCHAR(255) NOT NULL,
    documento VARCHAR(100) DEFAULT '' NOT NULL,
    telefone VARCHAR(100) DEFAULT '' NOT NULL, -- Corrigido tamanho para aceitar máscara celular do Brasil
    email VARCHAR(255) DEFAULT '' NOT NULL,
    endereco TEXT DEFAULT '' NOT NULL,
    nome_completo VARCHAR(255) DEFAULT '' NOT NULL,
    tipo_pessoa VARCHAR(50) DEFAULT 'Física' NOT NULL,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL,
    acesso_ativo BOOLEAN DEFAULT FALSE NOT NULL,
    email_acesso VARCHAR(255) DEFAULT '' NOT NULL
);

-- Tabela de Ambientes
CREATE TABLE ambientes (
    id VARCHAR(100) PRIMARY KEY,
    cliente_id VARCHAR(100) NOT NULL REFERENCES clientes(id) ON DELETE CASCADE,
    nome VARCHAR(255) NOT NULL,
    area_m2 NUMERIC DEFAULT 0.0 NOT NULL,
    carga_termica_btu INT DEFAULT 0 NOT NULL,
    fixos INT DEFAULT 0 NOT NULL,
    flutuantes INT DEFAULT 0 NOT NULL,
    janelas INT DEFAULT 0 NOT NULL,
    portas INT DEFAULT 0 NOT NULL,
    fontes_calor INT DEFAULT 0 NOT NULL,
    incidencia_solar VARCHAR(50) DEFAULT 'Baixa' NOT NULL,
    endereco TEXT DEFAULT '' NOT NULL,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL
);

-- Tabela de Equipamentos
CREATE TABLE equipamentos (
    id VARCHAR(100) PRIMARY KEY,
    cliente_id VARCHAR(100) NOT NULL REFERENCES clientes(id) ON DELETE CASCADE,
    ambiente_id VARCHAR(100) REFERENCES ambientes(id) ON DELETE SET NULL,
    tag VARCHAR(100) NOT NULL,
    marca VARCHAR(100) NOT NULL,
    modelo VARCHAR(100) NOT NULL,
    numero_serie VARCHAR(100) NOT NULL,
    tipo VARCHAR(100) NOT NULL,
    capacidade_btu INT DEFAULT 12000 NOT NULL,
    fluido_refrigerante VARCHAR(100) NOT NULL,
    status VARCHAR(50) DEFAULT 'Ativo' NOT NULL,
    data_instalacao VARCHAR(50) DEFAULT '' NOT NULL,
    observacoes TEXT DEFAULT '' NOT NULL,
    potencia_w VARCHAR(50) DEFAULT '' NOT NULL,
    tensao VARCHAR(50) DEFAULT '220' NOT NULL,
    sistema VARCHAR(50) DEFAULT 'Inverter' NOT NULL,
    ciclo VARCHAR(50) DEFAULT 'Frio' NOT NULL,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL,
    qr_code_gerado BOOLEAN DEFAULT FALSE NOT NULL,
    foto_etiqueta_interna TEXT DEFAULT '' NOT NULL,
    foto_etiqueta_externa TEXT DEFAULT '' NOT NULL
);

-- Tabela de Técnicos
CREATE TABLE tecnicos (
    id VARCHAR(100) PRIMARY KEY,
    nome VARCHAR(255) NOT NULL,
    nome_completo VARCHAR(255) DEFAULT '' NOT NULL,
    cpf VARCHAR(50) DEFAULT '' NOT NULL,
    data_nascimento VARCHAR(50) DEFAULT '' NOT NULL,
    email VARCHAR(255) DEFAULT '' NOT NULL,
    telefone VARCHAR(100) DEFAULT '' NOT NULL,
    crea_cft VARCHAR(100) DEFAULT '' NOT NULL,
    tem_cnh BOOLEAN DEFAULT FALSE NOT NULL,
    disponivel_viagens BOOLEAN DEFAULT FALSE NOT NULL,
    obs TEXT DEFAULT '' NOT NULL,
    status VARCHAR(50) DEFAULT 'Ativo' NOT NULL,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL
);

-- Tabela de Ordens de Serviço
CREATE TABLE ordens_servico (
    id VARCHAR(100) PRIMARY KEY,
    numero_ordem VARCHAR(100) UNIQUE NOT NULL,
    cliente_id VARCHAR(100) NOT NULL REFERENCES clientes(id) ON DELETE CASCADE,
    tecnico_id VARCHAR(100) DEFAULT '' NOT NULL, -- Desacoplado fisicamente para aceitar técnicos nulos ou excluídos
    equipamento_id VARCHAR(100) NOT NULL REFERENCES equipamentos(id) ON DELETE CASCADE,
    tipo_servico VARCHAR(100) NOT NULL,
    atividade_especifica VARCHAR(255) DEFAULT '' NOT NULL,
    data_criacao BIGINT NOT NULL,
    data_agendada VARCHAR(100) NOT NULL,
    descricao TEXT NOT NULL,
    status VARCHAR(100) NOT NULL,
    diagnostico_tecnico TEXT DEFAULT '' NOT NULL,
    pecas_trocadas TEXT DEFAULT '' NOT NULL,
    valor_servico NUMERIC DEFAULT 0.0 NOT NULL,
    assinatura_digital TEXT DEFAULT '' NOT NULL,
    assinatura_cliente_nome VARCHAR(255) DEFAULT '' NOT NULL,
    data_chamado VARCHAR(100) DEFAULT '' NOT NULL,
    prioridade VARCHAR(50) DEFAULT 'Média' NOT NULL,
    descricao_resumida TEXT DEFAULT '' NOT NULL,
    corrente_eletrica VARCHAR(50) DEFAULT '' NOT NULL,
    temperatura VARCHAR(50) DEFAULT '' NOT NULL,
    pressao_gas_alta VARCHAR(50) DEFAULT '' NOT NULL,
    pressao_gas_baixa VARCHAR(50) DEFAULT '' NOT NULL,
    fotos TEXT DEFAULT '' NOT NULL, -- Coluna única armazenando lista de URLs em JSON Array ["url1", "url2", ...]
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL
);

-- Tabela de PMOC Reports (1 linha por PMOC com dados gerais)
CREATE TABLE pmoc_reports (
    id VARCHAR(100) PRIMARY KEY,
    numero_pmoc VARCHAR(100) NOT NULL,
    cliente_id VARCHAR(100) NOT NULL REFERENCES clientes(id) ON DELETE CASCADE,
    tecnico_id VARCHAR(100) DEFAULT '' NOT NULL,
    data_geracao BIGINT NOT NULL,
    mes_ref VARCHAR(100) NOT NULL,
    art_trt VARCHAR(255) DEFAULT '' NOT NULL,
    assinatura_digital_tecnico TEXT DEFAULT '' NOT NULL,
    assinatura_digital_cliente TEXT DEFAULT '' NOT NULL,
    equipamentos_selecionados_ids TEXT DEFAULT '' NOT NULL,
    procedimentos_operacionais_json TEXT DEFAULT '[]' NOT NULL,
    procedimentos_emergenciais_json TEXT DEFAULT '[]' NOT NULL,
    ultima_visita VARCHAR(50) DEFAULT '' NOT NULL,
    total_visitas INT DEFAULT 0 NOT NULL,
    historico_visitas_json TEXT DEFAULT '[]' NOT NULL,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL
);

-- Tabela de PMOC Equipamentos (1 linha por equipamento vinculado ao PMOC; lida pelo Logbook)
-- A coluna rotinas_json guarda todas as rotinas individuais, periodicidades, datas previstas e execuções do Logbook em JSON.
CREATE TABLE pmoc_equipamentos (
    id VARCHAR(100) PRIMARY KEY,
    pmoc_id VARCHAR(100) NOT NULL REFERENCES pmoc_reports(id) ON DELETE CASCADE,
    numero_pmoc VARCHAR(100) DEFAULT '' NOT NULL,
    equipamento_id VARCHAR(100) NOT NULL REFERENCES equipamentos(id) ON DELETE CASCADE,
    equipamento_tag VARCHAR(100) DEFAULT '' NOT NULL,
    equipamento_nome VARCHAR(255) DEFAULT '' NOT NULL,
    ambiente_nome VARCHAR(255) DEFAULT '' NOT NULL,
    rotinas_json TEXT DEFAULT '[]' NOT NULL,
    observacoes TEXT DEFAULT '' NOT NULL,
    ultima_visita VARCHAR(50) DEFAULT '' NOT NULL,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL,
    UNIQUE (pmoc_id, equipamento_id)
);

-- Tabela de Peças
CREATE TABLE pecas (
    id VARCHAR(100) PRIMARY KEY,
    nome VARCHAR(255) NOT NULL,
    marca VARCHAR(255) NOT NULL,
    preco NUMERIC DEFAULT 0.0 NOT NULL,
    detalhes TEXT DEFAULT '' NOT NULL,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL
);

-- Tabela de Programas Preventivos
CREATE TABLE programas_preventivos (
    id VARCHAR(100) PRIMARY KEY,
    cliente_id VARCHAR(100) NOT NULL,
    ambiente_id VARCHAR(100) NOT NULL,
    equipamento_id VARCHAR(100) NOT NULL,
    data_agendada VARCHAR(50) NOT NULL,
    periodo VARCHAR(100) NOT NULL,
    ordem_servico_original_id VARCHAR(100) DEFAULT '' NOT NULL,
    ordem_servico_criada_id VARCHAR(100) DEFAULT '' NOT NULL,
    ativo BOOLEAN DEFAULT TRUE NOT NULL,
    cancelado BOOLEAN DEFAULT FALSE NOT NULL,
    notificar_cliente BOOLEAN DEFAULT FALSE NOT NULL,
    notificar_app BOOLEAN DEFAULT TRUE NOT NULL,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL,
    status VARCHAR(50) DEFAULT 'Pendente' NOT NULL,
    tecnico_id VARCHAR(100) DEFAULT '' NOT NULL,
    equipamentos_serialized TEXT DEFAULT '' NOT NULL
);

-- Tabela de Marcas de Equipamentos (Admite nulo em usuario_email para marcas padrão do sistema)
CREATE TABLE marcas_equipamentos (
    id VARCHAR(100) PRIMARY KEY,
    nome VARCHAR(100) UNIQUE NOT NULL,
    usuario_email VARCHAR(255) DEFAULT NULL
);

-- Tabela de Serviços Realizados
CREATE TABLE IF NOT EXISTS servicos_realizados (
    id VARCHAR(100) PRIMARY KEY,
    descricao VARCHAR(255) NOT NULL,
    valor NUMERIC DEFAULT 0.0 NOT NULL,
    tempo_estimado VARCHAR(100) DEFAULT '' NOT NULL,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL
);

-- Tabela de Configuração da Empresa (Empresas)
CREATE TABLE IF NOT EXISTS empresas (
    id VARCHAR(100) PRIMARY KEY,
    nome VARCHAR(255) DEFAULT '' NOT NULL,
    cnpj VARCHAR(100) DEFAULT '' NOT NULL,
    telefone VARCHAR(100) DEFAULT '' NOT NULL,
    email VARCHAR(255) DEFAULT '' NOT NULL,
    slogan TEXT DEFAULT '' NOT NULL,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL,
    cor_padrao VARCHAR(50) DEFAULT '#0284C7' NOT NULL,
    uso_ia TEXT DEFAULT '{"chamadas":0,"tokens_entrada":0,"tokens_saida":0}' NOT NULL
);

ALTER TABLE empresas ALTER COLUMN id TYPE VARCHAR(100) USING id::text;
ALTER TABLE empresas ADD COLUMN IF NOT EXISTS nome VARCHAR(255) DEFAULT '';
ALTER TABLE empresas ADD COLUMN IF NOT EXISTS cnpj VARCHAR(100) DEFAULT '';
ALTER TABLE empresas ADD COLUMN IF NOT EXISTS telefone VARCHAR(100) DEFAULT '';
ALTER TABLE empresas ADD COLUMN IF NOT EXISTS email VARCHAR(255) DEFAULT '';
ALTER TABLE empresas ADD COLUMN IF NOT EXISTS slogan TEXT DEFAULT '';
ALTER TABLE empresas ADD COLUMN IF NOT EXISTS usuario_email VARCHAR(255) DEFAULT '';
ALTER TABLE empresas ADD COLUMN IF NOT EXISTS cor_padrao VARCHAR(50) DEFAULT '#0284C7';
ALTER TABLE empresas ADD COLUMN IF NOT EXISTS uso_ia TEXT DEFAULT '{"chamadas":0,"tokens_entrada":0,"tokens_saida":0}';
ALTER TABLE empresas DROP COLUMN IF EXISTS logo_preset;
ALTER TABLE empresas DISABLE ROW LEVEL SECURITY;

-- Tabela de Orçamentos
CREATE TABLE orcamentos (
    id VARCHAR(100) PRIMARY KEY,
    numero_orcamento VARCHAR(100) NOT NULL,
    cliente_id VARCHAR(100) DEFAULT '' NOT NULL, -- Desacoplado para aceitar orçamentos avulsos sem criar cliente na tabela clientes
    equipamento_id VARCHAR(100) DEFAULT '' NOT NULL, -- Desacoplado para aceitar equipamentos avulsos ou excluídos
    data_criacao BIGINT NOT NULL,
    validade_dias INT DEFAULT 10 NOT NULL,
    status VARCHAR(50) DEFAULT 'Pendente' NOT NULL,
    itens_serialized TEXT DEFAULT '' NOT NULL,
    desconto NUMERIC DEFAULT 0.0 NOT NULL,
    valor_total NUMERIC DEFAULT 0.0 NOT NULL,
    observacoes TEXT DEFAULT '' NOT NULL,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL,
    design VARCHAR(100) DEFAULT 'Clássico Teal' NOT NULL
);

-- 3. INSERÇÃO DAS MARCAS PADRÃO DO SISTEMA (Disponíveis globalmente para todos os usuários)
INSERT INTO marcas_equipamentos (id, nome, usuario_email) VALUES
('M01', 'Agratto', NULL),
('M02', 'Carrier', NULL),
('M03', 'Comfee', NULL),
('M04', 'Consul', NULL),
('M05', 'Daikin', NULL),
('M06', 'Elgin', NULL),
('M07', 'Electrolux', NULL),
('M08', 'Fujitsu', NULL),
('M09', 'Gree', NULL),
('M10', 'Hisense', NULL),
('M11', 'Hitachi', NULL),
('M12', 'Komeco', NULL),
('M13', 'LG', NULL),
('M14', 'Midea', NULL),
('M15', 'Philco', NULL),
('M16', 'Samsung', NULL),
('M17', 'Springer', NULL),
('M18', 'TCL', NULL),
('M19', 'York', NULL)
ON CONFLICT (nome) DO NOTHING;

-- 4. CRIAÇÃO DE ÍNDICES OTIMIZADOS PARA BUSCA POR USUÁRIO
CREATE INDEX IF NOT EXISTS idx_clientes_usuario ON clientes(usuario_email);
CREATE INDEX IF NOT EXISTS idx_ambientes_usuario ON ambientes(usuario_email);
CREATE INDEX IF NOT EXISTS idx_equipamentos_usuario ON equipamentos(usuario_email);
CREATE INDEX IF NOT EXISTS idx_tecnicos_usuario ON tecnicos(usuario_email);
CREATE INDEX IF NOT EXISTS idx_ordens_usuario ON ordens_servico(usuario_email);
CREATE INDEX IF NOT EXISTS idx_pmoc_usuario ON pmoc_reports(usuario_email);
CREATE INDEX IF NOT EXISTS idx_pmoc_equipamentos_pmoc ON pmoc_equipamentos(pmoc_id);
CREATE INDEX IF NOT EXISTS idx_pmoc_equipamentos_usuario ON pmoc_equipamentos(usuario_email);
CREATE INDEX IF NOT EXISTS idx_pecas_usuario ON pecas(usuario_email);
CREATE INDEX IF NOT EXISTS idx_programas_usuario ON programas_preventivos(usuario_email);
CREATE INDEX IF NOT EXISTS idx_marcas_usuario ON marcas_equipamentos(usuario_email);
CREATE INDEX IF NOT EXISTS idx_orcamentos_usuario ON orcamentos(usuario_email);

-- Tabela de Chamados / Solicitações de Atendimento de Clientes
CREATE TABLE IF NOT EXISTS chamados_clientes (
    id VARCHAR(100) PRIMARY KEY,
    cliente_id VARCHAR(100) NOT NULL REFERENCES clientes(id) ON DELETE CASCADE,
    tecnico_id VARCHAR(100) DEFAULT '' NOT NULL,
    equipamento_id VARCHAR(100) DEFAULT '' NOT NULL,
    ambiente_id VARCHAR(100) DEFAULT '' NOT NULL,
    status VARCHAR(50) DEFAULT 'SOLICITADO' NOT NULL, -- 'SOLICITADO', 'ACEITA', 'RECUSADA'
    tipo VARCHAR(100) DEFAULT 'Corretiva' NOT NULL, -- 'Corretiva', 'Preventiva', 'Instalação'
    descricao TEXT DEFAULT '' NOT NULL,
    fotos TEXT DEFAULT '' NOT NULL, -- JSON Array com URLs/caminhos de fotos
    obs TEXT DEFAULT '' NOT NULL,
    data_solicitacao VARCHAR(100) DEFAULT '' NOT NULL,
    data_criacao BIGINT DEFAULT 0 NOT NULL,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_chamados_usuario ON chamados_clientes(usuario_email);
CREATE INDEX IF NOT EXISTS idx_chamados_cliente ON chamados_clientes(cliente_id);
CREATE INDEX IF NOT EXISTS idx_chamados_status ON chamados_clientes(status);

-- 5. DESATIVAR RLS (ROW LEVEL SECURITY) EM TODAS AS TABELAS PARA GARANTIR PERMISSÃO TOTAL VIA API ANON KEY
ALTER TABLE usuarios DISABLE ROW LEVEL SECURITY;
ALTER TABLE clientes DISABLE ROW LEVEL SECURITY;
ALTER TABLE ambientes DISABLE ROW LEVEL SECURITY;
ALTER TABLE equipamentos DISABLE ROW LEVEL SECURITY;
ALTER TABLE tecnicos DISABLE ROW LEVEL SECURITY;
ALTER TABLE ordens_servico DISABLE ROW LEVEL SECURITY;
ALTER TABLE pecas DISABLE ROW LEVEL SECURITY;
ALTER TABLE programas_preventivos DISABLE ROW LEVEL SECURITY;
ALTER TABLE marcas_equipamentos DISABLE ROW LEVEL SECURITY;
ALTER TABLE orcamentos DISABLE ROW LEVEL SECURITY;
ALTER TABLE chamados_clientes DISABLE ROW LEVEL SECURITY;

-- Tabela de Configuração de Planos (Para controle dinâmico de preços e benefícios no painel do Supabase)
CREATE TABLE IF NOT EXISTS config_planos (
    id SERIAL PRIMARY KEY,
    valor_mensal VARCHAR(255) DEFAULT 'R$ 19,90' NOT NULL,
    valor_anual VARCHAR(255) DEFAULT 'R$ 189,90' NOT NULL,
    subtexto_anual VARCHAR(255) DEFAULT 'Equivale a R$ 15,82/mês • Economize R$ 48,90 ao ano' NOT NULL,
    beneficios TEXT DEFAULT 'Clientes e marcas ILIMITADAS\nEquipamentos e ambientes ilimitados\nAdição de mecânicos e técnicos de campo\nCronogramas de PMOC liberados\nExportar relatórios PDF com logotipo\nNuvem em tempo real e suporte prioritário' NOT NULL,
    tag_desconto VARCHAR(255) DEFAULT '-20%' NOT NULL
);

-- Inserção da configuração padrão inicial (ID = 1)
INSERT INTO config_planos (id, valor_mensal, valor_anual, subtexto_anual, beneficios, tag_desconto)
VALUES (1, 'R$ 19,90', 'R$ 189,90', 'Equivale a R$ 15,82/mês • Economize R$ 48,90 ao ano', 'Clientes e marcas ILIMITADAS\nEquipamentos e ambientes ilimitados\nAdição de mecânicos e técnicos de campo\nCronogramas de PMOC liberados\nExportar relatórios PDF com logotipo\nNuvem em tempo real e suporte prioritário', '-20%')
ON CONFLICT (id) DO NOTHING;

-- Desativar RLS para permitir consulta direta via API Anon Key pelo App
ALTER TABLE config_planos DISABLE ROW LEVEL SECURITY;

ALTER TABLE ordens_servico ADD COLUMN IF NOT EXISTS atividade_especifica VARCHAR(255) DEFAULT '' NOT NULL;

-- =====================================================================
-- 7. TABELA CENTRAL DE VERSÕES E MANUTENÇÃO (app_config)
-- =====================================================================
-- Centraliza o controle de versão mínima/atual do app e o modo de manutenção global.
CREATE TABLE IF NOT EXISTS app_config (
    id INT PRIMARY KEY DEFAULT 1,
    latest_version VARCHAR(50) DEFAULT '1.2.0' NOT NULL,
    maintenance_enabled BOOLEAN DEFAULT FALSE NOT NULL,
    maintenance_message TEXT DEFAULT 'Estamos atualizando o sistema.' NOT NULL,
    maintenance_until VARCHAR(100) DEFAULT '' NOT NULL,
    download_url TEXT DEFAULT 'https://play.google.com/store/apps' NOT NULL,
    changelog TEXT DEFAULT 'Novas melhorias de estabilidade e novas funções no sistema de climatização.' NOT NULL
);

-- Inserção da configuração padrão inicial (ID = 1)
INSERT INTO app_config (id, latest_version, maintenance_enabled, maintenance_message, maintenance_until, download_url, changelog)
VALUES (
    1,
    '1.2.0',
    FALSE,
    'Estamos atualizando o sistema.',
    'Previsão de retorno em breve',
    'https://play.google.com/store/apps',
    'Novas melhorias de estabilidade e novas funções no sistema de climatização.'
)
ON CONFLICT (id) DO NOTHING;

-- Desativar RLS para permitir consulta direta via API Anon Key pelo App ao abrir
ALTER TABLE app_config DISABLE ROW LEVEL SECURITY;

-- =====================================================================
-- 8. TABELA DE DIAS BLOQUEADOS NO CALENDÁRIO (dias_bloqueados)
-- =====================================================================
-- Permite bloquear datas no calendário quando não houver ordens agendadas.
-- Estrutura ultra-leve e otimizada (apenas chave de data, usuário e motivo).
CREATE TABLE IF NOT EXISTS dias_bloqueados (
    data VARCHAR(20) NOT NULL,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL,
    motivo VARCHAR(255) DEFAULT 'Bloqueado' NOT NULL,
    criado_em BIGINT DEFAULT 0 NOT NULL,
    PRIMARY KEY (data, usuario_email)
);

CREATE INDEX IF NOT EXISTS idx_dias_bloqueados_usuario ON dias_bloqueados(usuario_email);
ALTER TABLE dias_bloqueados DISABLE ROW LEVEL SECURITY;

-- Migração caso a coluna 'data' tenha sido criada originalmente com tipo DATE ou TIMESTAMP no Table Editor do Supabase:
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_name = 'dias_bloqueados' AND column_name = 'data' AND data_type IN ('date', 'timestamp without time zone', 'timestamp with time zone')
    ) THEN
        ALTER TABLE dias_bloqueados ALTER COLUMN data TYPE VARCHAR(20) USING to_char(data, 'YYYY-MM-DD');
    END IF;
END $$;

-- =====================================================================
-- 9. MIGRAÇÃO: COLUNA ÚNICA 'fotos' E EXCLUSÃO DAS COLUNAS foto1..foto10
-- =====================================================================
-- 1. Cria a coluna única 'fotos' (JSON Array com URLs das imagens)
ALTER TABLE ordens_servico ADD COLUMN IF NOT EXISTS fotos TEXT DEFAULT '' NOT NULL;

-- 2. Exclui as colunas foto1, foto2, foto3 e quaisquer foto4..foto10
ALTER TABLE ordens_servico DROP COLUMN IF EXISTS foto1;
ALTER TABLE ordens_servico DROP COLUMN IF EXISTS foto2;
ALTER TABLE ordens_servico DROP COLUMN IF EXISTS foto3;
ALTER TABLE ordens_servico DROP COLUMN IF EXISTS foto4;
ALTER TABLE ordens_servico DROP COLUMN IF EXISTS foto5;
ALTER TABLE ordens_servico DROP COLUMN IF EXISTS foto6;
ALTER TABLE ordens_servico DROP COLUMN IF EXISTS foto7;
ALTER TABLE ordens_servico DROP COLUMN IF EXISTS foto8;
ALTER TABLE ordens_servico DROP COLUMN IF EXISTS foto9;
ALTER TABLE ordens_servico DROP COLUMN IF EXISTS foto10;

-- =====================================================================
-- 10. CONFIGURAÇÕES DE ACESSO DO CLIENTE E TIPO DE CONTA (TÉCNICO / CLIENTE)
-- =====================================================================
ALTER TABLE clientes ADD COLUMN IF NOT EXISTS acesso_ativo BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE clientes ADD COLUMN IF NOT EXISTS email_acesso VARCHAR(255) DEFAULT '' NOT NULL;
ALTER TABLE usuarios ADD COLUMN IF NOT EXISTS tipo_conta VARCHAR(50) DEFAULT 'TECNICO' NOT NULL;
ALTER TABLE usuarios ADD COLUMN IF NOT EXISTS is_dark_mode BOOLEAN DEFAULT FALSE NOT NULL;

-- =====================================================================
-- 11. TABELA DE REPORTES DE ERROS E LOGS DE DIAGNÓSTICO (relatorios_erros)
-- =====================================================================
CREATE TABLE IF NOT EXISTS relatorios_erros (
    id VARCHAR(100) PRIMARY KEY,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL,
    usuario_nome VARCHAR(255) DEFAULT '' NOT NULL,
    tipo_conta VARCHAR(50) DEFAULT 'TECNICO' NOT NULL,
    plano_ativo VARCHAR(50) DEFAULT 'FREE' NOT NULL,
    categoria VARCHAR(100) DEFAULT 'Geral' NOT NULL,
    titulo VARCHAR(255) DEFAULT '' NOT NULL,
    descricao TEXT DEFAULT '' NOT NULL,
    status VARCHAR(50) DEFAULT 'ABERTO' NOT NULL,
    versao_app VARCHAR(50) DEFAULT '' NOT NULL,
    dispositivo VARCHAR(255) DEFAULT '' NOT NULL,
    status_sincronizacao VARCHAR(255) DEFAULT '' NOT NULL,
    ultimo_erro_sync TEXT DEFAULT '' NOT NULL,
    total_clientes INT DEFAULT 0 NOT NULL,
    total_tecnicos INT DEFAULT 0 NOT NULL,
    total_equipamentos INT DEFAULT 0 NOT NULL,
    total_ambientes INT DEFAULT 0 NOT NULL,
    total_ordens INT DEFAULT 0 NOT NULL,
    resumo_ordens TEXT DEFAULT '' NOT NULL,
    total_pmocs INT DEFAULT 0 NOT NULL,
    total_orcamentos INT DEFAULT 0 NOT NULL,
    total_chamados INT DEFAULT 0 NOT NULL,
    logs_acoes TEXT DEFAULT '[]' NOT NULL,
    data_formatada VARCHAR(100) DEFAULT '' NOT NULL,
    data_criacao BIGINT DEFAULT 0 NOT NULL,
    automatico BOOLEAN DEFAULT FALSE NOT NULL
);

ALTER TABLE relatorios_erros ADD COLUMN IF NOT EXISTS automatico BOOLEAN DEFAULT FALSE NOT NULL;

CREATE INDEX IF NOT EXISTS idx_relatorios_erros_usuario ON relatorios_erros(usuario_email);
CREATE INDEX IF NOT EXISTS idx_relatorios_erros_status ON relatorios_erros(status);
CREATE INDEX IF NOT EXISTS idx_relatorios_erros_data ON relatorios_erros(data_criacao DESC);
ALTER TABLE relatorios_erros DISABLE ROW LEVEL SECURITY;

-- =====================================================================
-- 12. FOTOS DO EQUIPAMENTO E SUAS ETIQUETAS (INTERNA E EXTERNA)
--     Armazenamento no bucket existente 'fotos_tecnicas' (pastas 'equipamentos' e 'ordens')
-- =====================================================================
ALTER TABLE equipamentos ADD COLUMN IF NOT EXISTS foto_etiqueta_interna TEXT DEFAULT '' NOT NULL;
ALTER TABLE equipamentos ADD COLUMN IF NOT EXISTS foto_etiqueta_externa TEXT DEFAULT '' NOT NULL;

-- Políticas de acesso ao bucket existente 'fotos_tecnicas'
DROP POLICY IF EXISTS "Public Read Fotos Tecnicas" ON storage.objects;
CREATE POLICY "Public Read Fotos Tecnicas"
ON storage.objects FOR SELECT
USING (bucket_id = 'fotos_tecnicas');

DROP POLICY IF EXISTS "Allow Upload Fotos Tecnicas" ON storage.objects;
CREATE POLICY "Allow Upload Fotos Tecnicas"
ON storage.objects FOR INSERT
WITH CHECK (bucket_id = 'fotos_tecnicas');

DROP POLICY IF EXISTS "Allow Update Fotos Tecnicas" ON storage.objects;
CREATE POLICY "Allow Update Fotos Tecnicas"
ON storage.objects FOR UPDATE
USING (bucket_id = 'fotos_tecnicas');

DROP POLICY IF EXISTS "Allow Delete Fotos Tecnicas" ON storage.objects;
CREATE POLICY "Allow Delete Fotos Tecnicas"
ON storage.objects FOR DELETE
USING (bucket_id = 'fotos_tecnicas');

-- =====================================================================
-- 13. ORÇAMENTOS AVULSOS SEM VÍNCULO NA TABELA CLIENTES
-- =====================================================================
ALTER TABLE orcamentos DROP CONSTRAINT IF EXISTS orcamentos_cliente_id_fkey;
ALTER TABLE orcamentos ALTER COLUMN cliente_id SET DEFAULT '';
ALTER TABLE servicos_realizados DISABLE ROW LEVEL SECURITY;

-- =====================================================================
-- 14. TABELA DE LAUDOS TÉCNICOS (laudos_tecnicos) + RLS EXCLUSIVA
--     Preserva os dados emitidos via snapshots JSON (clientes, ordens,
--     equipamentos e produtos) e aplica RLS somente nesta tabela.
-- =====================================================================
CREATE TABLE IF NOT EXISTS laudos_tecnicos (
    id VARCHAR(100) PRIMARY KEY,
    tipo VARCHAR(100) DEFAULT 'Higienização' NOT NULL,
    numero_laudo VARCHAR(100) DEFAULT '' NOT NULL,
    cliente_id VARCHAR(100) DEFAULT '' NOT NULL,
    tecnico_id VARCHAR(100) DEFAULT '' NOT NULL,
    cliente_nome VARCHAR(255) DEFAULT '' NOT NULL,
    tecnico_nome VARCHAR(255) DEFAULT '' NOT NULL,
    periodo_inicio VARCHAR(50) DEFAULT '' NOT NULL,
    periodo_fim VARCHAR(50) DEFAULT '' NOT NULL,
    data_emissao VARCHAR(50) DEFAULT '' NOT NULL,
    data_criacao BIGINT DEFAULT 0 NOT NULL,
    status VARCHAR(50) DEFAULT 'Emitido' NOT NULL,
    quantidade_equipamentos INT DEFAULT 0 NOT NULL,
    cliente_snapshot_json TEXT DEFAULT '{}' NOT NULL,
    tecnico_snapshot_json TEXT DEFAULT '{}' NOT NULL,
    ordens_json TEXT DEFAULT '[]' NOT NULL,
    equipamentos_json TEXT DEFAULT '[]' NOT NULL,
    produtos_json TEXT DEFAULT '[]' NOT NULL,
    metodos TEXT DEFAULT '' NOT NULL,
    observacoes TEXT DEFAULT '' NOT NULL,
    recomendacoes TEXT DEFAULT '' NOT NULL,
    design VARCHAR(100) DEFAULT 'Personalizado' NOT NULL,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL,
    assinatura_digital_tecnico TEXT DEFAULT '' NOT NULL,
    assinatura_digital_cliente TEXT DEFAULT '' NOT NULL
);

ALTER TABLE laudos_tecnicos
    ADD COLUMN IF NOT EXISTS assinatura_digital_tecnico TEXT DEFAULT '' NOT NULL,
    ADD COLUMN IF NOT EXISTS assinatura_digital_cliente TEXT DEFAULT '' NOT NULL;

CREATE INDEX IF NOT EXISTS idx_laudos_tecnicos_usuario ON laudos_tecnicos(usuario_email);
CREATE INDEX IF NOT EXISTS idx_laudos_tecnicos_cliente ON laudos_tecnicos(cliente_id);
CREATE INDEX IF NOT EXISTS idx_laudos_tecnicos_data ON laudos_tecnicos(data_criacao DESC);

GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE laudos_tecnicos TO authenticated;

ALTER TABLE laudos_tecnicos ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "laudos_tecnicos_select_own" ON laudos_tecnicos;
CREATE POLICY "laudos_tecnicos_select_own"
ON laudos_tecnicos
FOR SELECT
TO authenticated
USING (
    coalesce(auth.jwt() ->> 'email', '') <> ''
    AND lower(coalesce(usuario_email, '')) = lower(auth.jwt() ->> 'email')
    AND (
        coalesce(cliente_id, '') = ''
        OR NOT EXISTS (
            SELECT 1
            FROM clientes c
            WHERE c.id = laudos_tecnicos.cliente_id
              AND lower(coalesce(c.usuario_email, '')) <> lower(auth.jwt() ->> 'email')
        )
    )
    AND NOT EXISTS (
        SELECT 1
        FROM jsonb_array_elements(
            CASE
                WHEN trim(coalesce(ordens_json, '')) LIKE '[%' THEN ordens_json::jsonb
                ELSE '[]'::jsonb
            END
        ) AS ord_elem
        WHERE coalesce(ord_elem ->> 'id', '') <> ''
          AND EXISTS (
              SELECT 1
              FROM ordens_servico o
              WHERE o.id = (ord_elem ->> 'id')
                AND lower(coalesce(o.usuario_email, '')) <> lower(auth.jwt() ->> 'email')
          )
    )
);

DROP POLICY IF EXISTS "laudos_tecnicos_insert_own" ON laudos_tecnicos;
CREATE POLICY "laudos_tecnicos_insert_own"
ON laudos_tecnicos
FOR INSERT
TO authenticated
WITH CHECK (
    coalesce(auth.jwt() ->> 'email', '') <> ''
    AND lower(coalesce(usuario_email, '')) = lower(auth.jwt() ->> 'email')
    AND (
        coalesce(cliente_id, '') = ''
        OR NOT EXISTS (
            SELECT 1
            FROM clientes c
            WHERE c.id = laudos_tecnicos.cliente_id
              AND lower(coalesce(c.usuario_email, '')) <> ''
              AND lower(coalesce(c.usuario_email, '')) <> lower(auth.jwt() ->> 'email')
        )
    )
    AND NOT EXISTS (
        SELECT 1
        FROM jsonb_array_elements(
            CASE
                WHEN trim(coalesce(ordens_json, '')) LIKE '[%' THEN ordens_json::jsonb
                ELSE '[]'::jsonb
            END
        ) AS ord_elem
        WHERE coalesce(ord_elem ->> 'id', '') <> ''
          AND EXISTS (
              SELECT 1
              FROM ordens_servico o
              WHERE o.id = (ord_elem ->> 'id')
                AND lower(coalesce(o.usuario_email, '')) <> ''
                AND lower(coalesce(o.usuario_email, '')) <> lower(auth.jwt() ->> 'email')
          )
    )
);

DROP POLICY IF EXISTS "laudos_tecnicos_update_own" ON laudos_tecnicos;
CREATE POLICY "laudos_tecnicos_update_own"
ON laudos_tecnicos
FOR UPDATE
TO authenticated
USING (
    coalesce(auth.jwt() ->> 'email', '') <> ''
    AND lower(coalesce(usuario_email, '')) = lower(auth.jwt() ->> 'email')
)
WITH CHECK (
    coalesce(auth.jwt() ->> 'email', '') <> ''
    AND lower(coalesce(usuario_email, '')) = lower(auth.jwt() ->> 'email')
    AND (
        coalesce(cliente_id, '') = ''
        OR NOT EXISTS (
            SELECT 1
            FROM clientes c
            WHERE c.id = laudos_tecnicos.cliente_id
              AND lower(coalesce(c.usuario_email, '')) <> ''
              AND lower(coalesce(c.usuario_email, '')) <> lower(auth.jwt() ->> 'email')
        )
    )
    AND NOT EXISTS (
        SELECT 1
        FROM jsonb_array_elements(
            CASE
                WHEN trim(coalesce(ordens_json, '')) LIKE '[%' THEN ordens_json::jsonb
                ELSE '[]'::jsonb
            END
        ) AS ord_elem
        WHERE coalesce(ord_elem ->> 'id', '') <> ''
          AND EXISTS (
              SELECT 1
              FROM ordens_servico o
              WHERE o.id = (ord_elem ->> 'id')
                AND lower(coalesce(o.usuario_email, '')) <> ''
                AND lower(coalesce(o.usuario_email, '')) <> lower(auth.jwt() ->> 'email')
          )
    )
);

DROP POLICY IF EXISTS "laudos_tecnicos_delete_own" ON laudos_tecnicos;
CREATE POLICY "laudos_tecnicos_delete_own"
ON laudos_tecnicos
FOR DELETE
TO authenticated
USING (
    coalesce(auth.jwt() ->> 'email', '') <> ''
    AND lower(coalesce(usuario_email, '')) = lower(auth.jwt() ->> 'email')
);

-- =====================================================================
-- 15 & 16. MIGRAÇÃO COMPLETA PMOC (DROP ANTIGAS + CREATE NOVAS + RLS ATIVO)
--          Pode ser executado isoladamente no SQL Editor do Supabase.
-- =====================================================================
DROP TABLE IF EXISTS pmoc_logbook_entries CASCADE;
DROP TABLE IF EXISTS pmoc_equipamentos CASCADE;
DROP TABLE IF EXISTS pmoc_reports CASCADE;

CREATE TABLE pmoc_reports (
    id VARCHAR(100) PRIMARY KEY,
    numero_pmoc VARCHAR(100) NOT NULL,
    cliente_id VARCHAR(100) NOT NULL REFERENCES clientes(id) ON DELETE CASCADE,
    tecnico_id VARCHAR(100) DEFAULT '' NOT NULL,
    data_geracao BIGINT NOT NULL,
    mes_ref VARCHAR(100) NOT NULL,
    art_trt VARCHAR(255) DEFAULT '' NOT NULL,
    assinatura_digital_tecnico TEXT DEFAULT '' NOT NULL,
    assinatura_digital_cliente TEXT DEFAULT '' NOT NULL,
    equipamentos_selecionados_ids TEXT DEFAULT '' NOT NULL,
    procedimentos_operacionais_json TEXT DEFAULT '[]' NOT NULL,
    procedimentos_emergenciais_json TEXT DEFAULT '[]' NOT NULL,
    ultima_visita VARCHAR(50) DEFAULT '' NOT NULL,
    total_visitas INT DEFAULT 0 NOT NULL,
    historico_visitas_json TEXT DEFAULT '[]' NOT NULL,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL
);

CREATE TABLE pmoc_equipamentos (
    id VARCHAR(100) PRIMARY KEY,
    pmoc_id VARCHAR(100) NOT NULL REFERENCES pmoc_reports(id) ON DELETE CASCADE,
    numero_pmoc VARCHAR(100) DEFAULT '' NOT NULL,
    equipamento_id VARCHAR(100) NOT NULL REFERENCES equipamentos(id) ON DELETE CASCADE,
    equipamento_tag VARCHAR(100) DEFAULT '' NOT NULL,
    equipamento_nome VARCHAR(255) DEFAULT '' NOT NULL,
    ambiente_nome VARCHAR(255) DEFAULT '' NOT NULL,
    rotinas_json TEXT DEFAULT '[]' NOT NULL,
    observacoes TEXT DEFAULT '' NOT NULL,
    ultima_visita VARCHAR(50) DEFAULT '' NOT NULL,
    usuario_email VARCHAR(255) DEFAULT '' NOT NULL,
    UNIQUE (pmoc_id, equipamento_id)
);

CREATE INDEX IF NOT EXISTS idx_pmoc_usuario ON pmoc_reports(usuario_email);
CREATE INDEX IF NOT EXISTS idx_pmoc_cliente ON pmoc_reports(cliente_id);
CREATE INDEX IF NOT EXISTS idx_pmoc_equipamentos_pmoc ON pmoc_equipamentos(pmoc_id);
CREATE INDEX IF NOT EXISTS idx_pmoc_equipamentos_usuario ON pmoc_equipamentos(usuario_email);

GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE pmoc_reports TO authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE pmoc_equipamentos TO authenticated;

ALTER TABLE pmoc_reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE pmoc_equipamentos ENABLE ROW LEVEL SECURITY;

-- Policies de pmoc_reports (Técnico dono + leitura para Cliente com acesso ativo)
DROP POLICY IF EXISTS "pmoc_reports_select_own" ON pmoc_reports;
CREATE POLICY "pmoc_reports_select_own"
ON pmoc_reports
FOR SELECT
TO authenticated
USING (
    coalesce(auth.jwt() ->> 'email', '') <> ''
    AND (
        (
            lower(coalesce(usuario_email, '')) = lower(auth.jwt() ->> 'email')
            AND (
                coalesce(cliente_id, '') = ''
                OR NOT EXISTS (
                    SELECT 1
                    FROM clientes c
                    WHERE c.id = pmoc_reports.cliente_id
                      AND lower(coalesce(c.usuario_email, '')) <> lower(auth.jwt() ->> 'email')
                )
            )
        )
        OR EXISTS (
            SELECT 1
            FROM clientes c
            WHERE c.id = pmoc_reports.cliente_id
              AND c.acesso_ativo = TRUE
              AND lower(coalesce(c.email_acesso, '')) = lower(auth.jwt() ->> 'email')
        )
    )
);

DROP POLICY IF EXISTS "pmoc_reports_insert_own" ON pmoc_reports;
CREATE POLICY "pmoc_reports_insert_own"
ON pmoc_reports
FOR INSERT
TO authenticated
WITH CHECK (
    coalesce(auth.jwt() ->> 'email', '') <> ''
    AND lower(coalesce(usuario_email, '')) = lower(auth.jwt() ->> 'email')
    AND (
        coalesce(cliente_id, '') = ''
        OR NOT EXISTS (
            SELECT 1
            FROM clientes c
            WHERE c.id = pmoc_reports.cliente_id
              AND lower(coalesce(c.usuario_email, '')) <> ''
              AND lower(coalesce(c.usuario_email, '')) <> lower(auth.jwt() ->> 'email')
        )
    )
);

DROP POLICY IF EXISTS "pmoc_reports_update_own" ON pmoc_reports;
CREATE POLICY "pmoc_reports_update_own"
ON pmoc_reports
FOR UPDATE
TO authenticated
USING (
    coalesce(auth.jwt() ->> 'email', '') <> ''
    AND lower(coalesce(usuario_email, '')) = lower(auth.jwt() ->> 'email')
)
WITH CHECK (
    coalesce(auth.jwt() ->> 'email', '') <> ''
    AND lower(coalesce(usuario_email, '')) = lower(auth.jwt() ->> 'email')
    AND (
        coalesce(cliente_id, '') = ''
        OR NOT EXISTS (
            SELECT 1
            FROM clientes c
            WHERE c.id = pmoc_reports.cliente_id
              AND lower(coalesce(c.usuario_email, '')) <> ''
              AND lower(coalesce(c.usuario_email, '')) <> lower(auth.jwt() ->> 'email')
        )
    )
);

DROP POLICY IF EXISTS "pmoc_reports_delete_own" ON pmoc_reports;
CREATE POLICY "pmoc_reports_delete_own"
ON pmoc_reports
FOR DELETE
TO authenticated
USING (
    coalesce(auth.jwt() ->> 'email', '') <> ''
    AND lower(coalesce(usuario_email, '')) = lower(auth.jwt() ->> 'email')
);

-- Policies de pmoc_equipamentos (1 linha por equipamento; Técnico dono + leitura para Cliente com acesso ativo)
DROP POLICY IF EXISTS "pmoc_equipamentos_select_own" ON pmoc_equipamentos;
CREATE POLICY "pmoc_equipamentos_select_own"
ON pmoc_equipamentos
FOR SELECT
TO authenticated
USING (
    coalesce(auth.jwt() ->> 'email', '') <> ''
    AND (
        (
            lower(coalesce(usuario_email, '')) = lower(auth.jwt() ->> 'email')
            AND EXISTS (
                SELECT 1
                FROM pmoc_reports p
                WHERE p.id = pmoc_equipamentos.pmoc_id
                  AND lower(coalesce(p.usuario_email, '')) = lower(auth.jwt() ->> 'email')
            )
        )
        OR EXISTS (
            SELECT 1
            FROM pmoc_reports p
            JOIN clientes c ON c.id = p.cliente_id
            WHERE p.id = pmoc_equipamentos.pmoc_id
              AND c.acesso_ativo = TRUE
              AND lower(coalesce(c.email_acesso, '')) = lower(auth.jwt() ->> 'email')
        )
    )
);

DROP POLICY IF EXISTS "pmoc_equipamentos_insert_own" ON pmoc_equipamentos;
CREATE POLICY "pmoc_equipamentos_insert_own"
ON pmoc_equipamentos
FOR INSERT
TO authenticated
WITH CHECK (
    coalesce(auth.jwt() ->> 'email', '') <> ''
    AND lower(coalesce(usuario_email, '')) = lower(auth.jwt() ->> 'email')
    AND EXISTS (
        SELECT 1
        FROM pmoc_reports p
        WHERE p.id = pmoc_equipamentos.pmoc_id
          AND lower(coalesce(p.usuario_email, '')) = lower(auth.jwt() ->> 'email')
    )
    AND NOT EXISTS (
        SELECT 1
        FROM equipamentos e
        WHERE e.id = pmoc_equipamentos.equipamento_id
          AND lower(coalesce(e.usuario_email, '')) <> ''
          AND lower(coalesce(e.usuario_email, '')) <> lower(auth.jwt() ->> 'email')
    )
);

DROP POLICY IF EXISTS "pmoc_equipamentos_update_own" ON pmoc_equipamentos;
CREATE POLICY "pmoc_equipamentos_update_own"
ON pmoc_equipamentos
FOR UPDATE
TO authenticated
USING (
    coalesce(auth.jwt() ->> 'email', '') <> ''
    AND lower(coalesce(usuario_email, '')) = lower(auth.jwt() ->> 'email')
)
WITH CHECK (
    coalesce(auth.jwt() ->> 'email', '') <> ''
    AND lower(coalesce(usuario_email, '')) = lower(auth.jwt() ->> 'email')
    AND EXISTS (
        SELECT 1
        FROM pmoc_reports p
        WHERE p.id = pmoc_equipamentos.pmoc_id
          AND lower(coalesce(p.usuario_email, '')) = lower(auth.jwt() ->> 'email')
    )
    AND NOT EXISTS (
        SELECT 1
        FROM equipamentos e
        WHERE e.id = pmoc_equipamentos.equipamento_id
          AND lower(coalesce(e.usuario_email, '')) <> ''
          AND lower(coalesce(e.usuario_email, '')) <> lower(auth.jwt() ->> 'email')
    )
);

DROP POLICY IF EXISTS "pmoc_equipamentos_delete_own" ON pmoc_equipamentos;
CREATE POLICY "pmoc_equipamentos_delete_own"
ON pmoc_equipamentos
FOR DELETE
TO authenticated
USING (
    coalesce(auth.jwt() ->> 'email', '') <> ''
    AND lower(coalesce(usuario_email, '')) = lower(auth.jwt() ->> 'email')
);

-- =====================================================================
-- 17. ATUALIZAÇÃO NÃO-DESTRUTIVA PARA VISITAS DO PMOC (SE AS TABELAS JÁ EXISTEM)
-- =====================================================================
ALTER TABLE pmoc_reports
    ADD COLUMN IF NOT EXISTS ultima_visita VARCHAR(50) DEFAULT '' NOT NULL,
    ADD COLUMN IF NOT EXISTS total_visitas INT DEFAULT 0 NOT NULL,
    ADD COLUMN IF NOT EXISTS historico_visitas_json TEXT DEFAULT '[]' NOT NULL;

ALTER TABLE pmoc_equipamentos
    ADD COLUMN IF NOT EXISTS observacoes TEXT DEFAULT '' NOT NULL,
    ADD COLUMN IF NOT EXISTS ultima_visita VARCHAR(50) DEFAULT '' NOT NULL;

-- =====================================================================
-- 18. DATA DE CRIAÇÃO + CONTROLE DE EX-PREMIUM E HISTÓRICO DE ASSINATURAS
-- (100% compatível com versões antigas do app)
-- =====================================================================
ALTER TABLE clientes
    ADD COLUMN IF NOT EXISTS data_criacao BIGINT DEFAULT 0 NOT NULL;

ALTER TABLE ambientes
    ADD COLUMN IF NOT EXISTS data_criacao BIGINT DEFAULT 0 NOT NULL;

ALTER TABLE equipamentos
    ADD COLUMN IF NOT EXISTS data_criacao BIGINT DEFAULT 0 NOT NULL;

ALTER TABLE usuarios
    ADD COLUMN IF NOT EXISTS ja_foi_premium BOOLEAN DEFAULT FALSE NOT NULL;

UPDATE usuarios
SET ja_foi_premium = TRUE
WHERE premium_ativo = TRUE
   OR (
       coalesce(trim(plano_manual), '') <> ''
       AND lower(trim(plano_manual)) NOT IN ('free', 'gratis', 'nenhum', 'false', '0')
   );

CREATE TABLE IF NOT EXISTS historico_assinaturas (
    id VARCHAR(255) PRIMARY KEY,
    usuario_email VARCHAR(255) NOT NULL,
    usuario_id VARCHAR(255) DEFAULT '' NOT NULL,
    stripe_customer_id VARCHAR(255) DEFAULT '' NOT NULL,
    stripe_subscription_id VARCHAR(255) DEFAULT '' NOT NULL,
    stripe_invoice_id VARCHAR(255) DEFAULT '' NOT NULL,
    tipo_registro VARCHAR(40) DEFAULT 'MENSALIDADE' NOT NULL,
    plano VARCHAR(80) DEFAULT 'PREMIUM' NOT NULL,
    status VARCHAR(80) DEFAULT 'PAGO' NOT NULL,
    mes_referencia VARCHAR(100) DEFAULT '' NOT NULL,
    competencia_ym VARCHAR(20) DEFAULT '' NOT NULL,
    valor_centavos BIGINT DEFAULT 0 NOT NULL,
    valor_formatado VARCHAR(60) DEFAULT '' NOT NULL,
    metodo_pagamento VARCHAR(60) DEFAULT '' NOT NULL,
    cartao_bandeira VARCHAR(60) DEFAULT '' NOT NULL,
    cartao_final VARCHAR(20) DEFAULT '' NOT NULL,
    periodo_inicio VARCHAR(60) DEFAULT '' NOT NULL,
    periodo_fim VARCHAR(60) DEFAULT '' NOT NULL,
    data_pagamento VARCHAR(60) DEFAULT '' NOT NULL,
    data_timestamp BIGINT DEFAULT 0 NOT NULL,
    origem VARCHAR(40) DEFAULT 'STRIPE' NOT NULL,
    fatura_url TEXT DEFAULT '' NOT NULL,
    criado_em TIMESTAMPTZ DEFAULT NOW() NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_historico_assinaturas_email
    ON historico_assinaturas (lower(usuario_email), data_timestamp DESC);

CREATE INDEX IF NOT EXISTS idx_historico_assinaturas_comp
    ON historico_assinaturas (usuario_email, competencia_ym);

ALTER TABLE historico_assinaturas DISABLE ROW LEVEL SECURITY;



